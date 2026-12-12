-- migration_021_sql_lab.sql
-- SQL Lab 服务端化（对齐 Superset SQL Lab）：查询历史（服务端、可检索/共享）与保存查询
CREATE TABLE IF NOT EXISTS t_sql_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    username VARCHAR(64),
    datasource_id BIGINT,
    sql_text TEXT NOT NULL,
    status VARCHAR(16) COMMENT 'SUCCESS/ERROR',
    duration_ms INT DEFAULT 0,
    row_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_sql_history_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_saved_query (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    datasource_id BIGINT,
    sql_text TEXT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_saved_query (user_id, name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
