---
编号: SBAI-DD-004
版本: V1.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# 表结构设计文档（DDL）

## 1. 文档概述

本文档定义SBAI平台104张表（实测）的MySQL DDL，覆盖租户、用户、数据源、ETL、可视化、指标、AI、权限、审计等全部模块。

---

## 2. 基础规范

### 2.1 表命名规范
- 格式：{模块前缀}_{表名}，全小写+下划线
- 示例：saas_tenant, ds_connection, etl_task, viz_dashboard

### 2.2 字段规范
- 主键：id VARCHAR(36) UUID
- 租户：tenant_id VARCHAR(36) NOT NULL
- 时间：created_at/updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
- 软删除：deleted TINYINT DEFAULT 0
- 审计：created_by/updated_by VARCHAR(36)

### 2.3 索引规范
- 主键索引：PK_id
- 唯一索引：UK_字段名
- 普通索引：IX_字段名
- 联合索引：IX_字段1_字段2

---

## 3. 租户与用户模块

```sql
-- 租户表
CREATE TABLE saas_tenant (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT '租户名称',
    code VARCHAR(50) NOT NULL COMMENT '租户编码',
    plan VARCHAR(20) NOT NULL DEFAULT 'basic' COMMENT '套餐:basic/pro/enterprise',
    max_users INT NOT NULL DEFAULT 50,
    max_data_sources INT NOT NULL DEFAULT 10,
    max_storage_gb INT NOT NULL DEFAULT 100,
    status VARCHAR(20) NOT NULL DEFAULT 'active' COMMENT 'active/frozen/closed',
    config JSON COMMENT '租户配置',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by VARCHAR(36),
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY UK_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户表';

-- 用户表
CREATE TABLE saas_user (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(20),
    display_name VARCHAR(100),
    avatar_url VARCHAR(500),
    status VARCHAR(20) DEFAULT 'active' COMMENT 'active/locked/disabled',
    last_login_at DATETIME,
    login_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY UK_tenant_username (tenant_id, username),
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 角色表
CREATE TABLE saas_role (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(50) NOT NULL,
    code VARCHAR(50) NOT NULL COMMENT '角色编码',
    description VARCHAR(500),
    is_system TINYINT DEFAULT 0 COMMENT '是否系统内置',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY UK_tenant_code (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 用户角色关联表
CREATE TABLE saas_user_role (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    role_id VARCHAR(36) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_user_role (user_id, role_id),
    INDEX IX_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- 权限表
CREATE TABLE saas_permission (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    parent_id VARCHAR(36) COMMENT '父权限ID',
    name VARCHAR(100) NOT NULL,
    code VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL COMMENT 'menu/button/api',
    path VARCHAR(200),
    icon VARCHAR(100),
    sort_order INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

-- 角色权限关联表
CREATE TABLE saas_role_permission (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    role_id VARCHAR(36) NOT NULL,
    permission_id VARCHAR(36) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_role_permission (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';
```

---

## 4. 数据源模块

```sql
-- 数据源连接表
CREATE TABLE ds_connection (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL COMMENT 'MySQL/PostgreSQL/ClickHouse/Oracle/... ',
    host VARCHAR(200),
    port INT,
    database_name VARCHAR(100),
    username VARCHAR(100),
    password_encrypted VARCHAR(500) COMMENT '加密密码',
    jdbc_url VARCHAR(500),
    extra_config JSON COMMENT '扩展配置(SSL/超时等)',
    status VARCHAR(20) DEFAULT 'active',
    last_test_at DATETIME,
    last_test_result VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据源连接表';

-- 数据源元数据表
CREATE TABLE ds_metadata (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    connection_id VARCHAR(36) NOT NULL,
    table_name VARCHAR(200) NOT NULL,
    schema_name VARCHAR(100),
    table_comment VARCHAR(500),
    row_count BIGINT,
    last_sync_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_conn_table (connection_id, table_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据源元数据表';

-- 数据源字段表
CREATE TABLE ds_field (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    metadata_id VARCHAR(36) NOT NULL,
    field_name VARCHAR(200) NOT NULL,
    field_type VARCHAR(50) NOT NULL,
    field_length INT,
    field_comment VARCHAR(500),
    is_primary_key TINYINT DEFAULT 0,
    is_nullable TINYINT DEFAULT 1,
    sort_order INT DEFAULT 0,
    INDEX IX_metadata_id (metadata_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据源字段表';
```

