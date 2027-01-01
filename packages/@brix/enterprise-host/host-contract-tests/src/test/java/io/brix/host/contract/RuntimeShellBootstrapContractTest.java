/*
 * Copyright 2026 Brix Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.brix.host.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.security.Principal;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import io.brix.platform.audit.internal.PlatformAuditAdministration;
import io.brix.platform.identity.internal.PlatformBootstrapAdministration;
import io.brix.platform.identity.internal.PlatformIdentityAdministration;
import io.brix.platform.tenant.internal.TenantAdministration;
import io.brix.platform.tenant.service.InviteeService;
import io.brix.platform.tenant.service.MemberInvitationService;
import io.brix.platform.tenant.service.TenantMemberService;
import io.runtime.orchestrator.bootstrap.HostBootstrapCoordinator;
import io.runtime.orchestrator.bootstrap.HostRuntimeOperationalView;
import io.runtime.orchestrator.bootstrap.ModuleMetrics;
import io.runtime.orchestrator.bootstrap.RuntimeShellBootstrap;
import io.runtime.orchestrator.bootstrap.RuntimeShellBootstrapHandle;
import io.runtime.orchestrator.capability.DefaultCapabilityRegistry;
import io.runtime.orchestrator.endpoint.ContractWrites;
import io.runtime.orchestrator.endpoint.DefaultPluginEndpointDispatcher;
import io.runtime.orchestrator.endpoint.EndpointAccessDeniedException;
import io.runtime.orchestrator.endpoint.EndpointMetrics;
import io.runtime.orchestrator.endpoint.EndpointPolicies;
import io.runtime.orchestrator.endpoint.EndpointTracing;
import io.runtime.orchestrator.endpoint.OwnerEndpointIdempotency;
import io.runtime.orchestrator.external.ExternalHttpGateway;
import io.runtime.orchestrator.external.ExternalHttpMetrics;
import io.runtime.orchestrator.external.ExternalHttpProperties;
import io.runtime.orchestrator.external.ExternalHttpRuntime;
import io.runtime.orchestrator.external.ExternalHttpTracing;
import io.runtime.orchestrator.external.ExternalServiceDirectory;
import io.runtime.orchestrator.external.ExternalTargetPolicy;
import io.runtime.orchestrator.external.JdkExternalHttpTransport;
import io.runtime.orchestrator.internalcontract.InternalContractBinder;
import io.runtime.orchestrator.internalcontract.ServiceLoaderInternalContractProviderDiscovery;
import io.runtime.orchestrator.operational.OperationalModuleRuntimeManager;
import io.runtime.orchestrator.operational.OperationalRuntimeException;
import io.runtime.orchestrator.operational.RuntimeMessageView;
import io.runtime.orchestrator.operational.ServiceLoaderOperationalModuleDiscovery;
import io.runtime.orchestrator.persistence.OwnerPersistenceProvider;
import io.runtime.orchestrator.persistence.OwnerUnitOfWorkEndpointBoundary;
import io.runtime.orchestrator.plugin.ClasspathPluginRuntimeDescriptorResolver;
import io.runtime.orchestrator.plugin.PluginRuntimeException;
import io.runtime.orchestrator.plugin.PluginRuntimeManager;
import io.runtime.orchestrator.plugin.PluginRuntimeState;
import io.runtime.orchestrator.plugin.ServiceLoaderPluginDiscovery;
import io.runtime.orchestrator.query.InProcessQueryTransport;
import io.runtime.orchestrator.query.QueryGateway;
import io.runtime.orchestrator.query.QueryMetrics;
import io.runtime.orchestrator.query.QueryRuntime;
import io.runtime.orchestrator.query.QuerySettings;
import io.runtime.orchestrator.query.QueryTracing;
import io.runtime.orchestrator.task.TaskProperties;
import io.runtime.sdk.capability.AuthCapability;
import io.runtime.sdk.capability.EventBusCapability;
import io.runtime.sdk.capability.IdGeneratorCapability;
import io.runtime.sdk.capability.PersistenceCapability;
import io.runtime.sdk.capability.UnitOfWork;
import io.runtime.sdk.internalcontract.InternalContractProvider;
import io.runtime.sdk.plugin.BrixHealth;
import io.runtime.sdk.plugin.BrixPlugin;
import io.runtime.sdk.plugin.PluginLifecycleState;

/**
 * Contract tests for v3.0.10 Host to Runtime Shell bootstrap integration.
 *
 * <p>The test module assembles the platform modules as test dependencies, then
 * verifies discovery and readiness through Runtime Shell APIs only. Test source
 * does not import plugin implementation, controller, service, entity,
 * repository, or mapper types, except the services of a plugin's own that
 * its manifest requires: a host has them from the plugin's
 * auto-configuration, and here the registry gets them by hand.</p>
 *
 * @author Brix Architecture Team
 * @since 3.0.10
 */
