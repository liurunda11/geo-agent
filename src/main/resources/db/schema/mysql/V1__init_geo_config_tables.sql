CREATE TABLE IF NOT EXISTS cfg_platform_profile (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    platform_code VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(128) NOT NULL,
    sample_size INT NOT NULL DEFAULT 0,
    last_validated_at DATE NULL,
    analyst VARCHAR(128) NULL,
    confidence_score DECIMAL(4, 3) NOT NULL DEFAULT 1.000,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS cfg_platform_rule_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    profile_id BIGINT NOT NULL,
    rule_type VARCHAR(32) NOT NULL,
    seq_no INT NOT NULL DEFAULT 1,
    rule_text TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_cfg_rule_profile FOREIGN KEY (profile_id) REFERENCES cfg_platform_profile(id) ON DELETE CASCADE,
    INDEX idx_cfg_rule_profile_type (profile_id, rule_type, seq_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS cfg_analysis_framework_template (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    category_code VARCHAR(128) NOT NULL,
    template_type VARCHAR(64) NOT NULL DEFAULT 'framework',
    template_name VARCHAR(128) NOT NULL,
    template_content TEXT NOT NULL,
    version_no INT NOT NULL DEFAULT 1,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_by VARCHAR(128) NULL,
    updated_by VARCHAR(128) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_cfg_framework_version (category_code, template_type, version_no),
    INDEX idx_cfg_framework_cat_status (category_code, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ops_template_revalidation_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    profile_id BIGINT NOT NULL,
    reason VARCHAR(256) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    owner VARCHAR(128) NULL,
    due_date DATE NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMP NULL,
    CONSTRAINT fk_ops_reval_profile FOREIGN KEY (profile_id) REFERENCES cfg_platform_profile(id) ON DELETE CASCADE,
    INDEX idx_ops_reval_status_due (status, due_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ops_template_change_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    entity_type VARCHAR(64) NOT NULL,
    entity_id BIGINT NOT NULL,
    action_type VARCHAR(32) NOT NULL,
    changed_by VARCHAR(128) NULL,
    change_summary TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ops_change_entity (entity_type, entity_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
