# SBAI vs Superset：P0–P3 实施总览（收口版）

- 日期：2026-12-11
- 依据：`docs/SBAI_vs_Superset_功能与细节差距_实测版.md`（第 18–25 节分轮实施记录）
- 状态：全部改动**未提交**（86 个文件变更，其中新文件 41 个）
- 验证基线：后端 `mvn -Djava.version=17 test` → **Tests run: 261, Failures: 0, Errors: 0（BUILD SUCCESS）**；前端 `npm.cmd run test` → **10 files / 72 tests passed**；`npm.cmd run build` 成功

---

## 1. 五轮实施总表

| 轮次 | 批次 | 落地能力 | 状态 |
|------|------|----------|------|
| P0 | 查询内核与渲染正确性 | 维度/指标分离+聚合白名单；自动 GROUP BY；HAVING；ORDER BY/TopN；时间列+时间粒度（H2/PG、MySQL、Oracle/DM、SQL Server、ClickHouse、BigQuery 方言）；多指标多系列按列位置对齐；真实空态/错误态（移除假数据）；编辑回填与聚合 UI | ✅ |
| P1 | 仪表盘原生筛选器 + 自动刷新 + 非图表组件 | 筛选器控件持久化进 layoutJson（类型/字段/默认值/作用域）；运行时按默认值生效、作用域隔离、URL 同步兼容；候选值接口 `POST /charts/filter-values`；`autoRefreshSeconds` 编辑+定时刷新+卸载清理；Markdown/Text/Title/Image/Divider 真实渲染（零依赖转义渲染器） | ✅ |
| P2 | 对齐收尾 | LIMIT 方言（Oracle/DM `FETCH FIRST`、SQL Server `TOP`、其余 `LIMIT`，统一 `ChartSqlBuilder.applyLimit`）；图表类型映射收敛（后端 25 = 前端 25，`typeNameMap` 全量）；Explore UI 暴露 HAVING（指标过滤） | ✅ |
| P3-A | 安全合规 | 审计埋点（拦截器+写入器，登录/SSO/查询/看板访问/导出全覆盖）；行级安全 RLS（白名单表达式，图表与 Cube 双链路注入，admin 豁免，fail-closed）；嵌入令牌 HMAC 签名（防伪造/过期/看板绑定，应用密钥落库）；看板资源级 ACL（VIEW/EDIT × 角色/用户，403 统一处理） | ✅ |
| P3-B | 可信报表/告警 | 报表数据源泛化（SQL/表两模式，SqlGuard+白名单双校验，xlsx 导出）；指标阈值告警（只读指标 SQL+运算符白名单+静默窗口+渠道通知+评估历史，调度器自动评估+手动触发） | ✅ |
| P3-C | 性能缓存 | Redis 查询结果缓存（**按用户身份+角色分键**，列级权限后写入，`cacheable=false` 强制回源，异常降级，默认关闭）；看板图表缓存预热（每日 cron，未开启自动跳过）；`/monitor/cache/status`+`flush`（仅管理员） | ✅ |
| P3-D | 对齐项（可落地部分） | SQL 模板（零依赖 Jinja 子集：变量白名单+引号转义，报表/告警生效）；异步查询（jobId 提交轮询，任务按用户隔离）；看板导入导出包（图表重建+布局 chartId 重映射） | ✅ |

## 2. 测试基线演进

| 轮次 | 后端（mvn test 相关范围） | 前端（vitest） |
|------|---------------------------|----------------|
| P0 | 30 → 回归 58 | 53 |
| P1 | 目标域 40 | 71（10 files） |
| P2 | 目标域 43 | 72 |
| P3-A | 相关域 83（+18 用例） | 72 |
| P3-B | 全量 234（+11 用例） | 72 |
| P3-C | 全量 247（+13 用例） | 72 |
| **P3-D（最终）** | **全量 261（+14 用例）** | **72（10 files）** |

