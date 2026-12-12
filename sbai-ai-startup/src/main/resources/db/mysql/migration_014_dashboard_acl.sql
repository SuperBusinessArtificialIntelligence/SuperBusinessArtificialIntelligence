-- migration_014_dashboard_acl.sql
-- 看板资源级 ACL：对齐 Superset dashboard RBAC
CREATE TABLE IF NOT EXISTS t_visual_dashboard_acl (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    role_code VARCHAR(64) COMMENT '角色编码；与 user_id 至少一项',
    user_id BIGINT,
    effect VARCHAR(16) NOT NULL DEFAULT 'VIEW' COMMENT 'VIEW/EDIT',
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_acl_dashboard (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
