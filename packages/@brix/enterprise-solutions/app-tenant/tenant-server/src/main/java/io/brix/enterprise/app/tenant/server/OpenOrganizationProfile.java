package io.brix.enterprise.app.tenant.server;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import io.brix.enterprise.app.tenant.core.FirstOwnerAccepted;
import io.brix.enterprise.app.tenant.core.OrganizationProfiles;
import io.runtime.sdk.plugin.EventHandler;
import io.runtime.sdk.plugin.EventInvocation;

/**
 * Opens the organization profile of a tenant once its first owner accepted.
 *
 * <p>The runtime calls it inside the plugin's unit of work, in the event's tenant, and records the event in
 * {@code app_tenant_inbox} in the same transaction: the profile, the event it publishes and the receipt commit together,
 * and a redelivered event does not reach it again. When it fails, all of it rolls back and the runtime tries again.</p>
 */
final class OpenOrganizationProfile implements EventHandler<FirstOwnerAccepted> {

    private final OrganizationProfiles profiles;

    OpenOrganizationProfile(OrganizationProfiles profiles) {
        this.profiles = Objects.requireNonNull(profiles, "profiles must not be null");
    }

    @Override
    public CompletionStage<Void> handle(EventInvocation<FirstOwnerAccepted> invocation) {
        profiles.open(invocation.event().payload());
        return CompletableFuture.completedFuture(null);
    }
}
