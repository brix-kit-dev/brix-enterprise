package io.brix.enterprise.app.tenant.api;

/**
 * The payload of {@code TenantOrganizationProfileChanged}, as
 * {@code brix://schemas/app-tenant/tenant-organization-profile-changed/1.0.0} describes it.
 *
 * @param tenantId the tenant
 * @param contactMemberId the member the organization is reached through, by the id platform-tenant gave
 * @param version the profile's version after the change
 */
public record OrganizationProfileChangedPayload(long tenantId, long contactMemberId, long version) {
}
