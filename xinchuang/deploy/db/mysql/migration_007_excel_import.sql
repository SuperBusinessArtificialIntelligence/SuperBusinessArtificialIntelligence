CREATE TABLE IF NOT EXISTS t_excel_import (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    file_name VARCHAR(255) NOT NULL,
    original_file_name VARCHAR(255),
    row_count INT DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'success',
    error_message VARCHAR(1024),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT NOW(),
    KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
