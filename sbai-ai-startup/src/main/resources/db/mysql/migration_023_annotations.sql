-- migration_023_annotations.sql
-- 注释层（对齐 Superset Annotations 基础能力）：
-- 看板/图表 x 轴标注事件与区间；chart_id 为空 = 看板级注释；租户隔离（tenant_id）。
CREATE TABLE IF NOT EXISTS t_annotation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    dashboard_id BIGINT NOT NULL,
    chart_id BIGINT,
    time_value VARCHAR(128) NOT NULL COMMENT 'x 轴匹配值',
    end_value VARCHAR(128) COMMENT '区间注释右端点（可选）',
    label VARCHAR(255),
    color VARCHAR(16),
    created_by VARCHAR(64),
    tenant_id BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_annotation_dashboard (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
