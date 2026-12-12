-- migration_020_virtual_dataset.sql
-- 虚拟数据集（对齐 Superset Virtual Dataset）：SQL 作为数据集来源，图表可基于子查询建图；
-- columns_json 支持 {"columns":[{"name","type"}], "computed":[{"name","expression"}]}
CREATE TABLE IF NOT EXISTS t_visual_dataset (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    datasource_id BIGINT NOT NULL,
    sql_text TEXT NOT NULL,
    columns_json JSON,
    created_by VARCHAR(64),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    tenant_id BIGINT COMMENT '所属租户（NULL 视为默认租户 1）',
    INDEX idx_dataset_datasource (datasource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