新增测试文件（后端 12 + 前端 4）：`ChartSqlBuilderTest`（扩展）、`RowLevelSecurityServiceTest`、`EmbedTokenServiceTest`、`DashboardAccessServiceTest`、`AuditInterceptorTest`、`MetricAlertServiceTest`、`ReportSourceSqlTest`、`QueryResultCacheTest`、`DataSourceCacheTest`、`ChartCacheWarmServiceTest`、`SqlTemplateTest`、`AsyncQueryServiceTest`、`DashboardBundleTest`；前端 `dashboardFilters.spec`、`markdown.spec`、`chartOptions.spec`、`DashboardRuntime.spec`。

## 3. 关键安全设计决策（信创口径）

| 决策 | 理由 |
|------|------|
| 查询缓存键含 userId+角色，且在列级权限**应用之后**写入 | 杜绝 A 用户命中 B 用户的权限后数据；比 Superset 匿名键更严格 |
| RLS 表达式保存时过 `SqlTokens.filter` 白名单，评估失败 **fail-closed 拒绝查询** | 杜绝注入；权限失效宁可拒绝不可放行 |
| 嵌入令牌 HMAC-SHA256 + 过期 + dashboardId 绑定，密钥按应用落库 | 修复原"可伪造令牌"漏洞；应用密钥隔离 |
| SQL 模板仅支持 `{{ 变量 }}` 白名单、值一律字面量转义、禁 `{% %}` | 无依赖可执行逻辑 = 无注入面；如需控制块再评审 Pebble/Jinjava 并过 SCA |
| 异步查询任务按提交者隔离（本人或 admin 可见） | 防横向越权读数据 |
| 看板 ACL：公开链接（share_status=1）仅授 VIEW；编辑链路（更新/删除/发布/克隆/挂接）全走 EDIT 校验 | 对齐 Superset dashboard RBAC 语义 |
| 审计写入任何异常只记 warn 不影响业务 | 审计是旁路，不能成为可用性风险 |

## 4. 新增文件清单（41 个）

**后端主代码（22）**
- `governance/`：`entity/RowLevelRule`、`dao/RowLevelRuleDao`、`service/RowLevelSecurityService`、`controller/RowLevelRuleController`
- `metric/`：`entity/MetricAlertRule`、`entity/MetricAlertLog`、`dao/MetricAlertRuleDao`、`dao/MetricAlertLogDao`、`service/MetricAlertService`、`controller/MetricAlertController`
- `monitor/support/`：`AuditRecorder`、`AuditInterceptor`、`AuditWebConfig`
- `visual/`：`dto/FilterValuesRequest`、`entity/DashboardAcl`、`dao/DashboardAclDao`、`service/DashboardAccessService`、`service/ChartCacheWarmService`
- `datasource/`：`cache/QueryResultCache`、`service/AsyncQueryService`
- `common/sql/SqlTemplate`

**后端测试（12）**：上节清单中后端部分
**前端（6）**：`utils/dashboardFilters.js`、`utils/markdown.js` 及对应 spec、`chartOptions.spec.js`、`DashboardRuntime.spec.js`
**文档（2）**：`SBAI_vs_Superset_功能与细节差距_实测版.md`、本总览

**数据库脚本（3 个 migration + 2 个 schema 更新）**：`migration_013_row_level.sql`（RLS）、`migration_014_dashboard_acl.sql`（看板 ACL）、`migration_015_metric_alert.sql`（指标告警）；h2/mysql `full_schema`/`schema.sql` 同步 `t_row_level_rule`、`t_visual_dashboard_acl`、`t_metric_alert_rule`、`t_metric_alert_log`、`t_embed_app`（原有表继续使用）

## 5. 主要修改文件（按域）