class RuntimeShellBootstrapContractTest {

    private static final String PLATFORM_ADMIN_MODULE_ID = "platform-admin";
    private static final String PLATFORM_AUDIT_PLUGIN_ID = "platform-audit";
    private static final String PLATFORM_IDENTITY_PLUGIN_ID = "platform-identity";
    private static final String PLATFORM_TENANT_PLUGIN_ID = "platform-tenant";

    /** The platform's plugins the standalone Host requires: platform-admin takes the contracts of all three. */
    private static final List<String> PLATFORM_PLUGIN_IDS =
        List.of(PLATFORM_IDENTITY_PLUGIN_ID, PLATFORM_AUDIT_PLUGIN_ID, PLATFORM_TENANT_PLUGIN_ID);

    private static final OwnerPersistenceProvider OWNER_PERSISTENCE = new OwnerPersistenceProvider() {
        @Override
        public Optional<PersistenceCapability> forOwner(String ownerId) {
            return ownsData(ownerId) ? Optional.of(ContractOwnerPersistence.INSTANCE) : Optional.empty();
        }

        /** Each owner's own event bus, as the Host's persistence adapter gives it; the Host has none (D249, D259). */
        @Override
        public Optional<EventBusCapability> eventBusFor(String ownerId) {
            return ownsData(ownerId) ? Optional.of(throwingProxy(EventBusCapability.class)) : Optional.empty();
        }
    };

    @Test
    void phase1RuntimeHostBootstrapDiscoversAndStartsRequiredComposition() {
        DefaultPluginEndpointDispatcher dispatcher = dispatcher();
        RuntimeShellBootstrap bootstrap = hostBootstrap(
            dispatcher,
            PLATFORM_PLUGIN_IDS,
            List.of(PLATFORM_ADMIN_MODULE_ID),
            OWNER_PERSISTENCE);

        RuntimeShellBootstrapHandle handle = bootstrap.start();
        List<PluginRuntimeState> states = bootstrap.pluginStates();

        assertThat(bootstrap.ready()).isTrue();
        assertThat(handle.ready()).isTrue();
        assertThat(states)
            .anySatisfy(state -> {
                assertThat(state.identity().pluginId()).isEqualTo(PLATFORM_IDENTITY_PLUGIN_ID);
                assertThat(state.lifecycleState()).isEqualTo(PluginLifecycleState.STARTED);
                assertThat(state.ready()).isTrue();
            })
            .anySatisfy(state -> {
                assertThat(state.identity().pluginId()).isEqualTo(PLATFORM_TENANT_PLUGIN_ID);
                assertThat(state.lifecycleState()).isEqualTo(PluginLifecycleState.STARTED);
                assertThat(state.ready()).isTrue();
                assertThat(state.health().status()).isEqualTo(BrixHealth.Status.UP);
            });
        assertThat(bootstrap.operationalStates())
            .singleElement()
            .satisfies(state -> {
                assertThat(state.identity().moduleId()).isEqualTo(PLATFORM_ADMIN_MODULE_ID);
                assertThat(state.lifecycleState()).isEqualTo(PluginLifecycleState.STARTED);
                assertThat(state.ready()).isTrue();
                assertThat(state.entriesPublished()).isTrue();
            });
        assertThat(dispatcher.routes())
            .anySatisfy(route -> {
                assertThat(route.pluginId()).isEqualTo(PLATFORM_ADMIN_MODULE_ID);
                assertThat(route.path()).startsWith("/api/platform/");
            })
            .anySatisfy(route -> {
                assertThat(route.pluginId()).isEqualTo(PLATFORM_TENANT_PLUGIN_ID);
                assertThat(route.endpointId()).isEqualTo("platform-tenant.session.v1");
                assertThat(route.path()).isEqualTo("/api/tenant/session");
            })
            .allSatisfy(route -> assertThat(route.pluginId()).isNotEqualTo("host-shell-standalone"));
        bootstrap.stop();
    }

