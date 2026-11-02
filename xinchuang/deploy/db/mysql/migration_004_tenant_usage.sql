CREATE TABLE IF NOT EXISTS t_tenant_usage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    resource_type VARCHAR(64) NOT NULL COMMENT 'charts/dashboards/reports/ai_queries',
    used BIGINT NOT NULL DEFAULT 0,
    updated_at DATETIME,
    UNIQUE KEY uk_tenant_resource (tenant_id, resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
