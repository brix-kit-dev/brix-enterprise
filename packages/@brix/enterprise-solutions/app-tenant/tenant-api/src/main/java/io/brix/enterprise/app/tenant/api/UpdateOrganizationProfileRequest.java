package io.brix.enterprise.app.tenant.api;

/**
 * The body of {@code PUT /api/app-tenant/organization-profile}, as
 * {@code brix://schemas/app-tenant/update-organization-profile-request/1.0.0} describes it. It replaces the whole
 * profile.
 *
 * @param contactMemberId the member the organization is to be reached through
 * @param introduction how the organization introduces itself; empty for none
 * @param version the version the caller read, {@code 0} for a tenant without a profile
 */
public record UpdateOrganizationProfileRequest(String contactMemberId, String introduction, long version) {
}
