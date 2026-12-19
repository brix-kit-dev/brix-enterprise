package io.brix.enterprise.app.tenant.api;

/**
 * A tenant's organization profile, as {@code brix://schemas/app-tenant/organization-profile/1.0.0} describes it: the
 * answer of both endpoints.
 *
 * @param contactMemberId the member the organization is reached through, a decimal string because a browser's number
 *     cannot hold it
 * @param introduction how the organization introduces itself; empty when it does not
 * @param version the profile's version, which an update names
 */
public record OrganizationProfile(String contactMemberId, String introduction, long version) {
}
