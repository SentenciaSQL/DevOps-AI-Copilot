-- Phase 6 security / tenancy foundation (idempotent for local Compose volumes)

CREATE TABLE IF NOT EXISTS organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(120) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS app_users (
    id UUID PRIMARY KEY,
    organization_id UUID REFERENCES organizations(id),
    email VARCHAR(320) NOT NULL UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    global_role VARCHAR(40) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS project_memberships (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    user_id UUID NOT NULL REFERENCES app_users(id),
    role VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (project_id, user_id)
);

CREATE TABLE IF NOT EXISTS environments (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    name VARCHAR(40) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (project_id, name)
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id UUID PRIMARY KEY,
    organization_id UUID,
    project_id UUID,
    actor_user_id UUID,
    action VARCHAR(120) NOT NULL,
    target_type VARCHAR(80),
    target_id VARCHAR(120),
    metadata_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS investigations (
    id UUID PRIMARY KEY,
    organization_id UUID,
    project_id UUID,
    created_by_user_id UUID,
    title VARCHAR(255) NOT NULL,
    incident_summary TEXT NOT NULL,
    affected_service VARCHAR(255),
    environment VARCHAR(40),
    status VARCHAR(40) NOT NULL,
    root_cause_summary TEXT,
    hypothesis_json TEXT,
    confirmed_findings_json TEXT,
    recommendations_json TEXT,
    evidence_json TEXT,
    ai_execution_id UUID,
    prompt_tokens INTEGER,
    completion_tokens INTEGER,
    estimated_cost_usd DOUBLE PRECISION,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS deployment_analyses (
    id UUID PRIMARY KEY,
    organization_id UUID,
    project_id UUID,
    service_name VARCHAR(255) NOT NULL,
    environment VARCHAR(40),
    current_version VARCHAR(120),
    previous_version VARCHAR(120),
    risk_level VARCHAR(40) NOT NULL,
    summary TEXT,
    suspicious_changes_json TEXT,
    evidence_json TEXT,
    created_by_user_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_created ON audit_logs(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_investigations_created ON investigations(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_memberships_user ON project_memberships(user_id);
