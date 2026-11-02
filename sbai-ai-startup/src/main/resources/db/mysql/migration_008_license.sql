CREATE TABLE IF NOT EXISTS t_license (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    edition VARCHAR(64) NOT NULL,
    issued_to VARCHAR(255),
    issued_at DATE,
    expiry DATE,
    active TINYINT(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT IGNORE INTO t_license (edition, issued_to, issued_at, expiry, active)
VALUES ( 'enterprise',  'Super Business Artificial Intelligence',  CURDATE(),  '2099-12-31',  1);