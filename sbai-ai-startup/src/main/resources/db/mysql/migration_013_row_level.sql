-- migration_013_row_level.sql
-- 行级安全（RLS）：对齐 Superset row_level_security_filters
CREATE TABLE IF NOT EXISTS t_row_level_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128),
    data_source_id BIGINT NOT NULL,
    table_name VARCHAR(128) NOT NULL COMMENT '必填：行级条件注入的源表',
    role_code VARCHAR(64) COMMENT '角色编码；与 user_id 同时为空表示基础过滤器（全员生效）',
    user_id BIGINT COMMENT '可选：直接按用户约束',
    filter_expression MEDIUMTEXT NOT NULL COMMENT '已通过 SqlTokens 白名单校验的 WHERE 条件，AND 连接',
    enabled TINYINT DEFAULT 1,
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_rls_ds (data_source_id),
    INDEX idx_rls_table (table_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
