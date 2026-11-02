CREATE TABLE IF NOT EXISTS t_license (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT NOT NULL DEFAULT 1,
    edition VARCHAR(64) NOT NULL,
    issued_to VARCHAR(255),
    issued_at DATE,
    expiry DATE,
    active TINYINT(1) NOT NULL DEFAULT 1,
    KEY idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO t_license (tenant_id, edition, issued_to, issued_at, expiry, active)
VALUES (1, 'enterprise', 'Super Business Artificial Intelligence', CURDATE(), '2099-12-31', 1);