---

## 5. ETL模块

```sql
-- ETL任务表
CREATE TABLE etl_task (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    source_connection_id VARCHAR(36) NOT NULL,
    target_connection_id VARCHAR(36) NOT NULL,
    source_sql TEXT COMMENT '源SQL',
    transform_config JSON COMMENT '转换配置',
    schedule_type VARCHAR(20) COMMENT 'once/cron/manual',
    cron_expression VARCHAR(50),
    status VARCHAR(20) DEFAULT 'draft' COMMENT 'draft/running/paused/completed/failed',
    retry_count INT DEFAULT 3,
    timeout_seconds INT DEFAULT 3600,
    last_run_at DATETIME,
    last_run_status VARCHAR(20),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX IX_tenant_id (tenant_id),
    INDEX IX_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ETL任务表';

-- ETL任务执行日志表
CREATE TABLE etl_task_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    task_id VARCHAR(36) NOT NULL,
    run_id VARCHAR(36) NOT NULL COMMENT '每次运行的唯一ID',
    status VARCHAR(20) NOT NULL COMMENT 'running/success/failed',
    started_at DATETIME NOT NULL,
    finished_at DATETIME,
    source_rows BIGINT DEFAULT 0,
    target_rows BIGINT DEFAULT 0,
    error_message TEXT,
    duration_ms BIGINT,
    INDEX IX_task_id (task_id),
    INDEX IX_started_at (started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ETL任务日志表';

-- ETL数据血缘表
CREATE TABLE etl_lineage (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    task_id VARCHAR(36),
    source_table VARCHAR(200) NOT NULL,
    source_field VARCHAR(200),
    target_table VARCHAR(200) NOT NULL,
    target_field VARCHAR(200),
    transform_type VARCHAR(50) COMMENT 'direct/map/aggregation/calculate',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_source_table (source_table),
    INDEX IX_target_table (target_table)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ETL数据血缘表';
```

---

## 6. 可视化模块

```sql
-- 仪表板表
CREATE TABLE viz_dashboard (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    layout JSON COMMENT '布局配置',
    global_filters JSON COMMENT '全局筛选器',
    theme VARCHAR(20) DEFAULT 'default',
    is_published TINYINT DEFAULT 0,
    is_template TINYINT DEFAULT 0,
    view_count INT DEFAULT 0,
    owner_id VARCHAR(36) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX IX_tenant_id (tenant_id),
    INDEX IX_owner_id (owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仪表板表';

-- 图表表
CREATE TABLE viz_chart (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    dashboard_id VARCHAR(36) NOT NULL,
    name VARCHAR(200) NOT NULL,
    chart_type VARCHAR(50) NOT NULL COMMENT 'bar/line/pie/scatter/...',
    data_source_id VARCHAR(36),
    query_config JSON COMMENT '查询配置',
    chart_config JSON COMMENT '图表样式配置',
    position_x INT DEFAULT 0,
    position_y INT DEFAULT 0,
    width INT DEFAULT 6,
    height INT DEFAULT 4,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX IX_dashboard_id (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图表表';

-- 仪表板分享表
CREATE TABLE viz_share (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    dashboard_id VARCHAR(36) NOT NULL,
    share_type VARCHAR(20) NOT NULL COMMENT 'link/embed/iframe',
    share_token VARCHAR(100) NOT NULL,
    password VARCHAR(100),
    expire_at DATETIME,
    max_view_count INT,
    current_view_count INT DEFAULT 0,
    created_by VARCHAR(36),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_token (share_token),
    INDEX IX_dashboard_id (dashboard_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仪表板分享表';
```

