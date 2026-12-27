package io.brix.enterprise.app.tenant.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import io.brix.enterprise.app.tenant.api.OrganizationProfile;
import io.brix.enterprise.app.tenant.api.OrganizationProfileChangedPayload;
import io.brix.enterprise.app.tenant.api.UpdateOrganizationProfileRequest;
import io.brix.platform.tenant.api.PlatformTenantQueries;
import io.brix.platform.tenant.api.TenantReference;
import io.brix.platform.tenant.api.TenantReferenceQuery;
import io.runtime.sdk.capability.EventBusCapability;
import io.runtime.sdk.capability.IdGeneratorCapability;
import io.runtime.sdk.capability.PersistenceCapability;
import io.runtime.sdk.capability.PersistenceCapabilityException;
import io.runtime.sdk.capability.UnitOfWork;
import io.runtime.sdk.event.IntegrationEvent;
import io.runtime.sdk.query.QueryClient;
import io.runtime.sdk.query.QueryType;

/** The rules of an organization profile; tenant-e2e runs them through the plugin runtime and the database. */
class OrganizationProfilesTest {

    private static final long TENANT = 42L;
    private static final long OWNER = 1001L;
    private static final long COLLEAGUE = 1002L;
    private static final long SUSPENDED = 1003L;

    private final Map<Long, TenantOrganizationProfile> stored = new HashMap<>();
    private final Map<Long, Boolean> memberships = Map.of(OWNER, true, COLLEAGUE, true, SUSPENDED, false);
    private final List<TenantReferenceQuery> asked = new ArrayList<>();
    private final List<Object> published = new ArrayList<>();
    /** What the database refuses the next write with, or null. */
    private PersistenceCapabilityException.Code refusal;
    private final OrganizationProfiles profiles = new OrganizationProfiles(persistence(),
        only(EventBusCapability.class, "publishIntegration", argument -> {
            published.add(((IntegrationEvent) argument).payload());
            return null;
        }),
        only(IdGeneratorCapability.class, "generate", none -> "7001"), members(), Clock.fixed(Instant.parse("2026-12-19T09:00:00Z"), ZoneOffset.UTC));

    @Test
    void theFirstOwnerIsTheContactOfANewTenant() {
        profiles.open(new FirstOwnerAccepted(TENANT, OWNER));

        assertEquals(new OrganizationProfile("1001", "", 1L), profiles.show(TENANT));
        assertEquals(List.of(new OrganizationProfileChangedPayload(TENANT, OWNER, 1L)), published);
    }

    @Test
    void aProfileTheOwnerWroteBeforeTheEventArrivedStays() {
        profiles.replace(TENANT, new UpdateOrganizationProfileRequest("1002", "A clinic", 0L));

        profiles.open(new FirstOwnerAccepted(TENANT, OWNER));

        assertEquals(new OrganizationProfile("1002", "A clinic", 1L), profiles.show(TENANT));
        assertEquals(1, published.size());
    }

    @Test
    void aTenantWithoutAProfileIsToldSo() {
        profiles.open(new FirstOwnerAccepted(TENANT + 1, OWNER));

        AppTenantException none = assertThrows(AppTenantException.class, () -> profiles.show(TENANT));
        assertEquals(AppTenantException.Code.PROFILE_NOT_FOUND, none.errorCode());
    }

    @Test
    void anUpdateReplacesTheWholeProfileAndPublishesTheNextVersion() {
        profiles.open(new FirstOwnerAccepted(TENANT, OWNER));
        profiles.replace(TENANT, new UpdateOrganizationProfileRequest("1002", "A clinic", 1L));

        assertEquals(new OrganizationProfile("1001", "", 3L),
            profiles.replace(TENANT, new UpdateOrganizationProfileRequest("1001", "", 2L)));
        assertEquals(List.of(
            new OrganizationProfileChangedPayload(TENANT, OWNER, 1L),
            new OrganizationProfileChangedPayload(TENANT, COLLEAGUE, 2L),
            new OrganizationProfileChangedPayload(TENANT, OWNER, 3L)), published);
    }

    @Test
    void anUpdateOfAnotherVersionThanTheCurrentOneChangesNothing() {
        assertRefused(AppTenantException.Code.PROFILE_CHANGED, new UpdateOrganizationProfileRequest("1001", "", 1L));
        profiles.open(new FirstOwnerAccepted(TENANT, OWNER));

        assertRefused(AppTenantException.Code.PROFILE_CHANGED, new UpdateOrganizationProfileRequest("1002", "", 0L));
        assertRefused(AppTenantException.Code.PROFILE_CHANGED, new UpdateOrganizationProfileRequest("1002", "", 2L));

        assertEquals(new OrganizationProfile("1001", "", 1L), profiles.show(TENANT));
        assertEquals(1, published.size());
    }

