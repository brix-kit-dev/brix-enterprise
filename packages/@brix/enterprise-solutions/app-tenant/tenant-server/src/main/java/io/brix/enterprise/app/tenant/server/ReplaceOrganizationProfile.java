package io.brix.enterprise.app.tenant.server;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import io.brix.enterprise.app.tenant.api.OrganizationProfile;
import io.brix.enterprise.app.tenant.api.UpdateOrganizationProfileRequest;
import io.brix.enterprise.app.tenant.core.OrganizationProfiles;
import io.runtime.sdk.plugin.EndpointInvocation;
import io.runtime.sdk.plugin.TypedEndpointHandler;

/**
 * {@code PUT /api/app-tenant/organization-profile}: replaces the organization profile of the caller's tenant and answers
 * with it as it is now.
 *
 * <p>The runtime has checked the caller, the permission and the body, and runs this in the plugin's unit of work, bound
 * to the caller's tenant. The manifest declares {@code idempotency.mode: required}: a call repeated with its key gets
 * the kept answer, where the version it names would otherwise make it {@code app-tenant.profile_changed}.</p>
 */
final class ReplaceOrganizationProfile
        implements TypedEndpointHandler<UpdateOrganizationProfileRequest, OrganizationProfile> {

    private final OrganizationProfiles profiles;

    ReplaceOrganizationProfile(OrganizationProfiles profiles) {
        this.profiles = Objects.requireNonNull(profiles, "profiles must not be null");
    }

    @Override
    public CompletionStage<OrganizationProfile> handle(EndpointInvocation<UpdateOrganizationProfileRequest> request) {
        return CompletableFuture.completedFuture(
            profiles.replace(Long.parseLong(request.tenantId().orElseThrow()), request.body()));
    }
}
