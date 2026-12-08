-- Phase 9 automation + Phase 10 tenancy/billing foundation

CREATE TABLE IF NOT EXISTS automation_rules (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    project_id UUID,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    trigger_type VARCHAR(80) NOT NULL,
    trigger_condition_json TEXT,
    action_type VARCHAR(80) NOT NULL,
    action_config_json TEXT,
    mcp_server_id UUID,
    mcp_tool_name VARCHAR(255),
    require_approval BOOLEAN NOT NULL DEFAULT TRUE,
    created_by_user_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS automation_runs (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    automation_rule_id UUID NOT NULL,
    status VARCHAR(40) NOT NULL,
    trigger_payload_json TEXT,
    result_summary TEXT,
    approval_id UUID,
    error_message TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    finished_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS subscription_plans (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    display_name VARCHAR(120) NOT NULL,
    description TEXT,
    max_users INTEGER NOT NULL,
    max_projects INTEGER NOT NULL,
    max_mcp_connections INTEGER NOT NULL,
    max_ai_executions_monthly INTEGER NOT NULL,
    max_automations INTEGER NOT NULL,
    stripe_price_id VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS organization_subscriptions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL UNIQUE,
    plan_code VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    stripe_customer_id VARCHAR(120),
    stripe_subscription_id VARCHAR(120),
    current_period_end TIMESTAMPTZ,
    ai_executions_used INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS organization_invitations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    email VARCHAR(320) NOT NULL,
    role VARCHAR(40) NOT NULL,
    token VARCHAR(120) NOT NULL UNIQUE,
    status VARCHAR(40) NOT NULL,
    invited_by_user_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at TIMESTAMPTZ
);

ALTER TABLE organizations ADD COLUMN IF NOT EXISTS settings_json TEXT;

CREATE INDEX IF NOT EXISTS idx_automation_rules_org ON automation_rules(organization_id);
CREATE INDEX IF NOT EXISTS idx_automation_runs_rule ON automation_runs(automation_rule_id);
CREATE INDEX IF NOT EXISTS idx_invitations_org ON organization_invitations(organization_id);
