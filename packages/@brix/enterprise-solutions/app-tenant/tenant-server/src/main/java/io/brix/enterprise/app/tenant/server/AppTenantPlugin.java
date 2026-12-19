package io.brix.enterprise.app.tenant.server;

import java.time.Clock;
import java.util.concurrent.atomic.AtomicReference;

import io.brix.enterprise.app.tenant.core.OrganizationProfiles;
import io.brix.platform.tenant.api.PlatformTenantQueries;
import io.runtime.sdk.capability.EventBusCapability;
import io.runtime.sdk.capability.IdGeneratorCapability;
import io.runtime.sdk.capability.PersistenceCapability;
import io.runtime.sdk.capability.QueryCapability;
import io.runtime.sdk.plugin.BrixHealth;
import io.runtime.sdk.plugin.BrixPlugin;
import io.runtime.sdk.plugin.PluginBootstrapContext;
import io.runtime.sdk.plugin.PluginContext;

/**
 * What an enterprise adds to the tenants platform-tenant owns: for now the organization profile. It owns no tenant, no
 * member and no invitation (multi-tenant BRX-TENANT-OWNER-003).
 *
 * <p>It is also the business plugin the standard message link is tested with in the enterprise host: an event of another
 * plugin opens a profile, two endpoints show and replace it, a typed query of another plugin checks its contact, and
 * each change leaves as an event. The manifest declares all of it; this class binds the handlers.</p>
 */
public final class AppTenantPlugin implements BrixPlugin {

    private static final String SHOW = "app-tenant.organization-profile.show.v1";
    private static final String REPLACE = "app-tenant.organization-profile.replace.v1";
    private static final String OPEN = "app-tenant.organization-profile.open.v1";

    private final AtomicReference<BrixHealth> health = new AtomicReference<>(BrixHealth.down("not started"));

    @Override
    public void configure(PluginBootstrapContext bootstrap) {
        bootstrap.bindEndpointHandlerFactory(SHOW, context -> new ShowOrganizationProfile(profiles(context)));
        bootstrap.bindEndpointHandlerFactory(REPLACE, context -> new ReplaceOrganizationProfile(profiles(context)));
        bootstrap.bindEventHandlerFactory(OPEN, context -> new OpenOrganizationProfile(profiles(context)));
    }

    private static OrganizationProfiles profiles(PluginContext context) {
        return new OrganizationProfiles(
            context.require(PersistenceCapability.class),
            context.require(EventBusCapability.class),
            context.require(IdGeneratorCapability.class),
            context.require(QueryCapability.class).client(PlatformTenantQueries.TENANT_REFERENCE),
            Clock.systemUTC());
    }

    @Override
    public void onStart(PluginContext context) {
        health.set(BrixHealth.up());
    }

    @Override
    public void onStop() {
        health.set(BrixHealth.down("stopped"));
    }

    @Override
    public BrixHealth health() {
        return health.get();
    }
}
