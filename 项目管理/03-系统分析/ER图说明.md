---
编号: SBAI-ER-001
版本: V1.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# SBAI平台ER图说明

## 1. 文档概述

### 1.1 目的
定义SBAI平台80+实体及其关系，作为数据库物理设计的逻辑基础。

### 1.2 实体统计

| 领域 | 实体数量 | 核心实体 |
|------|----------|----------|
| 数据源管理 | 8 | 数据源、连接池、元数据 |
| 数据建模 | 6 | 模型、维度、度量、数据集 |
| OLAP引擎 | 4 | 查询、缓存、物化视图 |
| ETL引擎 | 5 | 任务、实例、日志、映射 |
| 可视化引擎 | 6 | 仪表板、组件、筛选器、模板 |
| 报表引擎 | 4 | 报表、模板、订阅 |
| 指标中心 | 5 | 指标、血缘、告警、历史 |
| 数据血缘 | 3 | 关系、节点、变更记录 |
| AI Agent | 8 | Agent、会话、消息、反馈、向量嵌入、SQL示例 |
| 用户权限 | 8 | 用户、角色、权限、行权限、列权限 |
| 多租户 | 4 | 租户、配额、日志 |
| 审计日志 | 3 | 操作日志、访问日志、告警日志 |
| **合计** | **64** | |

## 2. 实体关系图

### 2.1 核心实体关系

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           SBAI平台ER图核心关系                              │
│                                                                         │
│  ┌─────────┐    ┌──────────┐    ┌─────────┐                           │
│  │  租户    │1──N│   用户    │N──N│   角色   │                           │
│  │(Tenant) │    │ (User)   │    │ (Role)  │                           │
│  └────┬────┘    └────┬─────┘    └────┬────┘                           │
│       │              │               │                                 │
│       │1             │1              │N                                │
│       │              │               │                                 │
│       │N             │N              │N                                │
│  ┌────▼────┐    ┌────▼─────┐    ┌────▼─────┐                          │
│  │ 数据源   │    │ 仪表板   │    │   权限    │                          │
│  │(Dataset) │    │(Dashboard)│   │(Permission)│                         │
│  └────┬────┘    └────┬─────┘    └──────────┘                          │
│       │              │                                                  │
│       │1             │N                                                 │
│       │              │                                                  │
│       │N             │N                                                 │
│  ┌────▼────┐    ┌────▼─────┐                                           │
│  │元数据表  │    │  组件    │                                            │
│  │(Table)  │    │(Widget)  │                                           │
│  └────┬────┘    └──────────┘                                           │
│       │                                                                  │
│       │1                                                                │
│       │                                                                  │
│       │N                                                                │
│  ┌────▼────┐                                                            │
│  │元数据字段│                                                            │
│  │(Column) │                                                            │
│  └─────────┘                                                            │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.2 数据源域实体关系

```
数据源(DataSource) 1──N 连接池(ConnectionPool)
     │
     │1
     │
     │N
元数据Schema(MetadataSchema) 1──N 元数据表(MetadataTable)
                                    │
                                    │1
                                    │
                                    │N
                               元数据字段(MetadataColumn)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| DataSource | 数据源注册信息 | id, name, type, config, status |
| ConnectionPool | 连接池配置 | id, max_active, min_idle, timeout |
| MetadataSchema | 数据库Schema | id, schema_name |
| MetadataTable | 表元数据 | id, table_name, table_comment |
| MetadataColumn | 字段元数据 | id, column_name, data_type |

### 2.3 数据建模域实体关系

```
数据模型(Model) 1──N 维度(Dimension)
     │                    │
     │1                   │N
     │                    │
     │N              维度层级(DimHierarchy)
数据模型(Model) 1──N 度量(Measure)
     │
     │1
     │
     │N
数据集(Dataset)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| Model | 数据模型定义 | id, name, model_type, config |
| Dimension | 维度定义 | id, name, dim_type, hierarchy |
| Measure | 度量定义 | id, name, expression, agg_type |
| Dataset | 数据集 | id, name, sql_content, refresh_interval |

### 2.4 可视化域实体关系

