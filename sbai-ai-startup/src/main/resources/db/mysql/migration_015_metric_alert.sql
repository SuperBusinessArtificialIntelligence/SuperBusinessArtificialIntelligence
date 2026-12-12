-- migration_015_metric_alert.sql
-- 指标阈值告警：对齐 Superset metric alerts
CREATE TABLE IF NOT EXISTS t_metric_alert_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    data_source_id BIGINT NOT NULL,
    metric_sql MEDIUMTEXT NOT NULL COMMENT '只读指标 SQL，返回单行单列数值',
    operator VARCHAR(8) NOT NULL DEFAULT '>' COMMENT '比较运算符 = != > < >= <=',
    threshold DOUBLE COMMENT '阈值',
    schedule_cron VARCHAR(64),
    enabled TINYINT DEFAULT 1,
    quiet_minutes INT DEFAULT 60 COMMENT '触发后的静默分钟数',
    recipients VARCHAR(256) COMMENT '订阅人：逗号分隔用户 ID',
    channel VARCHAR(16) DEFAULT 'IN_APP' COMMENT 'IN_APP/EMAIL/IM',
    last_run_at DATETIME,
    last_triggered_at DATETIME,
    last_value DOUBLE,
    last_status VARCHAR(16) COMMENT 'OK/ALERT/ERROR',
    description VARCHAR(256),
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_alert_ds (data_source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS 
    metric_value DOUBLE,
    threshold DOUBLE,
    operator VARCHAR(8),
    status VARCHAR(16) COMMENT 'ALERT/ERROR',
    message VARCHAR(1024),
    notified INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_alert_log_rule (rule_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
