# 演示数据（Demo Data）灌入 — 设计

## Overview
为 SBAI 全模块数据表注入演示数据（业务表约 100 笔、关联表按比例、参考/配置表少量），使开箱启动即有可演示的业务数据。交付形式：幂等 SQL 文件 + 配置开关控制启动灌入。

## 背景与现状
- 后端 Spring Boot 3 + Java 21 + MySQL（`sbai_master`），SchemaInitializer 启动时执行 schema.sql + migration_*.sql
- **t_user 无任何初始账号**，应用开箱无法登录（注册接口存在但未预置演示账号）——本次演示用户同时补上该缺口
- 既有约束：SchemaInitializer 的 `splitStatements` 按 `;` 切分 SQL，**JSON 字段内容不得含 `;`**（会切碎语句）
- 部分表已有 schema 种子数据：`sales`(16)、`marketing`(8)、`t_connector_datasource`(1)、`t_olap_cube`(2)、`t_tenant`(1)、角色/权限/配置类表固定

## 决策记录（已与用户逐项确认）
1. **范围**：所有可灌数据的表（含配置/参考表以去重方式少量补充；字典/固定表如 t_connector_type/t_permission/t_role/t_system_config 不动）
2. **交付形式**：配置开关 + 启动 seed（`sbai.demo-data.enabled`，默认 false）
3. **数据来源**：静态 SQL 文件（`demo_data.sql`），非 Java 动态生成
4. **幂等策略**：表空才灌（`EMPTY` 档 `COUNT(*)==0` 才插；`TOP_UP` 档对已预种表 `COUNT(*)>=100` 才跳过）
5. **演示账号**：创建可登录账号（demo/admin/analyst），统一密码 `demo123456`（BCrypt）
6. **笔数档位**：业务表每表约 100；关联/明细表按比例（约 200-500）；参考/配置表保持+少量
7. **方案选定**：方案 A——SQL 文件 + Java 开关启动器（复用 splitStatements/executeScript 模式）

## 架构

### 1. 新增文件
| 文件 | 说明 |
|---|---|
| `sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql` | 全部演示数据，`INSERT IGNORE` + 固定 ID，按模块分段注释，幂等 |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/config/DemoDataSeeder.java` | 演示数据启动器（开关 + 判空 + 拓扑顺序执行） |
| `sbai-ai-startup/src/main/java/ai/businessintelligence/common/SqlScriptUtils.java` | 从 SchemaInitializer 抽出 `splitStatements` 为共享静态工具（SchemaInitializer 改为复用） |
| `sbai-ai-startup/src/main/resources/application.yml` | 新增 `sbai.demo-data.enabled: false` |

### 2. 配置开关
```yaml
sbai:
  demo-data:
    enabled: false   # 默认关闭；true 时启动灌入
```

### 3. DemoDataSeeder 行为
- `@Component` + `@EventListener(ApplicationReadyEvent)`（保证 SchemaInitializer 建表之后执行）；`sbai.demo-data.enabled != true` 时直接 return
- 通过 `DataSourceContextHolder.setDataSource(DruidConfig.MASTER)` 在主库执行（与 SchemaInitializer 一致）
- 读取 `db/mysql/demo_data.sql` → `SqlScriptUtils.splitStatements` 切分
- 每条语句解析目标表（`INSERT IGNORE INTO (\w+)`），分组按表执行：
  - `EMPTY` 档：`SELECT COUNT(*) FROM t_x == 0` 才执行，否则整表跳过
  - `TOP_UP` 档（sales/marketing/t_connector_datasource/t_olap_cube）：`COUNT(*) >= 100` 才跳过
- 每表打印 `seeded: <表> N 行` / `skipped: <表> (已有数据)`；单条失败记 WARN 不中断；结束时汇总失败数

### 4. 数据依赖拓扑（执行顺序）
tenant → user → user_role → connector_datasource → olap_cube → sales → marketing → etl_pipeline → etl_node → etl_edge → etl_task_run → visual_dashboard → visual_chart → visual_dashboard_chart → report_definition → metric_definition → metric_value → ai_agent_session → ai_agent_message → knowledge_document → knowledge_chunk → governance_metadata_table → governance_metadata_column → governance_lineage → governance_quality_rule → governance_quality_result → notification_template → notification_record → monitor_audit_log → system_backup → data_entry_form → data_entry_record → im_config

### 5. 笔数档位明细
**业务/运行表（每表约 100）**：t_user、t_connector_datasource、t_olap_cube、sales、marketing、t_etl_pipeline、t_visual_dashboard、t_visual_chart、t_report_definition、t_metric_definition、t_ai_agent_session、t_knowledge_document、t_governance_metadata_table、t_governance_quality_rule、t_notification_record、t_monitor_audit_log、t_data_entry_form

**关联/明细表（按比例 200-500）**：t_user_role、t_etl_task_run、t_etl_node、t_etl_edge、t_visual_dashboard_chart、t_metric_value、t_ai_agent_message、t_knowledge_chunk、t_governance_metadata_column、t_governance_lineage、t_governance_quality_result、t_data_entry_record

**参考/配置表（保持+少量）**：t_tenant（≈10 演示租户）、t_im_config（4 平台）、t_system_backup（≈20）、t_notification_template（加 3-5 条）

**不动的表**：t_connector_type（44 固定）、t_permission（15）、t_role（3）、t_system_config、t_knowledge_setting（单行）、t_report_template（14 系统模板）

### 6. 演示账号
- 创建 `demo`（ROLE_USER）、`analyst`（ROLE_ANALYST）、`admin`（ROLE_ADMIN）三个可登录账号 + 约 97 个普通演示用户，统一密码 `demo123456`
- 密码以 BCrypt 哈希写死（生成一次，所有演示用户共用同一哈希）；user_role 关联到既有 3 个角色

### 7. 数据内容规则
- 时间字段覆盖近 24 个月真实区间（2024-01-01 ~ 2026-01-01），支撑时间序列演示
- JSON 字段（dimensions/measures/layout/dag/conn_config/chart_config/template_config 等）全部合法 JSON，**不含 `;`**
- 中英混用贴合现有风格；外键全部可解析（如 t_visual_chart.data_source_id 指向已灌 t_connector_datasource.id）
- **ID 避开 schema 既有种子**：TOP_UP 表的演示 ID 从 schema 既有最大 ID 之后开始——sales 用 17-116、marketing 用 9-108、t_connector_datasource 用 2-101、t_olap_cube 用 3-102、t_tenant 用 2-11；t_user 无既有种子，用 1-100

## 数据流
启动 → (开关开) DemoDataSeeder → 读 SQL → 切分 → 按拓扑分组判空 → 逐表执行 INSERT IGNORE → 日志汇总

## 错误处理
- 单条 INSERT 失败 → WARN 继续；结束汇总失败数
- 判空失败（表不存在）→ WARN 跳过该表
- 不中断应用启动

## 测试与验证
- `mvn -q compile` exit 0
- 开启开关 + 空库启动 → 逐表 `SELECT COUNT(*)` 符合目标档位
- 二次重启 → 行数不变（幂等验证）
- `demo/demo123456` 登录 → JWT 正常签发
- `npx vite build`（前端零改动，仅回归确认）