```
仪表板(Dashboard) 1──N 组件(Widget)
     │                      │
     │1                     │1
     │                      │
     │N                     │N
仪表板(Dashboard) 1──N 筛选器(Filter)
     │
     │1
     │
     │N
仪表板模板(DashboardTemplate)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| Dashboard | 仪表板定义 | id, name, layout, theme, is_published |
| Widget | 图表组件 | id, widget_type, chart_type, data_config |
| Filter | 筛选器 | id, filter_type, field_name, default_value |
| DashboardTemplate | 仪表板模板 | id, name, category, config |

### 2.5 ETL域实体关系

```
ETL任务(ETLJob) 1──N ETL实例(ETLJobInstance)
                         │
                         │1
                         │
                         │N
                    ETL日志(ETLJobLog)

ETL任务(ETLJob) 1──N ETL映射(ETLMapping)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| ETLJob | ETL任务定义 | id, name, job_type, schedule_cron |
| ETLJobInstance | 任务执行实例 | id, status, start_time, end_time |
| ETLJobLog | 任务执行日志 | id, log_level, message, step_name |
| ETLMapping | 数据映射 | id, source, target, transform |

### 2.6 报表域实体关系

```
报表(Report) N──1 模板(Template)
     │
     │1
     │
     │N
报表订阅(ReportSubscription)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| Report | 报表定义 | id, name, report_type, status |
| Template | 报表模板 | id, name, category, file_path |
| ReportSubscription | 报表订阅 | id, user_id, schedule_cron, channels |

### 2.7 指标中心域实体关系

```
指标(Metric) 1──N 指标血缘(MetricLineage)
     │
     │1
     │
     │N
指标告警(MetricAlert)

指标(Metric) 1──N 指标历史(MetricHistory)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| Metric | 指标定义 | id, name, formula, metric_type |
| MetricLineage | 指标血缘 | id, source_type, target_type |
| MetricAlert | 指标告警 | id, alert_type, threshold |
| MetricHistory | 指标历史值 | id, value, date |

### 2.8 AI Agent域实体关系

```
Agent 1──N 会话(Session)
               │
               │1
               │
               │N
          消息(Message)

会话(Session) 1──N 反馈(Feedback)

租户(Tenant) 1──N 向量嵌入(AiEmbedding)

租户(Tenant) 1──N SQL示例(AiSqlExample)

向量嵌入(AiEmbedding) 用于 RagService 余弦相似度检索
SQL示例(AiSqlExample) 用于 Nl2SqlService Few-shot 上下文
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| Agent | AI Agent定义 | id, name, agent_type, llm_model |
| Session | 对话会话 | id, session_code, status |
| Message | 对话消息 | id, role, content, sql_generated |
| Feedback | 用户反馈 | id, rating, comment |
| AiEmbedding | 向量嵌入（RAG知识库） | id, tenant_id, source_type, source_id, content, embedding |
| AiSqlExample | NL2SQL Few-shot示例 | id, tenant_id, datasource_id, question, sql_content |
| RagSearchResult | RAG搜索结果（内存对象） | id, content, source, score |
| Nl2SqlResult | NL2SQL结果（内存对象） | sql, error, explanation |

### 2.9 用户权限域实体关系

```
用户(User) N──N 角色(Role) N──N 权限(Permission)
     │
     │1
     │
     │N
行权限(RowPermission)

用户(User) 1──N 列权限(ColumnMask)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| User | 用户信息 | id, username, email, phone |
| Role | 角色定义 | id, name, code, role_type |
| Permission | 权限定义 | id, name, code, perm_type |
| RowPermission | 行级权限 | id, table_name, column_name, operator |
| ColumnMask | 列级脱敏 | id, table_name, column_name, mask_type |

### 2.10 数据血缘域实体关系

```
血缘节点(Node) 1──N 血缘关系(Lineage)
     │                      │
     │1                     │1
     │                      │
     │N                     │N
血缘节点(Node) ←────── 血缘关系(Lineage)

血缘节点(Node) 1──N 血缘变更记录(LineageChange)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| Node | 血缘节点 | id, node_type, node_name |
| Lineage | 血缘关系 | id, source_type, target_type, relation_type |
| LineageChange | 血缘变更 | id, change_type, old_value, new_value |

### 2.11 多租户域实体关系

```
租户(Tenant) 1──N 配额(Quota)
     │
     │1
     │
     │N
