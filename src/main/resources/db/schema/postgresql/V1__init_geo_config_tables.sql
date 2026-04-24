CREATE TABLE IF NOT EXISTS cfg_platform_profile (
    id BIGSERIAL PRIMARY KEY,
    platform_code VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(128) NOT NULL,
    sample_size INTEGER NOT NULL DEFAULT 0,
    last_validated_at DATE,
    analyst VARCHAR(128),
    confidence_score NUMERIC(4, 3) NOT NULL DEFAULT 1.000,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cfg_platform_rule_item (
    id BIGSERIAL PRIMARY KEY,
    profile_id BIGINT NOT NULL REFERENCES cfg_platform_profile(id) ON DELETE CASCADE,
    rule_type VARCHAR(32) NOT NULL,
    seq_no INTEGER NOT NULL DEFAULT 1,
    rule_text TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_cfg_rule_profile_type ON cfg_platform_rule_item(profile_id, rule_type, seq_no);

CREATE TABLE IF NOT EXISTS cfg_analysis_framework_template (
    id BIGSERIAL PRIMARY KEY,
    category_code VARCHAR(128) NOT NULL,
    template_type VARCHAR(64) NOT NULL DEFAULT 'framework',
    template_name VARCHAR(128) NOT NULL,
    template_content TEXT NOT NULL,
    version_no INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_by VARCHAR(128),
    updated_by VARCHAR(128),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(category_code, template_type, version_no)
);
CREATE INDEX IF NOT EXISTS idx_cfg_framework_cat_status ON cfg_analysis_framework_template(category_code, status);

CREATE TABLE IF NOT EXISTS ops_template_revalidation_task (
    id BIGSERIAL PRIMARY KEY,
    profile_id BIGINT NOT NULL REFERENCES cfg_platform_profile(id) ON DELETE CASCADE,
    reason VARCHAR(256) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    owner VARCHAR(128),
    due_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ops_reval_status_due ON ops_template_revalidation_task(status, due_date);

CREATE TABLE IF NOT EXISTS ops_template_change_log (
    id BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(64) NOT NULL,
    entity_id BIGINT NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    changed_by VARCHAR(128),
    change_summary TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ops_change_entity ON ops_template_change_log(entity_type, entity_id, created_at);
