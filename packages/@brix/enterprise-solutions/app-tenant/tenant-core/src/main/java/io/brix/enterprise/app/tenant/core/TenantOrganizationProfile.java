package io.brix.enterprise.app.tenant.core;

import java.time.OffsetDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;

import org.springframework.data.domain.Persistable;

import io.brix.enterprise.app.tenant.api.OrganizationProfile;

/**
 * How an organization that uses the platform presents itself: one row a tenant, an enterprise extension of the tenant
 * that platform-tenant owns (multi-tenant BRX-TENANT-OWNER-003). The contact is a member of the tenant, held as the
 * opaque id platform-tenant gave, without a foreign key.
 *
 * <p>It is not platform-tenant's {@code sys_organization}, the departments inside a tenant.</p>
 */
@Entity
@Table(name = "app_tenant_organization_profile")
public class TenantOrganizationProfile implements Persistable<Long> {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private Long tenantId;

    @Column(name = "contact_member_id", nullable = false)
    private long contactMemberId;

    @Column(name = "introduction", nullable = false, length = 500)
    private String introduction;

    /** 1 when the profile is made; each change takes the next one when it is flushed, and fails if another was first. */
    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Transient
    private boolean fresh = true;

    protected TenantOrganizationProfile() {
    }

    static TenantOrganizationProfile create(long id, long tenantId, long contactMemberId, String introduction,
            OffsetDateTime now) {
        TenantOrganizationProfile profile = new TenantOrganizationProfile();
        profile.id = id;
        profile.tenantId = tenantId;
        profile.version = 1;
        profile.createdAt = Objects.requireNonNull(now, "now must not be null");
        profile.replace(contactMemberId, introduction, now);
        return profile;
    }

    void replace(long contactMemberId, String introduction, OffsetDateTime now) {
        this.contactMemberId = contactMemberId;
        this.introduction = Objects.requireNonNull(introduction, "introduction must not be null");
        this.updatedAt = Objects.requireNonNull(now, "now must not be null");
    }

    @PostPersist
    @PostLoad
    void stored() {
        fresh = false;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return fresh;
    }

    long tenantId() {
        return tenantId;
    }

    long contactMemberId() {
        return contactMemberId;
    }

    long version() {
        return version;
    }

    OrganizationProfile view() {
        return new OrganizationProfile(String.valueOf(contactMemberId), introduction, version);
    }
}