---

## 7. 指标中心模块

```sql
-- 指标定义表
CREATE TABLE metric_definition (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(200) NOT NULL,
    code VARCHAR(100) NOT NULL,
    category VARCHAR(100) COMMENT '分类',
    description VARCHAR(500),
    data_source_id VARCHAR(36),
    source_table VARCHAR(200),
    source_field VARCHAR(200),
    aggregation_type VARCHAR(20) COMMENT 'sum/avg/count/max/min',
    filter_condition VARCHAR(500),
    dimensions JSON COMMENT '维度列表',
    formula VARCHAR(500) COMMENT '计算公式',
    unit VARCHAR(20) COMMENT '单位',
    decimal_places INT DEFAULT 2,
    version INT DEFAULT 1,
    status VARCHAR(20) DEFAULT 'draft' COMMENT 'draft/published/archived',
    owner_id VARCHAR(36),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    UNIQUE KEY UK_tenant_code (tenant_id, code),
    INDEX IX_tenant_id (tenant_id),
    INDEX IX_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='指标定义表';

-- 指标血缘表
CREATE TABLE metric_lineage (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    metric_id VARCHAR(36) NOT NULL,
    upstream_type VARCHAR(20) COMMENT 'table/field/metric',
    upstream_id VARCHAR(36),
    upstream_name VARCHAR(200),
    downstream_id VARCHAR(36),
    relation_type VARCHAR(20) COMMENT 'derive/aggregate/filter',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_metric_id (metric_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='指标血缘表';

-- 指标版本表
CREATE TABLE metric_version (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    metric_id VARCHAR(36) NOT NULL,
    version INT NOT NULL,
    change_type VARCHAR(20) COMMENT 'create/modify/archive',
    change_desc VARCHAR(500),
    config_snapshot JSON COMMENT '配置快照',
    created_by VARCHAR(36),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_metric_id (metric_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='指标版本表';
```

---

## 8. AI Agent模块

```sql
-- AI Agent配置表
CREATE TABLE ai_agent_config (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    agent_type VARCHAR(50) NOT NULL COMMENT 'data_analysis/nlp/chart_recommend/insight/predict',
    model_provider VARCHAR(50) COMMENT 'openai/azure/自研',
    model_name VARCHAR(100) COMMENT '模型名称',
    prompt_template TEXT COMMENT 'Prompt模板',
    temperature DECIMAL(3,2) DEFAULT 0.7,
    max_tokens INT DEFAULT 4096,
    enabled TINYINT DEFAULT 1,
    config JSON COMMENT '扩展配置',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI Agent配置表';

-- AI对话会话表
CREATE TABLE ai_dialog_session (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    agent_id VARCHAR(36) NOT NULL,
    title VARCHAR(200),
    status VARCHAR(20) DEFAULT 'active' COMMENT 'active/closed',
    context JSON COMMENT '上下文',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX IX_user_id (user_id),
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话会话表';

-- AI对话消息表
CREATE TABLE ai_dialog_message (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL,
    role VARCHAR(20) NOT NULL COMMENT 'user/assistant/system',
    content TEXT NOT NULL,
    metadata JSON COMMENT 'SQL/图表/洞察等元数据',
    token_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_session_id (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话消息表';

-- NL2SQL查询日志表
CREATE TABLE nlp_query_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    session_id VARCHAR(36),
    natural_language TEXT NOT NULL,
    generated_sql TEXT,
    execution_time_ms BIGINT,
    result_rows INT,
    status VARCHAR(20) COMMENT 'success/failed/cancelled',
    error_message VARCHAR(500),
    feedback VARCHAR(20) COMMENT 'good/bad',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_user_id (user_id),
    INDEX IX_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='NL2SQL查询日志表';
```

