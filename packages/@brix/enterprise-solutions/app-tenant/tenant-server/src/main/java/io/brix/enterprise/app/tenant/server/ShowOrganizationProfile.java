package io.brix.enterprise.app.tenant.server;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import io.brix.enterprise.app.tenant.api.OrganizationProfile;
import io.brix.enterprise.app.tenant.api.OrganizationProfileRequest;
import io.brix.enterprise.app.tenant.core.OrganizationProfiles;
import io.runtime.sdk.plugin.EndpointInvocation;
import io.runtime.sdk.plugin.TypedEndpointHandler;

/**
 * {@code GET /api/app-tenant/organization-profile}: the organization profile of the caller's tenant, or
 * {@code app-tenant.profile_not_found} for a tenant that has none yet.
 */
final class ShowOrganizationProfile implements TypedEndpointHandler<OrganizationProfileRequest, OrganizationProfile> {

    private final OrganizationProfiles profiles;

    ShowOrganizationProfile(OrganizationProfiles profiles) {
        this.profiles = Objects.requireNonNull(profiles, "profiles must not be null");
    }

    @Override
    public CompletionStage<OrganizationProfile> handle(EndpointInvocation<OrganizationProfileRequest> request) {
        return CompletableFuture.completedFuture(profiles.show(Long.parseLong(request.tenantId().orElseThrow())));
    }
}
