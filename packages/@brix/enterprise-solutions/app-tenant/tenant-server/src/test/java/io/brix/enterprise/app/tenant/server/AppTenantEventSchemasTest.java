package io.brix.enterprise.app.tenant.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.Test;

import tools.jackson.core.JacksonException;

import io.brix.enterprise.app.tenant.api.AppTenantEvents;
import io.brix.enterprise.app.tenant.api.OrganizationProfileChangedPayload;
import io.brix.enterprise.app.tenant.core.FirstOwnerAccepted;
import io.runtime.orchestrator.event.MessagePayloads;
import io.runtime.orchestrator.event.conformance.EventSchemaContract;

/**
 * The payloads app-tenant publishes and reads, as the runtime writes and reads them.
 */
class AppTenantEventSchemasTest {

    /** One that drifts from the schema the manifest names fails the build, not the subscribers. */
    @Test
    void everyPublishedEventMatchesItsSchema() {
        EventSchemaContract.verify(AppTenantPlugin.class, Map.of(
            AppTenantEvents.ORGANIZATION_PROFILE_CHANGED, new OrganizationProfileChangedPayload(42L, 1001L, 1L)));
    }

    /** The runtime reads a missing member as null, or as 0 into a primitive: 0 would become the tenant's contact. */
    @Test
    void anAcceptanceWithoutItsTenantOrMemberIsRefused() {
        assertEquals(new FirstOwnerAccepted(42L, 1001L), MessagePayloads.read(
            "{\"tenantId\":42,\"memberId\":1001,\"profileId\":1,\"invitationId\":2}", FirstOwnerAccepted.class));
        assertThrows(JacksonException.class, () -> MessagePayloads.read("{\"tenantId\":42}", FirstOwnerAccepted.class));
        assertThrows(JacksonException.class, () -> MessagePayloads.read("{\"memberId\":1001}", FirstOwnerAccepted.class));
    }
}