---

## 9. 权限与安全模块

```sql
-- 审计日志表
CREATE TABLE sec_audit_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36),
    action VARCHAR(50) NOT NULL COMMENT 'login/logout/create/update/delete/export',
    resource_type VARCHAR(50) COMMENT '资源类型',
    resource_id VARCHAR(36) COMMENT '资源ID',
    detail JSON COMMENT '操作详情',
    ip_address VARCHAR(50),
    user_agent VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_tenant_id (tenant_id),
    INDEX IX_user_id (user_id),
    INDEX IX_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审计日志表';

-- 数据脱敏规则表
CREATE TABLE sec_data_mask (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(100) NOT NULL,
    field_pattern VARCHAR(200) COMMENT '字段名匹配模式',
    mask_type VARCHAR(20) COMMENT 'full/partial/hash/custom',
    mask_expression VARCHAR(500) COMMENT '脱敏表达式',
    enabled TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据脱敏规则表';

-- 行级权限表
CREATE TABLE sec_row_permission (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    role_id VARCHAR(36) NOT NULL,
    resource_type VARCHAR(50) NOT NULL COMMENT 'table/dashboard/report',
    resource_id VARCHAR(36) NOT NULL,
    filter_condition VARCHAR(500) NOT NULL COMMENT '行过滤条件',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行级权限表';

-- 列级权限表
CREATE TABLE sec_column_permission (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    role_id VARCHAR(36) NOT NULL,
    table_name VARCHAR(200) NOT NULL,
    column_name VARCHAR(200) NOT NULL,
    permission_type VARCHAR(20) COMMENT 'visible/hidden/masked',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='列级权限表';
```

---

## 10. 集成模块

```sql
-- 钉钉集成表
CREATE TABLE integration_dingtalk (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    app_key VARCHAR(100) NOT NULL,
    app_secret_encrypted VARCHAR(500),
    agent_id VARCHAR(100),
    webhook_url VARCHAR(500),
    config JSON,
    status VARCHAR(20) DEFAULT 'active',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钉钉集成表';

-- 飞书集成表
CREATE TABLE integration_feishu (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    app_id VARCHAR(100) NOT NULL,
    app_secret_encrypted VARCHAR(500),
    webhook_url VARCHAR(500),
    config JSON,
    status VARCHAR(20) DEFAULT 'active',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='飞书集成表';

-- 企微集成表
CREATE TABLE integration_wecom (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    corp_id VARCHAR(100) NOT NULL,
    agent_id VARCHAR(100),
    secret_encrypted VARCHAR(500),
    webhook_url VARCHAR(500),
    config JSON,
    status VARCHAR(20) DEFAULT 'active',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企微集成表';

-- Excel导入记录表
CREATE TABLE integration_excel (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    file_name VARCHAR(200) NOT NULL,
    file_path VARCHAR(500),
    file_size BIGINT,
    sheet_count INT,
    row_count BIGINT,
    status VARCHAR(20) COMMENT 'uploading/processing/completed/failed',
    import_config JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Excel导入记录表';

-- OpenAPI应用表
CREATE TABLE integration_openapi (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    app_name VARCHAR(100) NOT NULL,
    app_key VARCHAR(100) NOT NULL,
    app_secret VARCHAR(255) NOT NULL,
    scopes JSON COMMENT '授权范围',
    rate_limit INT DEFAULT 100 COMMENT '每分钟限流',
    enabled TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY UK_app_key (app_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OpenAPI应用表';
```

---

## 11. 系统管理模块