    @Test
    void manifestGrantsAuthorizeTenantStaffAndRejectEndUsersBeforeHandlers() {
        DefaultPluginEndpointDispatcher dispatcher = dispatcher();
        RuntimeShellBootstrap bootstrap = hostBootstrap(
            dispatcher,
            PLATFORM_PLUGIN_IDS,
            List.of(PLATFORM_ADMIN_MODULE_ID),
            OWNER_PERSISTENCE);
        bootstrap.start();
        try {
            assertThat(invokeTenantSession(dispatcher, tenantCaller("actor", "MEMBER"))).isNotNull();

            assertThatThrownBy(() -> invokeTenantSession(dispatcher, tenantCaller("subject", "CUSTOMER")))
                .isInstanceOfSatisfying(EndpointAccessDeniedException.class, denied ->
                    assertThat(denied.errorCode()).isEqualTo(EndpointAccessDeniedException.TOKEN_NOT_ACCEPTED));

            Map<String, List<String>> forged = new HashMap<>(tenantCaller("actor", "CUSTOMER"));
            forged.put("x-auth-permission", List.of("tenant:profile:read"));
            assertThatThrownBy(() -> invokeTenantSession(dispatcher, forged))
                .isInstanceOfSatisfying(EndpointAccessDeniedException.class, denied ->
                    assertThat(denied.errorCode()).isEqualTo(EndpointAccessDeniedException.PERMISSION_DENIED));
        } finally {
            bootstrap.stop();
        }
    }

    private static Object invokeTenantSession(
            DefaultPluginEndpointDispatcher dispatcher,
            Map<String, List<String>> caller) {
        // The one way in: a body not read yet, here none (convergence list point 45k-2b-2).
        return dispatcher.invoke("GET", "/api/tenant/session", longest -> null, Map.of(), caller, traceId -> { });
    }

    private static Map<String, List<String>> tenantCaller(String tokenRole, String tenantRoleType) {
        return Map.of(
            "x-actor-id", List.of("2001"),
            "x-tenant-id", List.of("42"),
            "x-auth-token-role", List.of(tokenRole),
            "x-auth-token-type", List.of("access"),
            "x-auth-token-scope", List.of(tokenRole),
            "x-auth-tenant-role-type", List.of(tenantRoleType),
            "x-auth-tenant-ref-id", List.of("77"));
    }

    @Test
    void requiredTenantProviderMissingFromCompositionFailsFast() {
        RuntimeShellBootstrap bootstrap = hostBootstrap(
            dispatcher(),
            List.of("missing-required-plugin"),
            List.of(),
            OWNER_PERSISTENCE);

        assertThatThrownBy(bootstrap::start)
            .isInstanceOf(PluginRuntimeException.class)
            .hasMessageContaining("Required BrixPlugin provider(s) missing");
        assertThat(bootstrap.ready()).isFalse();
    }

    @Test
    void requiredPlatformAdminOperationalModuleMissingFailsFast() {
        OperationalModuleRuntimeManager manager = operationalManager(
            registryWithHostRequiredCapabilities(),
            List::of,
            List.of(PLATFORM_ADMIN_MODULE_ID));

        assertThatThrownBy(manager::prepare)
            .isInstanceOf(OperationalRuntimeException.class)
            .hasMessageContaining("Required operational provider(s) missing");
        assertThat(manager.ready()).isFalse();
    }

    @Test
    void platformAdminOperationalProviderIsServiceLoaderDiscovered() {
        var discovered = new ServiceLoaderOperationalModuleDiscovery().discover();

        assertThat(discovered)
            .anySatisfy(module -> {
                assertThat(module.descriptor().identity().moduleId()).isEqualTo(PLATFORM_ADMIN_MODULE_ID);
                assertThat(module.descriptor().endpoints().values())
                    .isNotEmpty()
                    .allSatisfy(endpoint -> assertThat(endpoint.path()).startsWith("/api/platform/"));
            });
    }