- **visual 后端**：`ChartSqlBuilder`（语义/legacy 编译、HAVING、方言 LIMIT、RLS 接入）、`ChartService`（filterValues、类型表 25、RLS 接入）、`DashboardService`（bundle 导出/导入）、`DashboardDao/ChartController`、`DashboardController`（ACL 接线）
- **visual 前端**：`Editor.vue`（筛选器/布局控件/自动刷新/保存链路）、`DashboardRuntime.vue`（原生筛选器/预热无关渲染/URL 同步）、`DashboardChart.vue`（operator 过滤/refreshToken）、`Explore.vue`（聚合/时间粒度/HAVING）、`chartOptions.js`（typeNameMap 25 条）、`reports/List.vue`（数据源配置+xlsx）、`metrics/Index.vue`（告警面板）、`governance/Security.vue`（RLS 面板）、5 个 locale 文件
- **datasource**：`DataSourceService`（缓存接线）、`SqlExecuteRequest`（cacheable）、`DataSourceController`（异步端点）、`ReportController`（xlsx）、`ReportService`（数据源泛化+模板）、`EmbedTokenService`（JWT 化）、`EmbedAppDao`（KeyHolder）
- **调度**：`SchedulerTick`（tickAlerts + tickCacheWarm）
- **公共**：`GlobalExceptionHandler`（SecurityException→403）、`RedisService`（keys）

## 6. 全量遗留清单（合并各轮）

**需外部基建（P3-D 未落地部分）**
| 项 | 依赖 | 建议路径 |
|----|------|----------|
| 缩略图自动生成 / 仪表盘导出 PDF·PNG | headless browser（Playwright/Chromium） | 部署 sidecar 后接 Alerts&Reports 截图链路 |
| 数据库 impersonation / SSH 隧道 | DBA 配置 proxy user 与 SSH 基建 | 按 Superset 模型补 `JdbcUrlBuilder` |
| 报表截图附件邮件 | 同上 | 先做 xlsx 数据附件随通知发送 |

**功能完善类**
1. 嵌入链路与看板 ACL 联动（token claims 作为临时身份访问 recordView）
2. 看板 ACL 管理 UI（后端 API 已就绪）；看板导出/导入前端按钮（API 已就绪）
3. 审计业务码级失败区分；敏感端点扩面（数据源增删、用户管理）
4. 缓存按数据集粒度主动失效；前端"强制刷新"消费 `cacheable=false`
5. 告警静默窗口细化到"条件+维度"去重；IM 群机器人渠道
6. 前后端图表类型进一步对齐后的 UI 名称管理页（当前 25=25 映射已通）
7. `SchedulerTick` 多节点分布式锁（代码注释自述的已知限制）

**有意不做**
- SQL 模板 `{% %}` 控制块（可执行逻辑=注入面）
- `RowLevelRule` 管理页外的行级权限 UI 复用（治理-安全页已覆盖）

## 7. 未提交改动与建议 commit 拆分

当前 86 文件（41 新增 + 45 修改 + 2 文档）。建议按轮次拆 8 个 commit，便于评审回溯：

```text
1. feat(visual): P0 图表查询内核（语义模型/GROUP BY/HAVING/方言时间粒度/多指标）+ 测试
2. feat(visual): P1 仪表盘原生筛选器 + 自动刷新 + 非图表组件（含 filter-values 接口）
3. feat(visual): P2 LIMIT 方言适配 + 图表类型映射收敛 + HAVING UI
4. feat(security): P3-A 审计埋点 + 行级 RLS + 嵌入令牌 JWT 化 + 看板 ACL（含 migration_013/014）
5. feat(report,metric): P3-B 报表数据源泛化 + 指标阈值告警（含 migration_015）
6. feat(datasource,visual): P3-C Redis 查询结果缓存 + 看板预热
7. feat(common,datasource,visual): P3-D SQL 模板 + 异步查询 + 看板导入导出包
8. docs: SBAI vs Superset 实测差距报告与 P0-P3 实施总览
```

> 提交前注意：团队规范要求资源/代码改动走 MR 评审；涉及密钥一律 `{env:VAR}`（本次新增配置均已使用 env 占位，`embed.secret`/`query.cache.*`/`QUERY_CACHE_*` 无硬编码）。

## 8. 验证命令备忘

```bash
# 后端全量（本机仅 JDK 17，需覆盖版本）
cd sbai-ai-startup && mvn -B "-Djava.version=17" test

# 定向域
mvn -B "-Djava.version=17" "-Dtest=ChartServiceTest,ChartSqlBuilderTest,DashboardServiceTest" test

# 前端
cd sbai-vue-startup && npm.cmd run test && npm.cmd run build
```
