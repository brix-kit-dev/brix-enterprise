package io.brix.enterprise.app.tenant.api;

/**
 * What {@code GET /api/app-tenant/organization-profile} takes, as
 * {@code brix://schemas/app-tenant/organization-profile-request/1.0.0} describes it: nothing. The tenant is the
 * caller's, from the verified token.
 */
public record OrganizationProfileRequest() {
}
