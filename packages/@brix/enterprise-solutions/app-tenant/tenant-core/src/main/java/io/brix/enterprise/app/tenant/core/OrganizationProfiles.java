package io.brix.enterprise.app.tenant.core;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;

import io.brix.enterprise.app.tenant.api.OrganizationProfile;
import io.brix.enterprise.app.tenant.api.UpdateOrganizationProfileRequest;
import io.brix.platform.tenant.api.TenantReference;
import io.brix.platform.tenant.api.TenantReferenceQuery;
import io.runtime.sdk.capability.EventBusCapability;
import io.runtime.sdk.capability.IdGeneratorCapability;
import io.runtime.sdk.capability.PersistenceCapability;
import io.runtime.sdk.capability.PersistenceCapabilityException;
import io.runtime.sdk.query.QueryClient;

/**
 * The organization profiles, in the plugin's own data.
 *
 * <p>A profile and its {@link OrganizationProfileChanged} commit together or not at all: the event goes into the plugin's
 * outbox in the same unit of work, and the relay sends it after the commit. Who is a member of the tenant is
 * platform-tenant's to say: it is asked through its typed query, before anything is written.</p>
 */
public final class OrganizationProfiles {

    private final PersistenceCapability persistence;
    private final EventBusCapability events;
    private final IdGeneratorCapability ids;
    private final QueryClient<TenantReferenceQuery, Optional<TenantReference>> members;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param persistence the plugin's own persistence
     * @param events the plugin's event bus
     * @param ids the Host's id generator
     * @param members platform-tenant's query for a member or principal of the caller's tenant
     * @param clock the clock the rows are dated by
     */
    public OrganizationProfiles(PersistenceCapability persistence, EventBusCapability events, IdGeneratorCapability ids,
            QueryClient<TenantReferenceQuery, Optional<TenantReference>> members, Clock clock) {
        this.persistence = Objects.requireNonNull(persistence, "persistence must not be null");
        this.events = Objects.requireNonNull(events, "events must not be null");
        this.ids = Objects.requireNonNull(ids, "ids must not be null");
        this.members = Objects.requireNonNull(members, "members must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /**
     * Opens the profile of a tenant with its first owner as the contact, joining the delivery's unit of work. An owner
     * who was faster and wrote the profile already keeps it.
     *
     * @param accepted the first owner's acceptance
     */
    public void open(FirstOwnerAccepted accepted) {
        persistence.unitOfWork().required(() -> {
            if (profiles().findByTenantId(accepted.tenantId()).isEmpty()) {
                store(TenantOrganizationProfile.create(nextId(), accepted.tenantId(), accepted.memberId(), "", now()));
            }
            return null;
        });
    }

    /**
     * Shows the profile of a tenant.
     *
     * @param tenantId the caller's tenant
     * @return its profile
     * @throws AppTenantException when the tenant has none
     */
    public OrganizationProfile show(long tenantId) {
        return persistence.unitOfWork().readOnly(() -> profiles().findByTenantId(tenantId)
            .map(TenantOrganizationProfile::view)
            .orElseThrow(() -> new AppTenantException(AppTenantException.Code.PROFILE_NOT_FOUND)));
    }

    /**
     * Replaces the profile of a tenant, or makes it when the tenant has none.
     *
     * <p>Of two calls that read the same version and write at once, only the database can tell the later one. It gets
     * the same answer as a call that comes with an old version.</p>
     *
     * @param tenantId the caller's tenant
     * @param request the new profile and the version the caller read
     * @return the profile as it is now
     * @throws AppTenantException when the contact is no active member of the tenant, or the profile has another version
     */
    public OrganizationProfile replace(long tenantId, UpdateOrganizationProfileRequest request) {
        long contact = activeMember(request.contactMemberId());
        try {
            return persistence.unitOfWork().required(() -> write(tenantId, contact, request));
        } catch (PersistenceCapabilityException refused) {
            throw switch (refused.code()) {
                // Without its cause: the adapter answers with a persistence failure it finds among the causes.
                case OPTIMISTIC_LOCK_CONFLICT, UNIQUE_CONSTRAINT_VIOLATION ->
                    new AppTenantException(AppTenantException.Code.PROFILE_CHANGED);
                default -> refused;
            };
        }
    }

    private OrganizationProfile write(long tenantId, long contact, UpdateOrganizationProfileRequest request) {
        Optional<TenantOrganizationProfile> known = profiles().findByTenantId(tenantId);
        if (request.version() != known.map(TenantOrganizationProfile::version).orElse(0L)) {
            throw new AppTenantException(AppTenantException.Code.PROFILE_CHANGED);
        }
        if (known.isEmpty()) {
            return store(TenantOrganizationProfile.create(nextId(), tenantId, contact, request.introduction(), now()))
                .view();
        }
        known.get().replace(contact, request.introduction(), now());
        return store(known.get()).view();
    }

    /** Flushes first, so that the event carries the version the database took. */
    private TenantOrganizationProfile store(TenantOrganizationProfile profile) {
        TenantOrganizationProfile stored = profiles().saveAndFlush(profile);
        events.publishIntegration(new OrganizationProfileChanged(stored));
        return stored;
    }

    /** The runtime asks in the caller's tenant: a member of another tenant is not found, like one that does not exist. */
    private long activeMember(String memberId) {
        return parse(memberId)
            .filter(id -> members.execute(TenantReferenceQuery.builder().refId(id)
                .refKind(TenantReferenceQuery.RefKind.MEMBER).build()).filter(TenantReference::active).isPresent())
            .orElseThrow(() -> new AppTenantException(AppTenantException.Code.CONTACT_NOT_ACTIVE));
    }

    /** The request schema admits digits only; a number beyond a long names nobody. */
    private static Optional<Long> parse(String memberId) {
        try {
            return Optional.of(Long.parseLong(memberId));
        } catch (NumberFormatException beyondALong) {
            return Optional.empty();
        }
    }

    private TenantOrganizationProfileRepository profiles() {
        return persistence.repository(TenantOrganizationProfileRepository.class);
    }

    private long nextId() {
        return Long.parseLong(ids.generate());
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
