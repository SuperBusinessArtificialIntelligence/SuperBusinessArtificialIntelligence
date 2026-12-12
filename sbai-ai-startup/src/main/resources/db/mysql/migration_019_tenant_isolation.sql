-- migration_019_tenant_isolation.sql
-- 多租户请求级隔离：用户与核心资产（数据源/看板/图表/报表）挂载 tenant_id；
-- 存量数据归默认租户（id=1）。NULL tenant_id 视为默认租户（兼容升级）。
ALTER TABLE t_user ADD COLUMN tenant_id BIGINT NULL COMMENT '所属租户';
UPDATE t_user SET tenant_id = 1 WHERE tenant_id IS NULL;

ALTER TABLE t_connector_datasource ADD COLUMN tenant_id BIGINT NULL COMMENT '所属租户';
UPDATE t_connector_datasource SET tenant_id = 1 WHERE tenant_id IS NULL;

ALTER TABLE t_visual_dashboard ADD COLUMN tenant_id BIGINT NULL COMMENT '所属租户';
UPDATE t_visual_dashboard SET tenant_id = 1 WHERE tenant_id IS NULL;

ALTER TABLE t_visual_chart ADD COLUMN tenant_id BIGINT NULL COMMENT '所属租户';
UPDATE t_visual_chart SET tenant_id = 1 WHERE tenant_id IS NULL;

ALTER TABLE t_report_definition ADD COLUMN tenant_id BIGINT NULL COMMENT '所属租户';
UPDATE t_report_definition SET tenant_id = 1 WHERE tenant_id IS NULL;
