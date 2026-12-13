/*
 * Copyright 2026 Brix Platform Authors
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import io.brix.enterprise.app.tenant.dto.TenantDTO;
import io.brix.enterprise.app.tenant.dto.TenantMemberDTO;
import io.brix.enterprise.app.tenant.exception.TenantAlreadyExistsException;
import io.brix.enterprise.app.tenant.exception.TenantRecordNotFoundException;
import io.brix.enterprise.app.tenant.request.CreateTenantRequest;
import io.brix.enterprise.app.tenant.service.TenantManagementService;
import io.runtime.sdk.error.ErrorCategory;
import io.runtime.sdk.plugin.CommandHandler;
import io.runtime.sdk.plugin.EndpointHandler;
import io.runtime.sdk.plugin.EndpointInvocation;
import io.runtime.sdk.plugin.EndpointResponse;
import io.runtime.sdk.plugin.EventHandler;
import io.runtime.sdk.plugin.HandlerFactory;
import io.runtime.sdk.plugin.ManagedTask;
import io.runtime.sdk.plugin.PluginBootstrapContext;
import io.runtime.sdk.plugin.QueryHandler;

/**
 * Verifies tenant Runtime Shell endpoint handlers call plugin-owned services, and that each expected failure is a
 * {@link TenantEndpointException} whose code declares its category and keeps what refused as its cause
 * (standard-link queue item 39, 39e, D265).
 *
 * @author Brix Platform Team
 * @since 3.2.0
 */
class TenantPluginEndpointHandlerTest {

    @Test
    void createTenantHandlerReturnsCreatedResponse() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();
        RecordingBootstrapContext bootstrap = configuredBootstrap(service);
        Map<String, Object> body = Map.of(
            "code", "acme-corp",
            "name", "Acme Corporation",
            "ownerIdentityId", 1001L,
            "contactEmail", "owner@example.com");

        EndpointResponse response = (EndpointResponse) invoke(
            bootstrap.endpoint(TenantPlugin.ENDPOINT_TENANT_CREATE),
            invocation(body, Map.of()));

