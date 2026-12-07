CREATE TABLE mfa_enrollments (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    method VARCHAR(32) NOT NULL,
    secret_key_encrypted TEXT,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    enrolled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (tenant_id, user_id, method)
);

CREATE TABLE engagement_scopes_detailed (
    id UUID PRIMARY KEY,
    engagement_id UUID NOT NULL REFERENCES engagements(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    target VARCHAR(2048) NOT NULL,
    included BOOLEAN NOT NULL DEFAULT TRUE,
    approved BOOLEAN NOT NULL DEFAULT FALSE,
    approved_by VARCHAR(320),
    approved_at TIMESTAMPTZ,
    UNIQUE (engagement_id, tenant_id, target)
);

ALTER TABLE findings ADD COLUMN IF NOT EXISTS assigned_to VARCHAR(320);
ALTER TABLE findings ADD COLUMN IF NOT EXISTS target_date DATE;
ALTER TABLE findings ADD COLUMN IF NOT EXISTS retest_status VARCHAR(32);
ALTER TABLE findings ADD COLUMN IF NOT EXISTS closure_approved_by VARCHAR(320);
ALTER TABLE findings ADD COLUMN IF NOT EXISTS closure_approved_at TIMESTAMPTZ;

CREATE TABLE finding_status_history (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    finding_id UUID NOT NULL REFERENCES findings(id) ON DELETE CASCADE,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    changed_by VARCHAR(320),
    reason TEXT,
    changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