租户日志(TenantLog)
```

**实体说明：**

| 实体 | 说明 | 主要属性 |
|------|------|----------|
| Tenant | 租户信息 | id, name, code, plan_type |
| Quota | 配额定义 | id, quota_type, quota_value, used_value |
| TenantLog | 租户操作日志 | id, action, operator, created_at |

## 3. 关系基数汇总

### 3.1 一对一关系

| 关系 | 实体A | 实体B | 说明 |
|------|-------|-------|------|
| R001 | DataSource | ConnectionPool | 一个数据源一个连接池配置 |

### 3.2 一对多关系

| 关系 | 实体A | 实体B | 基数 | 说明 |
|------|-------|-------|------|------|
| R002 | Tenant | User | 1:N | 一个租户多个用户 |
| R003 | Tenant | DataSource | 1:N | 一个租户多个数据源 |
| R004 | User | Dashboard | 1:N | 一个用户多个仪表板 |
| R005 | Dashboard | Widget | 1:N | 一个仪表板多个组件 |
| R006 | Dashboard | Filter | 1:N | 一个仪表板多个筛选器 |
| R007 | DataSource | MetadataTable | 1:N | 一个数据源多张表 |
| R008 | MetadataTable | MetadataColumn | 1:N | 一张表多个字段 |
| R009 | Model | Dimension | 1:N | 一个模型多个维度 |
| R010 | Model | Measure | 1:N | 一个模型多个度量 |
| R011 | ETLJob | ETLJobInstance | 1:N | 一个任务多个实例 |
| R012 | ETLJobInstance | ETLJobLog | 1:N | 一个实例多条日志 |
| R013 | Agent | Session | 1:N | 一个Agent多个会话 |
| R014 | Session | Message | 1:N | 一个会话多条消息 |
| R015 | Metric | MetricAlert | 1:N | 一个指标多个告警 |
| R016 | Metric | MetricHistory | 1:N | 一个指标多条历史 |

### 3.3 多对多关系

| 关系 | 实体A | 实体B | 中间表 | 说明 |
|------|-------|-------|--------|------|
| R017 | User | Role | t_sys_user_role | 用户角色关联 |
| R018 | Role | Permission | t_sys_role_permission | 角色权限关联 |

## 4. 附录

### 4.1 变更记录

| 版本 | 日期 | 变更内容 | 变更人 |
|------|------|----------|--------|
| V1.0 | 2026-07-27 | 初始版本 | SBAI项目组 |
| V1.1 | 2026-08-06 | 新增 AI 向量嵌入、SQL示例等实体关系 | SBAI项目组 |


---

## 行业对标分析（基于Top 20 BI工具）

### 系统分析对标

| 分析维度 | 行业通行做法 | SBAI设计 | 对标分析 |
|---------|------------|---------|---------|
| 数据流图 | DFD标准 | DFD标准+多租户隔离 | SBAI增加租户维度 |
| 状态图 | UML标准 | UML标准+ETL任务状态 | SBAI状态更丰富 |
| ER图 | 关系模型 | 关系模型+100+表 | SBAI表数量领先 |
| 数据字典 | 字段级定义 | 字段级+血缘+质量 | SBAI数据字典更完整 |

### SBAI系统分析差异化

| 差异化维度 | SBAI独特设计 | 行业对比 |
|-----------|------------|---------|
| 多租户数据流 | 租户级数据流隔离 | 行业数据流分析较少租户维度 |
| AI数据流 | NL2SQL/Agent数据流 | 行业AI数据流分析较少 |
| Flink ETL数据流 | 流式ETL数据流 | 行业ETL数据流分析较简单 |
| 实时数据流 | WebSocket+Kafka实时数据流 | 行业实时数据流分析较少 |
| 数据血缘 | 血缘自动发现+影响分析 | 行业血缘分析较少 |

