-- Phase 11–12: product analytics, automation templates, onboarding helpers

CREATE TABLE IF NOT EXISTS product_analytics_events (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    user_id UUID,
    event_name VARCHAR(120) NOT NULL,
    category VARCHAR(80) NOT NULL,
    properties_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_analytics_org_created
    ON product_analytics_events(organization_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_analytics_org_category
    ON product_analytics_events(organization_id, category);

CREATE TABLE IF NOT EXISTS automation_templates (
    id UUID PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    category VARCHAR(80) NOT NULL,
    trigger_type VARCHAR(80) NOT NULL,
    action_type VARCHAR(80) NOT NULL,
    trigger_condition_json TEXT,
    action_config_json TEXT,
    require_approval BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_automation_templates_active ON automation_templates(active, sort_order);
