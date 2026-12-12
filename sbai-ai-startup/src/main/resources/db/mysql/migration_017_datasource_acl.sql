-- migration_017_datasource_acl.sql
-- 数据源级访问控制（对齐 Superset database-level access）：
-- 数据源 × (role_code 或 user_id)。数据源存在规则时，仅规则命中用户/角色（及管理员、创建者）可查询；
-- 无规则的数据源默认对所有登录用户开放（配置规则即收紧）。
CREATE TABLE IF NOT EXISTS t_datasource_acl (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    datasource_id BIGINT NOT NULL,
    role_code VARCHAR(64) COMMENT '角色编码；与 user_id 至少一项',
    user_id BIGINT,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_acl_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
