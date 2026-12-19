-- app-tenant's business tables. The platform makes app_tenant_outbox, app_tenant_inbox and
-- app_tenant_endpoint_idempotency from its own versioned migrations (root BRX-RS-MESSAGE-026).

CREATE TABLE app_tenant_organization_profile (
    id                 BIGINT       PRIMARY KEY,
    tenant_id          BIGINT       NOT NULL,
    contact_member_id  BIGINT       NOT NULL,
    introduction       VARCHAR(500) NOT NULL,
    version            BIGINT       NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_app_tenant_organization_profile_tenant UNIQUE (tenant_id)
);

COMMENT ON TABLE app_tenant_organization_profile IS 'How a tenant''s organization presents itself, one row a tenant';
COMMENT ON COLUMN app_tenant_organization_profile.contact_member_id IS 'Member id of platform-tenant, opaque, without a foreign key';