    @Test
    void identityRequiresItsOwnerPersistenceUnit() {
        RuntimeShellBootstrap bootstrap = hostBootstrap(
            dispatcher(),
            PLATFORM_PLUGIN_IDS,
            List.of(PLATFORM_ADMIN_MODULE_ID),
            OwnerPersistenceProvider.none());

        assertThatThrownBy(bootstrap::start)
            .hasMessageContaining(PersistenceCapability.class.getName());
    }

    /** platform-tenant's FIRST_OWNER acceptance replays its answer, so a host needs the owners' store to publish it. */
    private static DefaultPluginEndpointDispatcher dispatcher() {
        OwnerEndpointIdempotency answers = throwingProxy(OwnerEndpointIdempotency.class);
        return new DefaultPluginEndpointDispatcher(EndpointPolicies.Limits.defaults(Duration.ofSeconds(30)),
            new OwnerUnitOfWorkEndpointBoundary(OwnerPersistenceProvider.none()), JsonMapper.builder().build(),
            EndpointTracing.NOOP, EndpointMetrics.NOOP, () -> answers);
    }

    private static RuntimeShellBootstrap hostBootstrap(
            DefaultPluginEndpointDispatcher dispatcher,
            List<String> requiredPlugins,
            List<String> requiredOperationalModules,
            OwnerPersistenceProvider ownerPersistence) {
        DefaultCapabilityRegistry registry = registryWithHostRequiredCapabilities();
        InternalContractBinder internalContracts = internalContracts(registry, ownerPersistence);
        HostRuntimeOperationalView runtimeView = new HostRuntimeOperationalView(requiredModules(
            requiredPlugins,
            requiredOperationalModules), throwingProxy(RuntimeMessageView.class));
        return new RuntimeShellBootstrap(new HostBootstrapCoordinator(
            runtimeManager(registry, requiredPlugins, internalContracts, ownerPersistence),
            operationalManager(
                registry,
                new ServiceLoaderOperationalModuleDiscovery()::discover,
                requiredOperationalModules,
                internalContracts,
                runtimeView),
            dispatcher,
            runtimeView,
            ignored -> { },
            ModuleMetrics.NOOP));
    }

    private static InternalContractBinder internalContracts(
            DefaultCapabilityRegistry registry,
            OwnerPersistenceProvider ownerPersistence) {
        return new InternalContractBinder(
            registry,
            registry,
            RuntimeShellBootstrapContractTest.class.getClassLoader(),
            ownerPersistence,
            new ContractWrites(() -> null, JsonMapper.builder().build()));
    }

    private static PluginRuntimeManager runtimeManager(
            DefaultCapabilityRegistry registry,
            List<String> requiredPlugins,
            InternalContractBinder internalContracts,
            OwnerPersistenceProvider ownerPersistence) {
        return new PluginRuntimeManager(
            new ServiceLoaderPluginDiscovery()::discover,
            new ClasspathPluginRuntimeDescriptorResolver(),
            registry,
            requiredPlugins,
            RuntimeShellBootstrapContractTest::internalContractProviders,
            internalContracts,
            ownerPersistence,
            hostQueries(ownerPersistence),
            new TaskProperties().limits(),
            noExternalServices(),
            () -> true);
    }

    /** The external calls of a host whose directory names no service. */
    private static ExternalHttpRuntime noExternalServices() {
        return new ExternalHttpRuntime(ExternalServiceDirectory.of(Map.of(), false),
            new ExternalHttpGateway(new ExternalHttpProperties().limits(), new JdkExternalHttpTransport(),
                new ExternalTargetPolicy(List.of()), ExternalHttpTracing.NOOP, ExternalHttpMetrics.NOOP), () -> false);
    }

    /**
     * The typed queries of the host profile: {@code brix.query.max-deadline: 10s} in application.yml, without which
     * platform-tenant, the provider of TenantReferenceQuery, does not start (root BRX-RS-MESSAGE-005).
     */
    private static QueryRuntime hostQueries(OwnerPersistenceProvider ownerPersistence) {
        return QueryRuntime.of(new QueryGateway(QuerySettings.defaults(Duration.ofSeconds(10)),
            new InProcessQueryTransport(ownerPersistence, QueryTracing.NOOP, Clock.systemUTC()),
            QueryTracing.NOOP, QueryMetrics.NOOP, Clock.systemUTC()));
    }

