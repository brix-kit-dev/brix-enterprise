package io.brix.enterprise.app.tenant.core;

import io.brix.enterprise.app.tenant.api.AppTenantEvents;
import io.brix.enterprise.app.tenant.api.OrganizationProfileChangedPayload;
import io.runtime.sdk.event.IntegrationEvent;

/**
 * A tenant's organization profile was created or changed. The manifest publishes it STANDARD: it goes into the plugin's
 * outbox in the unit of work that wrote the profile and reaches subscribers at least once after that commits. The
 * routing key is the tenant, so subscribers see one tenant's changes in their order.
 */
final class OrganizationProfileChanged extends IntegrationEvent {

    private static final long serialVersionUID = 1L;

    private final OrganizationProfileChangedPayload payload;

    OrganizationProfileChanged(TenantOrganizationProfile profile) {
        // The tenant makes it a TENANT event; the runtime binds the publisher itself.
        super(AppTenantEvents.PUBLISHER, String.valueOf(profile.tenantId()));
        this.payload = new OrganizationProfileChangedPayload(profile.tenantId(), profile.contactMemberId(),
            profile.version());
    }

    @Override
    public String eventTypeId() {
        return AppTenantEvents.ORGANIZATION_PROFILE_CHANGED;
    }

    @Override
    public String getRoutingKey() {
        return "tenant." + payload.tenantId();
    }

    @Override
    public Object payload() {
        return payload;
    }
}
