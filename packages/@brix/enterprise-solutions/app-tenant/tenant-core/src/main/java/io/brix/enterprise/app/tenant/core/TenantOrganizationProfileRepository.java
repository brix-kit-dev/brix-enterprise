package io.brix.enterprise.app.tenant.core;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * The organization profiles, reached only through {@code PersistenceCapability.repository(...)} inside the plugin's unit
 * of work.
 */
public interface TenantOrganizationProfileRepository extends JpaRepository<TenantOrganizationProfile, Long> {

    Optional<TenantOrganizationProfile> findByTenantId(Long tenantId);
}