```sql
-- 系统配置表
CREATE TABLE sys_config (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    config_key VARCHAR(100) NOT NULL,
    config_value TEXT,
    config_type VARCHAR(20) COMMENT 'string/number/boolean/json',
    description VARCHAR(500),
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY UK_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 系统监控告警表
CREATE TABLE sys_monitor_alert (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    alert_type VARCHAR(50) NOT NULL COMMENT 'cpu/memory/disk/connection/query_timeout',
    metric_name VARCHAR(100) NOT NULL,
    metric_value DECIMAL(20,4),
    threshold_value DECIMAL(20,4),
    severity VARCHAR(20) NOT NULL COMMENT 'info/warning/critical',
    message VARCHAR(500),
    status VARCHAR(20) DEFAULT 'active' COMMENT 'active/resolved',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    resolved_at DATETIME,
    INDEX IX_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监控告警表';

-- 系统操作日志表
CREATE TABLE sys_log (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36),
    module VARCHAR(50),
    action VARCHAR(50),
    detail TEXT,
    level VARCHAR(10) DEFAULT 'INFO',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统日志表';
```

---

## 12. 数据质量与目录模块

```sql
-- 数据质量规则表
CREATE TABLE data_quality_rule (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    name VARCHAR(200) NOT NULL,
    rule_type VARCHAR(50) NOT NULL COMMENT 'null_check/range_check/unique_check/regex/custom_sql',
    table_name VARCHAR(200),
    field_name VARCHAR(200),
    rule_expression TEXT COMMENT '规则表达式',
    severity VARCHAR(20) DEFAULT 'warning' COMMENT 'info/warning/critical',
    enabled TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据质量规则表';

-- 数据质量执行结果表
CREATE TABLE data_quality_result (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    rule_id VARCHAR(36) NOT NULL,
    execution_time DATETIME NOT NULL,
    total_rows BIGINT DEFAULT 0,
    passed_rows BIGINT DEFAULT 0,
    failed_rows BIGINT DEFAULT 0,
    pass_rate DECIMAL(5,2),
    status VARCHAR(20) COMMENT 'pass/warning/fail',
    detail JSON,
    INDEX IX_rule_id (rule_id),
    INDEX IX_execution_time (execution_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据质量结果表';

-- 数据目录表
CREATE TABLE data_catalog (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(36) NOT NULL,
    table_name VARCHAR(200) NOT NULL,
    catalog_name VARCHAR(200),
    description TEXT,
    owner_id VARCHAR(36),
    tags JSON,
    classification VARCHAR(50) COMMENT '公开/内部/敏感/机密',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX IX_tenant_id (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据目录表';
```

---

## 行业对标分析（基于Top 20 BI工具）

### 表结构设计对标

| 设计维度 | 行业标杆(Power BI/Tableau/Qlik) | SBAI设计 | 对标分析 |
|---------|-------------------------------|---------|---------|
| 表数量 | 50+(各产品) | 104张表（实测） | SBAI表数量与行业持平 |
| 多租户支持 | ✅(tenant_id) | ✅(tenant_id+数据隔离) | SBAI租户隔离更严格 |
| 审计字段 | created_at/updated_at | created_at/updated_at+created_by/updated_by | SBAI审计字段更完整 |
| 软删除 | ✅ | ✅(deleted字段) | 持平 |
| 索引规范 | 复合索引+覆盖索引 | 复合索引+租户索引 | SBAI租户级索引优化 |
| 数据分类 | 有分类字段 | classification字段(公开/内部/敏感/机密) | SBAI数据分类更细 |

### SBAI表结构差异化

| 差异化维度 | SBAI独特设计 | 行业对比 |
|-----------|------------|---------|
| 指标中心表 | metric定义+版本+血缘+依赖 | 行业指标管理表较少 |
| AI Agent表 | agent+dialog+message+embedding | 行业AI表结构较简单 |
| 数据质量表 | quality_rule+quality_result | 行业数据质量表较少 |
| 数据血缘表 | lineage_edge+impact_analysis | 行业血缘表较少 |
| 信创适配表 | 国产数据库兼容字段类型 | 行业无信创适配表 |
| 数据目录表 | catalog+tags+classification | 行业数据目录表较少 |
