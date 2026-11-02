-- 补齐质量模块表结构：QualityDao/QualityScoreService 依赖的字段与评分表
-- 存量库适用；新库直接由 schema.sql / full_schema.sql 创建。

ALTER TABLE t_governance_quality_rule
    ADD COLUMN target_table VARCHAR(256) NULL AFTER target_column,
    ADD COLUMN min_value VARCHAR(256) NULL AFTER target_table,
    ADD COLUMN max_value VARCHAR(256) NULL AFTER min_value,
    ADD COLUMN custom_sql TEXT NULL AFTER max_value;


ALTER TABLE t_governance_quality_result
    ADD COLUMN pass_rate DOUBLE DEFAULT 0 AFTER total_count;


CREATE TABLE IF NOT EXISTS t_governance_quality_score (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_type VARCHAR(32) COMMENT 'table/column/datasource',
    source_id BIGINT NOT NULL DEFAULT 0,
    score DOUBLE DEFAULT 0,
    rule_count INT DEFAULT 0,
    pass_count INT DEFAULT 0,
    checked_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_source (source_type, source_id),
    INDEX idx_checked_at (checked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;