    private static OperationalModuleRuntimeManager operationalManager(
            DefaultCapabilityRegistry registry,
            java.util.function.Supplier<List<ServiceLoaderOperationalModuleDiscovery.DiscoveredOperationalModule>>
                discovery,
            List<String> requiredOperationalModules) {
        return operationalManager(
            registry,
            discovery,
            requiredOperationalModules,
            internalContracts(registry, OwnerPersistenceProvider.none()),
            new HostRuntimeOperationalView(requiredOperationalModules, throwingProxy(RuntimeMessageView.class)));
    }

    private static OperationalModuleRuntimeManager operationalManager(
            DefaultCapabilityRegistry registry,
            java.util.function.Supplier<List<ServiceLoaderOperationalModuleDiscovery.DiscoveredOperationalModule>>
                discovery,
            List<String> requiredOperationalModules,
            InternalContractBinder internalContracts,
            HostRuntimeOperationalView runtimeView) {
        return new OperationalModuleRuntimeManager(
            discovery,
            RuntimeShellBootstrapContractTest::internalContractProviders,
            internalContracts,
            runtimeView,
            requiredOperationalModules);
    }

    private static DefaultCapabilityRegistry registryWithHostRequiredCapabilities() {
        DefaultCapabilityRegistry registry = new DefaultCapabilityRegistry();
        registry.register(AuthCapability.class, new ContractAuthCapability());
        // platform-audit's identity audit fact handler takes the Host's id generator when it is created (P4c).
        registry.register(IdGeneratorCapability.class, throwingProxy(IdGeneratorCapability.class));
        registry.register(TenantAdministration.class, throwingProxy(TenantAdministration.class));
        // Services of platform-tenant's own, which its handlers take from the plugin's context.
        registry.register(TenantMemberService.class, throwingProxy(TenantMemberService.class));
        registry.register(MemberInvitationService.class, throwingProxy(MemberInvitationService.class));
        registry.register(InviteeService.class, throwingProxy(InviteeService.class));
        registry.register(PlatformBootstrapAdministration.class, throwingProxy(PlatformBootstrapAdministration.class));
        registry.register(PlatformIdentityAdministration.class, throwingProxy(PlatformIdentityAdministration.class));
        registry.register(PlatformAuditAdministration.class, throwingProxy(PlatformAuditAdministration.class));
        return registry;
    }

    private static List<InternalContractProvider> internalContractProviders() {
        return new ServiceLoaderInternalContractProviderDiscovery(
            RuntimeShellBootstrapContractTest.class.getClassLoader()).discover().stream()
            .map(ServiceLoaderInternalContractProviderDiscovery.DiscoveredInternalContractProvider::provider)
            .toList();
    }

    private static List<String> requiredModules(
            List<String> requiredPlugins,
            List<String> requiredOperationalModules) {
        List<String> required = new ArrayList<>();
        required.addAll(requiredPlugins);
        required.addAll(requiredOperationalModules);
        return List.copyOf(required);
    }

    private static boolean ownsData(String ownerId) {
        return PLATFORM_PLUGIN_IDS.contains(ownerId);
    }

    private static <T> T throwingProxy(Class<T> contractType) {
        Object proxy = Proxy.newProxyInstance(
            RuntimeShellBootstrapContractTest.class.getClassLoader(),
            new Class<?>[] {contractType},
            (target, method, args) -> {
                if (method.getDeclaringClass() == Object.class) {
                    return method.invoke(target, args);
                }
                throw new UnsupportedOperationException("Contract method is not invoked by Phase 1 bootstrap tests");
            });
        return contractType.cast(proxy);
    }

    /**
     * Owner persistence for the platform's plugins. Event handler factories take their repositories when the plugin
     * starts; Phase 1 bootstrap never calls them.
     */
    private enum ContractOwnerPersistence implements PersistenceCapability, UnitOfWork {
        INSTANCE;

        @Override
        public <R> R repository(Class<R> repositoryType) {
            return throwingProxy(repositoryType);
        }

        @Override
        public UnitOfWork unitOfWork() {
            return this;
        }

        @Override
        public <T> T required(Supplier<T> work) {
            return work.get();
        }

        @Override
        public <T> T readOnly(Supplier<T> work) {
            return work.get();
        }
    }

    private static final class ContractAuthCapability implements AuthCapability {

        @Override
        public Principal getCurrentPrincipal() {
            return () -> "runtime-shell-contract";
        }
    }
}
