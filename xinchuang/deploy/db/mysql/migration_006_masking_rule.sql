CREATE TABLE IF NOT EXISTS t_masking_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    name VARCHAR(128) NOT NULL,
    data_type VARCHAR(64) NOT NULL DEFAULT 'custom',
    replacement VARCHAR(255),
    target_fields VARCHAR(512),
    enabled TINYINT NOT NULL DEFAULT 1,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT NOW(),
    updated_at DATETIME DEFAULT NOW(),
    KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO t_masking_rule (id, tenant_id, name, data_type, replacement, target_fields, enabled) VALUES (1, 1, '手机号', 'phone', '138****1234', 'phone, mobile', 1);