        assertThat(response.status()).isEqualTo(201);
        assertThat(((TenantDTO) response.body()).getCode()).isEqualTo("acme-corp");
        assertThat(service.createdRequests).hasSize(1);
    }

    @Test
    void detailHandlerUsesRuntimePathVariables() {
        RecordingBootstrapContext bootstrap = configuredBootstrap(new RecordingTenantManagementService());

        EndpointResponse response = (EndpointResponse) invoke(
            bootstrap.endpoint(TenantPlugin.ENDPOINT_TENANT_DETAIL),
            invocation(null, Map.of("tenantId", "42")));

        assertThat(response.status()).isEqualTo(200);
        assertThat(((TenantDTO) response.body()).getId()).isEqualTo(42L);
    }

    @Test
    void createWithoutABodyIsTenantRequestRequired() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();

        TenantEndpointException failure = failure(configuredBootstrap(service), TenantPlugin.ENDPOINT_TENANT_CREATE,
            invocation(null, Map.of()));

        assertCode(failure, TenantEndpointException.Code.TENANT_REQUEST_REQUIRED, ErrorCategory.INVALID);
        assertThat(failure.getCause()).isNull();
        assertThat(service.createdRequests).isEmpty();
    }

    @Test
    void createWithABodyThatIsNoRequestIsTenantRequestInvalidWithTheConversionAsItsCause() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();

        TenantEndpointException failure = failure(configuredBootstrap(service), TenantPlugin.ENDPOINT_TENANT_CREATE,
            invocation(List.of("acme-corp"), Map.of()));

        assertCode(failure, TenantEndpointException.Code.TENANT_REQUEST_INVALID, ErrorCategory.INVALID);
        assertThat(failure.getCause()).isNotNull();
        assertThat(service.createdRequests).isEmpty();
    }

    @Test
    void aRequestTheServiceRefusesIsTenantRequestInvalidWithTheRefusalAsItsCause() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();
        IllegalArgumentException refusal = new IllegalArgumentException("code must be lowercase");
        service.failure = refusal;

        TenantEndpointException failure = failure(configuredBootstrap(service), TenantPlugin.ENDPOINT_TENANT_CREATE,
            invocation(Map.of("code", "ACME", "name", "Acme Corporation", "ownerIdentityId", 1001L), Map.of()));

        assertCode(failure, TenantEndpointException.Code.TENANT_REQUEST_INVALID, ErrorCategory.INVALID);
        assertThat(failure.getCause()).isSameAs(refusal);
    }

    @Test
    void aTenantIdThatIsNoNumberIsTenantPathInvalidWithTheParseAsItsCause() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();

        for (String endpoint : TENANT_ID_ENDPOINTS) {
            TenantEndpointException failure = failure(configuredBootstrap(service), endpoint,
                invocation(null, Map.of("tenantId", "forty-two")));

            assertCode(failure, TenantEndpointException.Code.TENANT_PATH_INVALID, ErrorCategory.INVALID);
            assertThat(failure.getCause()).as(endpoint).isInstanceOf(NumberFormatException.class);
        }
        assertThat(service.calls).isZero();
    }

    @Test
    void aMissingOrBlankPathVariableIsTenantPathRequired() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();
        RecordingBootstrapContext bootstrap = configuredBootstrap(service);

        for (String endpoint : TENANT_ID_ENDPOINTS) {
            assertCode(failure(bootstrap, endpoint, invocation(null, Map.of())),
                TenantEndpointException.Code.TENANT_PATH_REQUIRED, ErrorCategory.INVALID);
            assertCode(failure(bootstrap, endpoint, invocation(null, Map.of("tenantId", " "))),
                TenantEndpointException.Code.TENANT_PATH_REQUIRED, ErrorCategory.INVALID);
        }
        TenantEndpointException byCode = failure(bootstrap, TenantPlugin.ENDPOINT_TENANT_BY_CODE,
            invocation(null, Map.of("code", "")));
        assertCode(byCode, TenantEndpointException.Code.TENANT_PATH_REQUIRED, ErrorCategory.INVALID);
        assertThat(byCode.getCause()).isNull();
        assertThat(service.calls).isZero();
    }

    @Test
    void anUnknownTenantIsTenantNotFoundWithTheServicesFailureAsItsCause() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();
        TenantRecordNotFoundException missing = new TenantRecordNotFoundException("id=42");
        service.failure = missing;
        RecordingBootstrapContext bootstrap = configuredBootstrap(service);

        for (String endpoint : TENANT_ID_ENDPOINTS) {
            TenantEndpointException failure = failure(bootstrap, endpoint,
                invocation(null, Map.of("tenantId", "42")));

            assertCode(failure, TenantEndpointException.Code.TENANT_NOT_FOUND, ErrorCategory.NOT_FOUND);
            assertThat(failure.getCause()).as(endpoint).isSameAs(missing);
            // Root BRX-RS-ERROR-013: the answer is the code, not the service's words.
            assertThat(failure.getMessage()).isEqualTo("brix-app-tenant.tenant_not_found");
        }
        TenantEndpointException byCode = failure(bootstrap, TenantPlugin.ENDPOINT_TENANT_BY_CODE,
            invocation(null, Map.of("code", "acme-corp")));
        assertCode(byCode, TenantEndpointException.Code.TENANT_NOT_FOUND, ErrorCategory.NOT_FOUND);
        assertThat(byCode.getCause()).isSameAs(missing);
    }

    @Test
    void aCodeInUseIsTenantAlreadyExistsWithTheServicesFailureAsItsCause() {
        RecordingTenantManagementService service = new RecordingTenantManagementService();
        TenantAlreadyExistsException taken = new TenantAlreadyExistsException("acme-corp");
        service.failure = taken;

        TenantEndpointException failure = failure(configuredBootstrap(service), TenantPlugin.ENDPOINT_TENANT_CREATE,
            invocation(Map.of("code", "acme-corp", "name", "Acme Corporation", "ownerIdentityId", 1001L), Map.of()));

        assertCode(failure, TenantEndpointException.Code.TENANT_ALREADY_EXISTS, ErrorCategory.CONFLICT);
        assertThat(failure.getCause()).isSameAs(taken);
    }

    private static final List<String> TENANT_ID_ENDPOINTS = List.of(
        TenantPlugin.ENDPOINT_TENANT_DETAIL,
        TenantPlugin.ENDPOINT_TENANT_ACTIVATE,
        TenantPlugin.ENDPOINT_TENANT_SUSPEND,
        TenantPlugin.ENDPOINT_TENANT_MEMBERS);

    private static TenantEndpointException failure(
            RecordingBootstrapContext bootstrap, String endpoint, EndpointInvocation<Object> invocation) {
        TenantEndpointException failure = catchThrowableOfType(TenantEndpointException.class,
            () -> invoke(bootstrap.endpoint(endpoint), invocation));
        assertThat(failure).as(endpoint).isNotNull();
        return failure;
    }

    private static void assertCode(
            TenantEndpointException failure, TenantEndpointException.Code code, ErrorCategory category) {
        assertThat(failure.code()).isSameAs(code);
        assertThat(failure.code().category()).isSameAs(category);
    }

    @SuppressWarnings("unchecked")
    private static Object invoke(EndpointHandler<?, ?> handler, EndpointInvocation<Object> invocation) {
        return ((EndpointHandler<EndpointInvocation<Object>, Object>) handler).handle(invocation);
    }

    private static RecordingBootstrapContext configuredBootstrap(RecordingTenantManagementService service) {
        TenantPlugin plugin = new TenantPlugin();
        plugin.setTenantServices(service, new ObjectMapper());
        RecordingBootstrapContext bootstrap = new RecordingBootstrapContext();
        plugin.configure(bootstrap);
        return bootstrap;
    }

    private static EndpointInvocation<Object> invocation(Object body, Map<String, String> pathVariables) {
        return new EndpointInvocation<>(
            body,
            pathVariables,
            Map.of(),
            Map.of(),
            java.util.Optional.empty(),
            java.util.Optional.of("operator-1"),
            java.util.Optional.of("trace-1"),
            Instant.now().plusSeconds(30));
    }

    private static final class RecordingBootstrapContext implements PluginBootstrapContext {
        private final Map<String, EndpointHandler<?, ?>> endpoints = new LinkedHashMap<>();

        @Override
        public void bindEndpoint(String manifestEndpointId, EndpointHandler<?, ?> handler) {
            endpoints.put(manifestEndpointId, handler);
        }

        @Override
        public void bindQueryHandler(String manifestQueryId, QueryHandler<?, ?> handler) {
        }

        @Override
        public void bindCommandHandler(String manifestCommandId, CommandHandler<?> handler) {
        }

        @Override
        public void bindEventHandlerFactory(String manifestSubscriptionId, HandlerFactory<? extends EventHandler<?>> handler) {
        }

        @Override
        public void bindTask(String manifestTaskId, ManagedTask task) {
        }

        private EndpointHandler<?, ?> endpoint(String endpointId) {
            return endpoints.get(endpointId);
        }
    }

    private static final class RecordingTenantManagementService implements TenantManagementService {
        private final List<CreateTenantRequest> createdRequests = new ArrayList<>();
        private RuntimeException failure;
        private int calls;

        @Override
        public TenantDTO createTenant(CreateTenantRequest request) {
            called();
            createdRequests.add(request);
            return tenant(7L, request.getCode(), request.getName());
        }

        @Override
        public TenantDTO getTenantById(Long tenantId) {
            called();
            return tenant(tenantId, "acme-corp", "Acme Corporation");
        }

        @Override
        public TenantDTO getTenantByCode(String code) {
            called();
            return tenant(7L, code, "Acme Corporation");
        }

        @Override
        public List<TenantDTO> listTenants() {
            called();
            return List.of(tenant(7L, "acme-corp", "Acme Corporation"));
        }

        @Override
        public TenantDTO activateTenant(Long tenantId) {
            called();
            return tenant(tenantId, "acme-corp", "Acme Corporation");
        }

        @Override
        public TenantDTO suspendTenant(Long tenantId) {
            called();
            return tenant(tenantId, "acme-corp", "Acme Corporation");
        }

        @Override
        public List<TenantMemberDTO> listMembers(Long tenantId) {
            called();
            TenantMemberDTO member = new TenantMemberDTO();
            member.setTenantId(tenantId);
            member.setIdentityId(1001L);
            member.setMemberType("OWNER");
            member.setStatus("ACTIVE");
            return List.of(member);
        }

        private void called() {
            calls++;
            if (failure != null) {
                throw failure;
            }
        }

        private static TenantDTO tenant(Long id, String code, String name) {
            return new TenantDTO(
                id,
                code,
                name,
                "ACTIVE",
                "owner@example.com",
                OffsetDateTime.now(),
                OffsetDateTime.now());
        }
    }
}
