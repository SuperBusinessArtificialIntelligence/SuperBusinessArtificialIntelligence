CREATE TABLE IF NOT EXISTS t_excel_import_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    import_id BIGINT NOT NULL,
    row_num INT NOT NULL,
    cell_data JSON,
    created_at DATETIME DEFAULT NOW(),
    KEY idx_import (import_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
