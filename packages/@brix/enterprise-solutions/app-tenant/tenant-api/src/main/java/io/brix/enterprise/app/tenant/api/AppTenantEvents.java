package io.brix.enterprise.app.tenant.api;

/**
 * The events app-tenant publishes, as its manifest declares them under {@code events.publishes}. A subscriber names the
 * publisher in its subscription as {@code publisherPolicyRef: app-tenant-owner}.
 */
public final class AppTenantEvents {

    /** The publishing plugin. */
    public static final String PUBLISHER = "app-tenant";

    /**
     * A tenant's organization profile was created or changed: STANDARD, through the outbox; payload
     * {@link OrganizationProfileChangedPayload}.
     */
    public static final String ORGANIZATION_PROFILE_CHANGED = "TenantOrganizationProfileChanged";

    private AppTenantEvents() {
    }
}
