-- OLAP 数据集绑定数据源：使数据集体查询可路由到具体数据源执行
-- 存量库适用；新库直接由 schema.sql / full_schema.sql 创建。

ALTER TABLE t_olap_cube
    ADD COLUMN data_source_id BIGINT NULL COMMENT '绑定数据源，可空' AFTER source_table;

UPDATE t_olap_cube SET data_source_id = 1 WHERE data_source_id IS NULL AND source_table = 'sales';
