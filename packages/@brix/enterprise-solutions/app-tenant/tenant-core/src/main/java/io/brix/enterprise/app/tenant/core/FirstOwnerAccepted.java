package io.brix.enterprise.app.tenant.core;

import java.util.Objects;

/**
 * {@code TenantFirstOwnerAccepted} as this subscriber reads it: the fields it needs of the schema platform-tenant
 * publishes, {@code brix://schemas/platform-tenant/tenant-first-owner-accepted/1.0.0}. A subscriber keeps its own type,
 * so the two plugins share only the schema; the runtime decodes each delivery into it.
 *
 * <p>The runtime reads a member the payload does not have as null, or as 0 into a primitive, so the type says itself
 * what it cannot do without: such an event is parked.</p>
 *
 * @param tenantId the tenant
 * @param memberId its first owner
 */
public record FirstOwnerAccepted(Long tenantId, Long memberId) {

    /** Checks that both are there. */
    public FirstOwnerAccepted {
        Objects.requireNonNull(tenantId, "tenantId must not be null");
        Objects.requireNonNull(memberId, "memberId must not be null");
    }
}