    /** Both calls read the same version, so only the database can tell the later one; the caller gets one answer. */
    @Test
    void anUpdateThatLostToOneMadeAtTheSameTimeIsToldThatTheProfileChanged() {
        refusal = PersistenceCapabilityException.Code.UNIQUE_CONSTRAINT_VIOLATION;
        AppTenantException lost =
            assertRefused(AppTenantException.Code.PROFILE_CHANGED, new UpdateOrganizationProfileRequest("1001", "", 0L));
        // The platform looks there for what the database did.
        assertEquals(refusal, assertInstanceOf(PersistenceCapabilityException.class, lost.getCause()).code());

        refusal = null;
        profiles.open(new FirstOwnerAccepted(TENANT, OWNER));
        refusal = PersistenceCapabilityException.Code.OPTIMISTIC_LOCK_CONFLICT;
        assertRefused(AppTenantException.Code.PROFILE_CHANGED, new UpdateOrganizationProfileRequest("1002", "", 1L));

        refusal = PersistenceCapabilityException.Code.UNAVAILABLE;
        PersistenceCapabilityException unavailable = assertThrows(PersistenceCapabilityException.class,
            () -> profiles.replace(TENANT, new UpdateOrganizationProfileRequest("1002", "", 1L)));
        assertEquals(refusal, unavailable.code());
        assertEquals(1, published.size());
    }

    @Test
    void onlyAnActiveMemberIsAContact() {
        assertRefused(AppTenantException.Code.CONTACT_NOT_ACTIVE, new UpdateOrganizationProfileRequest("1003", "", 0L));
        assertRefused(AppTenantException.Code.CONTACT_NOT_ACTIVE, new UpdateOrganizationProfileRequest("9999", "", 0L));
        assertEquals(List.of(new TenantReferenceQuery(SUSPENDED, TenantReferenceQuery.RefKind.MEMBER),
            new TenantReferenceQuery(9999L, TenantReferenceQuery.RefKind.MEMBER)), asked);

        // 19 digits, which the request schema admits, beyond a long: nobody's id, so nobody is asked.
        assertRefused(AppTenantException.Code.CONTACT_NOT_ACTIVE,
            new UpdateOrganizationProfileRequest("9999999999999999999", "", 0L));
        assertEquals(2, asked.size());
        assertEquals(Map.of(), stored);
        assertEquals(List.of(), published);
    }

    private AppTenantException assertRefused(AppTenantException.Code code, UpdateOrganizationProfileRequest request) {
        AppTenantException refused = assertThrows(AppTenantException.class, () -> profiles.replace(TENANT, request));
        assertEquals(code, refused.errorCode());
        return refused;
    }

    private PersistenceCapability persistence() {
        TenantOrganizationProfileRepository repository = (TenantOrganizationProfileRepository) Proxy.newProxyInstance(
            TenantOrganizationProfileRepository.class.getClassLoader(),
            new Class<?>[] {TenantOrganizationProfileRepository.class},
            (proxy, method, arguments) -> switch (method.getName()) {
                case "findByTenantId" -> Optional.ofNullable(stored.get((Long) arguments[0]));
                case "saveAndFlush" -> flushed((TenantOrganizationProfile) arguments[0]);
                default -> throw new UnsupportedOperationException(method.getName());
            });
        UnitOfWork unitOfWork = new UnitOfWork() {
            @Override
            public <T> T required(Supplier<T> work) {
                return work.get();
            }

            @Override
            public <T> T readOnly(Supplier<T> work) {
                return work.get();
            }
        };
        return new PersistenceCapability() {
            @Override
            public <R> R repository(Class<R> repositoryType) {
                return repositoryType.cast(repository);
            }

            @Override
            public UnitOfWork unitOfWork() {
                return unitOfWork;
            }
        };
    }

    /** As the database does: a new row keeps its version, a changed one takes the next. */
    private TenantOrganizationProfile flushed(TenantOrganizationProfile profile) throws ReflectiveOperationException {
        if (refusal != null) {
            throw new PersistenceCapabilityException(refusal, Map.of());
        }
        if (profile.isNew()) {
            profile.stored();
        } else {
            Field version = TenantOrganizationProfile.class.getDeclaredField("version");
            version.setAccessible(true);
            version.setLong(profile, profile.version() + 1);
        }
        stored.put(profile.tenantId(), profile);
        return profile;
    }

    /** A capability of which the service may call one method only. */
    private static <C> C only(Class<C> capability, String name, Function<Object, Object> answer) {
        return capability.cast(Proxy.newProxyInstance(capability.getClassLoader(), new Class<?>[] {capability},
            (proxy, method, arguments) -> {
                if (!name.equals(method.getName()) || arguments != null && arguments.length > 1) {
                    throw new UnsupportedOperationException(method.toString());
                }
                return answer.apply(arguments == null ? null : arguments[0]);
            }));
    }

    private QueryClient<TenantReferenceQuery, Optional<TenantReference>> members() {
        return new QueryClient<>() {
            @Override
            public Optional<TenantReference> execute(TenantReferenceQuery query) {
                asked.add(query);
                return Optional.ofNullable(memberships.get(query.refId())).map(TenantReference::new);
            }

            @Override
            public QueryType<TenantReferenceQuery, Optional<TenantReference>> type() {
                return PlatformTenantQueries.TENANT_REFERENCE;
            }
        };
    }
}
