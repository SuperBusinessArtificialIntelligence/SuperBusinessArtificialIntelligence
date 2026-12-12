| 项目 | 内容 |
|------|------|
| **文档编号** | SBAI-DOC-CMP-002 |
| **版本** | V1.0 |
| **日期** | 2026-12-11 |
| **编制人** | SBAI 项目组 |
| **状态** | 实测基线（以 `sbai-ai-startup` / `sbai-vue-startup` 源码为唯一事实来源） |
| **对标对象** | Apache Superset 6.1.x（7.0 已进入 RC，2026-12 口径） |
| **与旧文档关系** | 修正并细化 `docs/SBAI_vs_Superset_全量功能矩阵.md`（V1.0，对标 5.x） |

# SBAI vs Apache Superset：功能与细节差距（实测版）

> 本文只回答一个问题：**按今天的代码，SBAI 与 Superset 的真实差距在哪，差在功能还是差在细节。**
> 结论优先、证据在后；对 SBAI 的判定一律以源码为准，不采用功能清单/宣传口径。

---

## 0. 结论摘要（先看这 8 条）

1. **差距的主战场是"分析内核"，不是图表数量。**
   Superset 的 Explore 建立在一层"薄语义层"上：数据集（物理/虚拟）、计算列、指标（SQL 表达式/Jinja）、时间列与时间粒度、聚合方式、同环比、TopN、高级分析、异步查询与缓存。
   SBAI 的图表取数链路是**单表 + SELECT 字段 + WHERE + ORDER BY + LIMIT**，**没有 GROUP BY、没有聚合方式、没有时间粒度**（`ChartSqlBuilder.build`）。

2. **图表"看起来有 25 种，实际只有 1 个维度 + 1 个指标生效。**
   渲染层只取 `dimensions[0]` 与 `metrics[0]`（`src/utils/chartOptions.js` 的 `mockSeries`），其余维度/指标被忽略；箱线图、蜡烛图、瀑布图、雷达图的部分数据是**用单指标乘系数合成**的。

3. **取数失败会展示"假数据"。**
   `ChartPreview.vue` / `DashboardChart.vue` 在无数据或异常时回落到示例序列（'A/B/C/D' + 合成值），只挂一个 "mock data" 小标签。这比"报错"更危险——用户可能把演示数据当真实数据。

4. **仪表盘是"固定栅格 + 临时筛选"，不是 Superset 的自由画布。**
   拖入组件后 `col=1`、`w=6`、`h=3` 全部写死，运行时按固定 `col-span-4` 排列（`Editor.vue` / `DashboardRuntime.vue`）；没有保存到布局里的原生筛选器、没有时间范围、没有 Tab/Markdown 组件、没有全屏/4K/轮播、没有缩略图、`autoRefreshSeconds` 只存不用。

5. **定时报表不是"仪表盘报表"。**
   `ReportService.buildQuerySql` 按 `reportType` 生成**写死查 `t_user`** 的 SQL；导出 PDF/Word/PPT 是**纯文字版**，不渲染图表/表格；定时任务只发通知文本，不带附件。Superset 走的是 Playwright 无头浏览器截仪表盘 + 邮件/CSV 附件。

6. **权限、审计、多租户、嵌入"有形无实"。**
   后端只有 `anyRequest().authenticated()`，全仓 **0 个** `@PreAuthorize`/`hasRole`；登录不返回 roles/permissions，但前端 store 会读；`refresh` 把角色降级为 `ROLE_USER`；无 RLS；审计表存在但 `AuditService.insert` **无调用点**；租户只有 CRUD、无请求级隔离；嵌入 token 是 `"token-<id>-<ts>"` 字符串，**不签名、不校验过期**。

7. **AI 服务端是占位实现，构不成对 Superset 的差异化。**
   `Nl2SqlService` 固定返回 `SELECT * FROM sample_table`；`Mock/Api/Ollama` 三个 LLM 客户端都返回硬编码字符串；RAG `search` 恒为空、`answer` 是字符串拼接；`ForecastService` 返回空数组；`InsightService` 固定文案；知识库 `reindex` 空实现。
   而 Superset 6.1 已内置 **MCP 服务**（Claude/ChatGPT 等外部 AI 客户端可结构化地查数据、建图），"AI 是 SBAI 独有"的说法从 2026-05 起不再成立。

8. **但 Superset 也不是全能，SBAI 的真实差异点仍在"治理与国产化形态"。**
   数据质量规则**真实执行 SQL**（`QualityService`）、列级 DENY/MASK **真实生效**、IM Webhook **真实推送**、SSO（LDAP Bind / OAuth2 授权码 / SAML 元数据）**有真实实现**、报告订阅表与接口齐全、5 种语言内置、中文原生。
   问题在于：这些点目前只能支撑"演示 + 轻量交付"，还撑不起"可验收的 BI 平台"。

> 一句话：**Superset 差的是"场景广度"，SBAI 差的是"分析深度 + 工程闭环"。**
> 继续加界面模块的边际收益已经很低，P0 应转向"查询内核 + 真实报表 + 权限闭环"。

---

## 1. 差距分级总表

| 能力域 | Superset | SBAI 实测 | 差距等级 | 差距性质 |
|--------|----------|-----------|----------|----------|
| 数据集 / 语义层 | 虚拟数据集、计算列、指标、JOIN、时间粒度 | 单表、无分组、无时间粒度 | **P0 严重** | 内核缺失 |
| Explore 图表构建 | 拖拽 + 聚合 + 时间 + TopN + 高级分析 | 选维度/指标 + 简单过滤 | **P0 严重** | 内核缺失 |
| 图表渲染正确性 | 多系列、多指标、真实统计 | 只取第 1 维度/第 1 指标，部分伪造 | **P0 严重** | 正确性风险 |
| 仪表盘布局 / 筛选 | 自由栅格、原生筛选器、Tab、全屏 | 固定栅格、临时筛选、无原生筛选模型 | **P1 高** | 体验差距 |
| SQL Lab | 完整 IDE、异步、服务端保存、导出 | Textarea + localStorage | **P1 高** | 体验差距 |
| 报表 / 告警 | 截图报表、SQL 条件告警、重试/日志 | 写死 SQL、文字导出、仅通知 | **P0 严重** | 正确性风险 |
| 权限 / 安全 | 接口级 RBAC、RLS、签名 Guest Token | 仅登录态、无 RLS、token 不签名 | **P0 严重** | 安全风险 |
| 性能 / 异步 / 缓存 | Celery、Redis、WebSocket、虚拟化 | 同步、无缓存、实时模块空实现 | **P1 高** | 架构差距 |
| 数据源 | 40+ 方言、元数据同步、SSL/SSH/OAuth | 150+ 类型元数据，驱动不全、无同步 | **P1 中高** | 交付差距 |
| 交付 / 生态 | Docker/Helm、CLI、插件、MCP、扩展框架 | 手册 + 旧 JAR，未验证 | **P1 中高** | 交付差距 |
| 治理 / 指标 / 填报 / ETL | 无对应产品域 | 有形态，深度不一 | **P2 差异点** | 需诚实降级 |
| 中文 / 信创 / 商业授权 | 弱 / 需自适配 / 无 | 有布局，未闭环 | **P2 差异点** | 尚未兑现 |

---

## 2. 数据集与语义层（Superset 的根基，SBAI 最缺）

Superset 把"数据集"作为一等公民：物理表、SQL 生成的虚拟数据集、计算列、指标（含 SQL 表达式/Jinja）、时间列与默认粒度、JOIN、字段类型/日期格式、缓存 TTL、数据集级权限。
SBAI 的等价物是 `t_olap_cube` 与 `dataset_config_json`，但图表并不走 cube，而是直接拼表名。

| # | 细节能力 | Superset | SBAI 实测 | 影响 | 证据 |
|---|----------|----------|-----------|------|------|
| 2.1 | 虚拟数据集（SQL 作为数据集） | ✅ | ❌ 仅物理表/表名 | 无法在 SQL 结果上建图 | `visual/dto/ChartDatasetConfig.java` 只有 table/tableName |
| 2.2 | 计算列（维度表达式） | ✅ | ❌ | 无法做 case when / 拼接维度 | 同上 |
| 2.3 | 指标定义（SQL 表达式、ad-hoc、Jinja） | ✅ | 🔧 只接受 `SUM(col)` 形式字符串，且无指标选择 UI | 指标不可复用、不可治理 | `ChartSqlBuilder.AGGREGATE_PATTERN` |
| 2.4 | 时间列 + 时间粒度（秒~年、周起始） | ✅ | ❌ | 趋势图只能按原始值 | 无相关字段 |
| 2.5 | GROUP BY / HAVING | ✅ 自动生成 | ❌ 生成的 SQL 无 GROUP BY | 聚合结果错误或退化为明细 | `ChartSqlBuilder.build`：`SELECT fields FROM table ... LIMIT` |
| 2.6 | 数据集 JOIN | ✅ | ❌ | 只能单表分析 | 同上 |
| 2.7 | 数据集级权限 | ✅ | ❌ | 无法按数据集授权 | 无 |
| 2.8 | 数据集缓存 TTL | ✅ | ❌ | 每次查询都打库 | 无 |
| 2.9 | 字段类型/日期格式/数值格式 | ✅ | ❌ | 前端靠字符串猜测 | 无 |
| 2.10 | 列同步（扫描表结构） | ✅ | 🔧 `MetadataService.sync` 只改状态字段 | 元数据是"手工台账" | `governance/service/MetadataService.java` |
| 2.11 | 指标目录/血缘/质量 | ❌ | ✅ 指标中心 + 质量规则 + 血缘 CRUD | SBAI 优势，但未与图表打通 | `metric/`、`governance/` |

**关键结论**：SBAI 有"指标中心"这个 Superset 没有的产品域，但**图表查询不引用指标中心**，两套模型各走各的。这是"有治理、没治理到分析链路"的典型断层。

---

## 3. Explore / 图表构建（差距最直观）

| # | 细节能力 | Superset | SBAI 实测 | 影响 | 证据 |
|---|----------|----------|-----------|------|------|
| 3.1 | 字段拖拽（维度/指标分区） | ✅ | 🔧 MultiSelect，无聚合方式选择 | 只能"选列"，不能"定聚合" | `views/explore/Explore.vue` |
| 3.2 | 聚合方式（SUM/AVG/COUNT DISTINCT/...） | ✅ | ❌ 前端只送数值列名；后端只认正则聚合串 | 默认返回明细，图表"看起来对"其实没聚合 | `Explore.vue` + `ChartSqlBuilder` |
| 3.3 | 多维度 / 多指标 | ✅ | ❌ 渲染只用 `dimensions[0]`、`metrics[0]` | 选多个字段只生效第一个 | `utils/chartOptions.js` `mockSeries` |
| 3.4 | 时间范围 / 时间粒度 / 对比 | ✅ | ❌ | 无法做周/月趋势、同比环比 | 无 UI 与 SQL 支持 |
| 3.5 | 排序（按指标/维度） | ✅ | 🔧 SQL 支持 orderBy，Explore 无 UI | 只能默认顺序 | `ChartDatasetConfig.orderBy` |
| 3.6 | TopN / 行数限制 | ✅ | 🔧 固定 limit（默认 500，硬上限 5000） | 无法"取 Top 10" | `DataSourceService` |
| 3.7 | 百分比 / 贡献度 / 累计 / 滚动窗口 | ✅ | ❌ | 分析表达力缺失 | 无 |
| 3.8 | 高级分析（预测、异常检测、箱线统计） | ✅ 内置 | ❌ `ForecastService` 返回空数组 | "AI 预测"名不副实 | `ai/service/ForecastService.java` |
| 3.9 | Ad-hoc 过滤器（AND/OR、嵌套、模板） | ✅ | 🔧 单层 AND、7 种运算符 | 复杂筛选做不了 | `Explore.vue` filterOperators |
| 3.10 | 图表注释层（Annotations） | ✅ | ❌ | 无法标注事件/节假日 | 无 |
| 3.11 | View query / View results / Copy | ✅ | 🔧 接口返回 `sql` 字段，但前端未展示 | 用户无法自证口径 | `ChartService.getData` |
| 3.12 | 图表缓存 / Force refresh | ✅ | ❌ | 高并发直接打库 | 无 |
| 3.13 | 导出 CSV/Excel/图片 | ✅ | ❌（仅 SQL Lab 前端 CSV） | 图表结果带不走 | 无 |
| 3.14 | 预览不落库（ad-hoc） | ✅ | ❌ 预览即 create/update 图表 | 探索污染资产库 | `ChartPreview.vue` |
| 3.15 | 错误/空态 | ✅ | ❌ 异常回落假数据 | 误导决策 | `DashboardChart.renderMock` |
| 3.16 | 图表所有者 / 认证徽章 / 标签 | ✅ | ❌ | 资产治理缺失 | 无 |
| 3.17 | 从 SQL 建图 / 另存为数据集 | ✅ | ❌ | SQL 与图表割裂 | 无 |

---

## 4. 图表类型与渲染质量

| # | 细节能力 | Superset | SBAI 实测 | 证据 |
|---|----------|----------|-----------|------|
| 4.1 | 图表数量与插件体系 | ✅ 官方 40+，viz 插件生态 | 🔧 前端 25 类、后端 21 类，清单不一致；无插件机制 | `utils/chartOptions.js`、`ChartService.CHART_TYPES` |
| 4.2 | 表格 / 透视表（行列汇总、条件格式） | ✅ | 🔧 表格只有"维度/值"两列 | `ChartPreview.vue` |
| 4.3 | 数值格式（千分位、单位、精度） | ✅ | ❌ | — |
| 4.4 | 轴/图例/堆叠/平滑/标签配置 | ✅ | 🔧 仅颜色可选，多数样式硬编码 | `Editor.vue` |
| 4.5 | 双轴（用户配置） | ✅ | 🔧 固定奇偶系列双轴 | `chartOptions.js` |
| 4.6 | 箱线图 / 蜡烛图 / 瀑布图 | ✅ 真实统计 | ❌ 单指标乘系数伪造（0.5/0.8/1.2 等） | `chartOptions.js` |
| 4.7 | 地图（经纬度、轨迹、多边形） | ✅ deck.gl | 🔧 仅中国地图 + 名称映射，GeoHeat 无坐标 | `assets/map/china.json` |
| 4.8 | 大数据量降采样 | ✅ | ❌ 前端全量渲染（上限 5000 行） | — |
| 4.9 | KPI 卡（真实值/同比/目标） | ✅ | 🔧 只显示指标名字符串 | `ChartPreview.vue` |

---

## 5. 仪表盘（Superset 的核心载体）

| # | 细节能力 | Superset | SBAI 实测 | 影响 | 证据 |
|---|----------|----------|-----------|------|------|
| 5.1 | 自由栅格（拖拽/缩放/层级） | ✅ react-grid-layout | ❌ 拖入即追加，`col=1/w=6/h=3` 写死，运行时不使用 | 版式能力基本为零 | `Editor.vue handleDrop` |
| 5.2 | 行/列容器 | ✅ | ❌ | — | — |
| 5.3 | Tab 页签 | ✅ | ❌ | 无法组织多主题大屏 | — |
| 5.4 | Markdown / Divider / Header 组件 | ✅ | 🔧 非图表组件是占位卡（灰色图标） | 大屏缺叙事能力 | `DashboardRuntime.vue` |
| 5.5 | 原生筛选器（类别/数值范围/时间范围/时间粒度） | ✅ | 🔧 运行时临时加，仅类别多选，值来自已加载结果 | 筛选器不可保存、不可复用 | `DashboardRuntime.vue` |
| 5.6 | 筛选器默认值/必填/级联/作用域 | ✅ | ❌ | 无法做联动筛选 | 同上 |
| 5.7 | 全局时间范围 | ✅ | ❌ | — | — |
| 5.8 | 交叉过滤（emit/receive 配置） | ✅ | 🔧 同数据源 + 同维度，点击即联动，无范围/清除策略 | 可用但边界窄 | `onPointClick` |
| 5.9 | Drill-by / Drill-to-detail | ✅ | 🔧 预配置 `drillFields`，客户端过滤聚合 | 下钻依赖人工配置 | `DashboardChart.vue` |
| 5.10 | 自动刷新间隔 | ✅ | ❌ `autoRefreshSeconds` 只存不用 | 大屏不会自动刷新 | `DashboardService` |
| 5.11 | 全屏 / 演示模式 | ✅ | 🔧 `Screen.vue` = 暗色背景 + 运行时；无 4K 画布、无轮播 | "4K 大屏/轮播"未实现 | `views/visualize/Screen.vue` |
| 5.12 | 永久链接 / 公开只读 | ✅ permalink + public | 🔧 `shareStatus` 字段，无公开访问端点 | 无法对外分享 | `ShareStatus` 未消费 |
| 5.13 | 缩略图 | ✅ Thumbnail service | ❌ 字段存在但不生成 | 资产浏览体验差 | `thumbnail_url` |
| 5.14 | 复制 / 资产导入导出 | ✅ ZIP/YAML | 🔧 `clone` 后端 + 浏览器导出 JSON | 无跨环境迁移 | `Editor.vue` |
| 5.15 | 仪表盘级 RBAC / 所有者 | ✅ | ❌ | 任何登录用户可改 | — |
| 5.16 | 仪表盘截图报表 | ✅ Playwright | ❌ | 无法"发一张看板" | 无 |
| 5.17 | 看板虚拟化 | ✅ 6.1 | ❌ 全量渲染 | 大屏性能差 | — |

---

## 6. SQL Lab

| # | 细节能力 | Superset | SBAI 实测 | 证据 |
|---|----------|----------|-----------|------|
| 6.1 | 代码编辑器（补全/高亮/括号/快捷键） | ✅ ACE/Monaco | ❌ 纯 `Textarea`，格式化是正则替换 | `views/olap/SqlLab.vue` |
| 6.2 | Schema 浏览器（库/模式/表/列类型/预览） | ✅ | 🔧 查 `information_schema`，Oracle/DM8 等方言不通用；无类型/预览 | `DataSourceController` |
| 6.3 | 异步执行 + 轮询 + 取消 | ✅ Celery | ❌ 同步阻塞（默认 30s，上限 120s） | `DataSourceService.query` |
| 6.4 | 查询历史（服务端、可检索/共享） | ✅ | ❌ `localStorage`，单浏览器 | `HISTORY_KEY` |
| 6.5 | 保存查询（服务端、权限、标签） | ✅ | ❌ `localStorage`，同名覆盖 | `SAVED_KEY` |
| 6.6 | 多 Tab 持久化 | ✅ | 🔧 内存态，刷新即丢 | `tabs.value` |
| 6.7 | 结果导出 CSV/Excel | ✅ | 🔧 仅当前页数据前端拼 CSV | `exportCsv` |
| 6.8 | CTAS / 建视图 / Explore from SQL | ✅ | ❌ `SqlGuard` 只读 | `SqlGuard` |
| 6.9 | SQL 片段 / Jinja 模板 | ✅ | ❌ | — |
| 6.10 | 超时/行数/成本估算 | ✅（成本估算部分引擎） | 🔧 硬编码 500/5000 行、30–120s | — |
| 6.11 | 结果图表化 | ✅ | ❌ | — |
| 6.12 | SQL 注入防护 | ⚠️ 依赖 DB 权限 | ✅ `SqlGuard` 只读 + 单语句 + 注释剥离 | `datasource/support/SqlGuard.java` |

> 注：原矩阵把 SQL Lab 标为 ✅，实测应降为 **🔧**；"SQL 注入防护"确实可算 SBAI 优项。

---

## 7. 报表与告警

| # | 细节能力 | Superset | SBAI 实测 | 证据 |
|---|----------|----------|-----------|------|
| 7.1 | 报表内容来源 | 仪表盘/图表截图 | ❌ 按 `reportType` 写死查 `t_user` | `ReportService.buildQuerySql` |
| 7.2 | 报表组成（图表/表格/文本/图片） | 截图 | 🔧 富文本编辑器，插入图表是 `[Chart placeholder]` 文本 | `views/reports/Editor.vue` |
| 7.3 | 导出格式 | PDF/PNG（截图） | 🔧 PDF/Word/PPT 真实文件，但纯文字 | `ReportService.export*` |
| 7.4 | 邮件附件 / 内嵌图 | ✅ | ❌ 只发通知文本 | `notifySubscribers` |
| 7.5 | 告警（SQL 条件、阈值、宽限、重试） | ✅ | ❌ 仅质量规则告警（语义不同） | `SchedulerTick.tickQuality` |
| 7.6 | 渠道 | Email/Slack/Webhook/Teams | ✅ 邮件 + 钉钉/企微/飞书 Webhook | `ImWebhookService` |
| 7.7 | 运行历史 / 日志 / 重试 / Run as | ✅ | 🔧 只有 `lastRunAt` + 通知 | `ReportService` |
| 7.8 | 订阅（按用户/渠道） | ✅ | ✅ 表 + 接口齐全 | `ReportSubscriptionController` |
| 7.9 | 模板市场 | ❌ | ✅（SBAI 独有，前端模板 JSON） | `TemplateMarketController` |

---

## 8. 权限、安全、审计、租户、嵌入

| # | 细节能力 | Superset | SBAI 实测 | 风险 | 证据 |
|---|----------|----------|-----------|------|------|
| 8.1 | 接口级 RBAC | ✅ FAB 权限 + 每 API | ❌ 全仓 0 个 `@PreAuthorize`/`hasRole` | **越权** | `SecurityConfig` |
| 8.2 | 登录返回角色/权限 | ✅ | ❌ 只返回 token+user；前端 store 读 `roles/permissions` 为 `undefined` | 前端权限形同虚设 | `AuthService.login`、`stores/auth.js` |
| 8.3 | 刷新令牌保留角色 | ✅ | ❌ 降级为 `ROLE_USER` | 刷新后掉权/错权 | `AuthService.refreshToken` |
| 8.4 | RLS 行级安全 | ✅（SQL Lab 需开关） | ❌ 无 | 数据越权 | 全仓无实现 |
| 8.5 | 列级安全 | ⚠️ 实验性 | ✅ 结果集 DENY/MASK | SBAI 优项 | `ColumnPermissionService` |
| 8.6 | 数据库/模式/数据集访问控制 | ✅ | ❌ | 任一登录用户可查任意数据源 | `DataSourceController` |
| 8.7 | 多租户隔离 | ❌ 社区版无 | 🔧 仅租户 CRUD/用量，无请求级过滤 | 租户是台账 | `TenantController` |
| 8.8 | 审计日志 | 🔧 Action log | ❌ 表/查询/导出有，`insert` 无调用点 | 无法追溯 | `AuditService` |
| 8.9 | 登录防爆破 / 验证码 / 锁定 | ✅ 可配 | ❌ | 可撞库 | `AuthController` |
| 8.10 | 数据源凭据加密 | ✅ SECRET_KEY | ❌ `conn_config_json` 明文（含 password） | **凭据泄露** | `DataSourceConfig` |
| 8.11 | 嵌入 Guest Token 签名/过期/RLS | ✅ | ❌ `"token-<dashboard>-<user>-<ts>"`，仅判前缀 | **伪造嵌入** | `EmbedTokenService` |
| 8.12 | 公开链接 | ✅ | ❌ | 无法对外发布 | — |
| 8.13 | SSO | ✅ OAuth/OIDC/LDAP（SAML 7.0） | 🔧 LDAP Bind / OAuth2 授权码 / SAML 元数据有真实实现，但不影响后端授权 | 认证 ≠ 授权 | `SsoService` |
| 8.14 | License 授权校验 | ❌ 开源即用 | 🔧 有表与查询，无任何拦截/限制 | 商业双轨未落地 | `LicenseService` |

---

## 9. 性能、异步、缓存、架构

| # | 细节能力 | Superset | SBAI 实测 | 证据 |
|---|----------|----------|-----------|------|
| 9.1 | 异步查询队列 | ✅ Celery | ❌ Controller 线程内同步执行 | `DataSourceService.query` |
| 9.2 | 全局任务框架 | ✅ 6.1 | ❌ | — |
| 9.3 | 查询/图表/看板缓存 | ✅ Flask-Caching + Redis | ❌ `RedisService` 全仓无调用点 | `config/RedisService.java` |
| 9.4 | WebSocket 异步结果 | ✅ | ❌ `RealtimeService.publish/broadcast` 空实现；前端 Stomp/SockJS 未安装 | `RealtimeService`、`RealtimeDashboard.vue` |
| 9.5 | 看板虚拟化 | ✅ 6.1 | ❌ | — |
| 9.6 | 连接池 | ✅ | ✅ Hikari（每源 4 连接） | `DataSourceService.buildPool` |
| 9.7 | 查询超时 / 行数上限 | ✅ 可配 | ✅ 硬编码上限 | `DataSourceService` 常量 |
| 9.8 | 多节点 / 分布式协调 | ✅ | ❌ 模块化单体 | `pom.xml` |
| 9.9 | 预聚合 / 物化视图 | ✅（数据集/引擎侧） | ❌ | — |

---

## 10. 数据源与连接

| # | 细节能力 | Superset | SBAI 实测 | 证据 |
|---|----------|----------|-----------|------|
| 10.1 | 官方方言数量 | ✅ 40+（6.1 新增 MongoDB 等） | 🔧 表里 150+ 连接器类型，`pom.xml` 实际驱动约 20 个 | `migration_003_expand_da*.sql` |
| 10.2 | 信创库（DM8/金仓/GBase/OceanBase） | ❌ 需自写方言 | 🔧 类型/URL 模板已 seed，但 DM8/金仓/GBase 驱动未打包、方言依赖 `information_schema` | 同左 |
| 10.3 | 连接向导（SSL/SSH 隧道/OAuth2/impersonation） | ✅ | ❌ 仅 host/port/db/user/pass + 原始 JSON | `views/datasource/New.vue` |
| 10.4 | 元数据同步（表/列/类型/主键/索引） | ✅ | ❌ 仅状态位 | `MetadataService.sync` |
| 10.5 | 测试连接 | ✅ | ✅ 真实连接 + 产品/版本回显 | `DataSourceService.test` |
| 10.6 | 文件上传建表（CSV/Excel/Parquet） | ✅ 上传到库 | 🔧 Excel 只存文件名，不解析；Parquet 有依赖无链路 | `ExcelImportService` |
| 10.7 | 数据源权限 | ✅ | ❌ | — |
| 10.8 | 只读保护 | ⚠️ | ✅ SqlGuard | SBAI 优项 |

> "支持 100+/150+ 数据源"目前是**连接器目录口径**，不是**可用口径**。对外应写"内置 20+ JDBC 驱动，150+ 连接器模板"。

---

## 11. 交付与生态

| # | 细节能力 | Superset | SBAI 实测 |
|---|----------|----------|-----------|
| 11.1 | Docker Compose / Helm | ✅ | 🔧 部署手册 + 脚本；Docker 未验证，JAR 为旧构建 |
| 11.2 | CLI（db upgrade / import-export / fab） | ✅ | ❌ |
| 11.3 | 资产包导入导出 | ✅ ZIP/YAML | ❌ |
| 11.4 | 扩展 / 插件框架 | ✅ 6.1 Extensions + viz plugins | ❌ ECharts 硬编码 |
| 11.5 | MCP / AI 接口 | ✅ 6.1 内置 MCP | ❌ |
| 11.6 | i18n | ✅（5.0 起翻译不默认打包） | ✅ 5 语言内置、中文原生 |
| 11.7 | 文档 / 社区 | ✅ 数万 star | 🔧 文档多，但与实现有偏差 |
| 11.8 | 商业授权 | ❌ | 🔧 有 License 表，无强制 |

**额外细节（产品面）**：SBAI 前端保留了 Vue 模板的电商、博客、邮件、聊天、任务、UI Kit 等演示页（`src/views/e-commerce`、`apps/`、`uikit/`），与 BI 主界面混在同一导航体系里；Superset 的功能面更聚焦。这类"模板残留"会直接影响政企验收时的产品可信度。

---

## 12. SBAI"独有能力"逐项核验（诚实口径）

| 能力 | 旧文档口径 | 实测 | 说明 |
|------|------------|------|------|
| NL2SQL | ✅ | ❌ | 固定 `SELECT * FROM sample_table`（`Nl2SqlService`） |
| AI 对话 | ✅ | ❌ | 固定回复 `AI response to: ...`（`AiAgentService`） |
| 多模型 LLM 网关 | ✅ | ❌ | Mock/Api/Ollama 均返回硬编码字符串 |
| RAG 知识库 | ✅ | ❌ | `search` 恒空，`answer` 字符串拼接；`reindex` 空 |
| 预测 / 自动洞察 | ✅ | ❌ | `ForecastService` 空数组、`InsightService` 固定文案 |
| 多 Agent | 🔧 | ❌ | 无工具调用与编排 |
| 报表生成 | ✅ | 🔧 | 写死 `t_user` SQL + 纯文字导出 |
| Excel 融合分析 | 🔧 | ❌ | `ExcelFusionService` 返回空 Map；导出返回 `"exported"` |
| 数据填报 | ✅ | 🔧 | 表单/记录真实落库；导出为假 |
| 元数据管理 | ✅ | 🔧 | CRUD 真实，扫描未实现 |
| 血缘 | ✅ | 🔧 | 表/边 CRUD + 图谱，无自动解析 |
| 多租户 | ✅ | ❌ | 仅 CRUD，无隔离 |
| 审计 | ✅ | ❌ | 无写入点 |
| 4K 大屏 / 轮播 | ✅ | ❌ | `Screen.vue` 只是暗色运行时 |
| 交叉过滤 | 🔧 | 🔧 | 真实但仅同数据源/同维度 |
| ETL 编排 | ✅ | 🔧 | 顺序执行**只读 SQL**，无写入/转换/重试/并行/依赖 |
| 数据质量 | ✅ | ✅ | 规则在目标库真实执行 SQL |
| 脱敏 / 列权限 | ✅ | ✅ | 结果集 DENY/MASK 真实生效 |
| IM 集成 | ✅ | ✅ | 钉钉/企微/飞书 Webhook 真实推送 |
| SSO | 🔧 | ✅ | LDAP/OAuth2/SAML 有真实实现 |
| 信创库 | ✅ | 🔧 | 模板齐全，驱动/方言未闭环 |

---

## 13. 细节差距 Top 30（按"用户可感知"排序）

1. 图表 SQL 无 `GROUP BY`，选了指标也不聚合。
2. 多维度/多指标只渲染第一个。
3. 无聚合方式选择（SUM/AVG/COUNT DISTINCT…）。
4. 无时间列/时间粒度，做不了周/月趋势。
5. 筛选器不能保存进仪表盘，刷新即丢（仅 URL 保存）。
6. 筛选器候选值来自"已加载结果"，不是数据库 distinct 值。
7. 图表查询失败展示假数据，而不是错误态。
8. 预览图表会写入资产库，不能纯探索。
9. 仪表盘拖拽后位置固定，不能缩放/换位/分栏。
10. 无 Tab / Markdown / 分割线 / 标题组件（只有占位卡）。
11. 无全局时间范围与原生时间筛选器。
12. 无自动刷新（字段存了不用）。
13. 无全屏演示/4K/轮播。
14. 无缩略图、无公开链接、无资产导入导出。
15. 无图表/仪表盘所有者、认证、标签。
16. 报表 SQL 写死查 `t_user`，与报表配置无关。
17. 报表导出无图表/表格，仅文字。
18. 定时报表不带附件、不带截图。
19. 无 SQL 条件告警（阈值/宽限/重试/日志）。
20. SQL Lab 是 Textarea，无补全、无异步、无取消。
21. 查询历史/保存查询在 `localStorage`，换机即丢、不可共享。
22. 查询结果不能导出 Excel/CSV（服务端）、不能一键建图。
23. 无查询缓存，重复查询重复打库。
24. 无异步任务与 WebSocket 推送（实时模块空实现）。
25. 后端无接口级鉴权，任意登录用户可调用户/租户/许可/数据源接口。
26. 无 RLS，只有"结果集列级"控制。
27. 数据源密码明文入库。
28. 嵌入 token 不签名、不过期，可伪造。
29. 审计日志无写入点，等保"可追溯"不成立。
30. 数据源元数据不扫描，SQL Lab 的表/列靠现场查询。

---

## 14. 对既有《SBAI_vs_Superset_全量功能矩阵》的修正建议

| 旧文档表述 | 问题 | 建议 |
|------------|------|------|
| 对标 Superset 5.x | 版本过期 | 改为 6.1.x（7.0 RC），并补 MCP/Extensions/Global Task Framework/MongoDB |
| "Superset 无 AI，SBAI 独有" | 6.1 已内置 MCP；SBAI AI 为占位 | 改为"Superset 提供 MCP 接口，无原生对话 UI；SBAI AI 当前为演示实现" |
| 报表生成 ✅、多格式导出 ✅ | 写死 SQL + 纯文字导出 | 降为 🔧，注明"内容未与图表/看板绑定" |
| 4K 大屏 + 轮播 ✅ | 未见实现 | 降为 📋 |
| 多租户 ✅ | 无隔离 | 降为 🔧/📋 |
| 审计日志 ✅ | 无写入 | 降为 🔧 |
| ETL ✅ | 只读 SQL 顺序执行 | 标注"仅 SQL 节点串联，无数据落地" |
| 数据源 100+ ✅ | 驱动未打包 | 改为"连接器模板 150+，内置驱动 20+" |
| SQL Lab ✅ | Textarea + localStorage | 降为 🔧 |
| 图表 50+ ✅ | 25 类，且部分合成数据 | 降为 🔧，并注明"多系列/聚合未生效" |
| 交叉过滤 🔧 | 实际比文档强 | 可上调为 ✅（限定"同数据源/同维度"） |
| 信创原生 ✅ | 驱动/方言未闭环 | 改为 🔧，列出已验证库清单 |

---

## 15. 建议的补齐顺序（如果目标是"可交付 + 对标 Superset 核心"）

### P0（先做，2–4 周；不做则无法验收）

1. **查询内核**：`ChartSqlBuilder` 支持
   - 维度/指标分离、聚合函数白名单、`GROUP BY`、`HAVING`、`ORDER BY`、`LIMIT/TopN`；
   - 时间列 + 时间粒度（`DATE_TRUNC`/`DATE_FORMAT` 方言适配）；
   - 多指标多系列；
   - 单测覆盖（现有 H2 端到端测试可扩展）。
2. **渲染正确性**：多维度/多指标、真实空态/错误态，**移除假数据回落**（`mockSeries` 只保留 Storybook/演示开关）。
3. **报表取数**：报表绑定 `chartId/dashboardId/自定义 SQL`，去掉 `t_user` 硬编码；导出按"表格 + 图表占位"至少输出真实数据表。
4. **权限闭环**：
   - 登录返回 `roles/permissions`；
   - 后端 `@PreAuthorize`/拦截器覆盖用户、租户、许可、数据源、报表、嵌入；
   - 嵌入 token 改 HS256/RS256 签名 + 过期 + dashboard 绑定；
   - 数据源密码 AES-GCM 加密；
   - 审计通过 Filter/AOP 写入（登录、查询、导出、权限变更）。
5. **资产安全**：修复 `refresh` 角色降级；关闭未授权注册或加邀请码。

### P1（4–8 周；对标 Superset 核心体验）

- 数据集/语义层：虚拟数据集、计算列、指标、JOIN、时间列、缓存 TTL、数据集权限。
- 原生筛选器：保存到布局、类别/数值范围/时间范围、默认值、级联、作用域。
- 仪表盘：自由栅格（vue-grid-layout 或自研）、Tab/Markdown/Divider、自动刷新、全屏、缩略图、公开链接。
- SQL Lab：Monaco/ACE、服务端保存查询/历史、异步任务 + 轮询 + 取消、结果导出、从 SQL 建图。
- 缓存：Redis 查询缓存 + 图表缓存 + 强制刷新。
- 数据源：元数据扫描（表/列/类型/主键）、SSL/SSH、驱动打包清单、方言适配层。
- 告警：SQL 条件 + 阈值 + cron + 重试 + 运行日志 + 邮件/IM 附件。

### P2（差异化，按客户场景排）

- AI 真接入：LLM 网关（真实 HTTP）、schema-aware NL2SQL、RAG embedding、预测（Prophet/时序库）、多 Agent 工具调用。
- 治理深化：自动血缘解析、质量调度看板、指标与图表/报表的血缘打通。
- 大屏/轮播、插件体系、CLI/资产导入导出、Docker/Helm、MCP 服务（若客户需要 AI 生态）。
- 指标中心与 Superset 数据集模型的映射（避免两套语义层）。

---

## 16. 证据索引（关键文件）

| 主题 | 文件 |
|------|------|
| 图表 SQL 生成（无 GROUP BY） | `sbai-ai-startup/src/main/java/ai/businessintelligence/visual/support/ChartSqlBuilder.java` |
| 图表数据集模型 | `.../visual/dto/ChartDatasetConfig.java` |
| 图表取数与类型清单 | `.../visual/service/ChartService.java` |
| 仪表盘服务（autoRefresh 字段） | `.../visual/service/DashboardService.java` |
| 数据源执行/上限/连接池 | `.../datasource/service/DataSourceService.java` |
| SQL 只读防护 | `.../datasource/support/SqlGuard.java` |
| 元数据浏览（information_schema） | `.../datasource/controller/DataSourceController.java` |
| 报表生成（写死 t_user） | `.../report/service/ReportService.java` |
| 报表订阅/通知 | `.../report/service/ReportSubscriptionService.java` |
| 安全链（仅 authenticated） | `.../config/SecurityConfig.java` |
| 登录/刷新（角色降级） | `.../auth/service/AuthService.java` |
| SSO（LDAP/OAuth2/SAML） | `.../auth/service/SsoService.java` |
| 列权限/脱敏 | `.../governance/service/ColumnPermissionService.java` |
| 质量规则（真实执行） | `.../governance/service/QualityService.java` |
| 元数据同步（仅状态位） | `.../governance/service/MetadataService.java` |
| AI 占位实现 | `.../ai/service/Nl2SqlService.java`、`RagService.java`、`ForecastService.java`、`ai/llm/*` |
| 嵌入 token（不签名） | `.../integration/embed/EmbedTokenService.java` |
| IM Webhook（真实） | `.../integration/im/ImWebhookService.java` |
| 实时模块（空实现） | `.../realtime/service/RealtimeService.java` |
| 审计（无写入点） | `.../monitor/service/AuditService.java` |
| 前端图表渲染/假数据 | `sbai-vue-startup/src/utils/chartOptions.js` |
| 前端图表预览（预览即落库） | `.../src/components/ChartPreview.vue` |
| 前端看板运行时（固定栅格/临时筛选） | `.../src/components/DashboardRuntime.vue`、`DashboardChart.vue` |
| 前端看板编辑器（col=1 写死） | `.../src/views/visualize/Editor.vue` |
| 前端 SQL Lab（Textarea/localStorage） | `.../src/views/olap/SqlLab.vue` |
| 前端报表编辑器（图表占位文本） | `.../src/views/reports/Editor.vue` |
| 前端大屏（仅暗色背景） | `.../src/views/visualize/Screen.vue` |

---

## 17. 版本历史

| 版本 | 日期 | 说明 |
|------|------|------|
| V1.0 | 2026-12-11 | 首版实测差距分析：以源码为唯一事实来源，对标 Superset 6.1.x；修正旧矩阵 12 处口径 |
| V1.1 | 2026-12-11 | 落地 P0 查询内核与渲染正确性（见第 18 节） |
| V1.2 | 2026-12-11 | 落地 P1 仪表盘原生筛选器 + 自动刷新 + 非图表组件（见第 19 节） |
| V1.3 | 2026-12-11 | 落地 P2：LIMIT 方言适配、图表类型映射收敛、HAVING UI（见第 20 节） |
| V1.4 | 2026-12-11 | P3 深度差距实测清单：告警/报告/缓存/行级权限/嵌入/审计等（见第 21 节） |
| V1.5 | 2026-12-11 | 落地 P3-A 安全合规：审计埋点、行级安全 RLS、嵌入令牌 JWT 化、看板 ACL（见第 22 节） |
| V1.6 | 2026-12-11 | 落地 P3-B 可信报表/告警：报表数据源泛化 + 指标阈值告警（见第 23 节） |
| V1.7 | 2026-12-11 | 落地 P3-C 性能缓存：Redis 查询结果缓存（按用户隔离）+ 看板预热（见第 24 节） |
| V1.8 | 2026-12-11 | 落地 P3-D 对齐项（部分）：SQL 模板、异步查询、看板导入导出包（见第 25 节） |
| V1.9 | 2026-12-12 | 落地 P0 安全收口：接口级 RBAC + 连接凭据加密（见第 26 节） |
| V2.0 | 2026-12-12 | 落地 P0 安全收口·第二批：登录防爆破/锁定、数据源级访问控制（t_datasource_acl 限制模式）、开放注册治理（open/invite-code/closed）；顺手修复异步查询线程 SecurityContext 缺失导致 ACL/RLS/列级权限失效（见第 27 节） |
| V2.1 | 2026-12-12 | 落地安全收口·第三批：SSO 与后端授权打通（载荷同构/默认角色/禁用拒绝）、License 签名密钥 + 强制拦截开关（SBAI_LICENSE_ENFORCE）、看板 ACL 管理 API + 前端 ACL 管理弹窗（看板/数据源）、看板导入导出前端接线（见第 28 节） |
| V2.2 | 2026-12-12 | 生产成熟·第一批（参照 Superset 6.1）：① 多租户请求级隔离（t_user+核心资产 tenant_id，列表过滤/创建归属/跨租户查询拒绝）；② 虚拟数据集语义层（t_visual_dataset + SQL 子查询建图 + 计算列表达式白名单 + 预览不落库）；③ CSV 导出（图表/SQL Lab 服务端真实数据）；④ SQL Lab 服务端化（查询历史/保存查询，本地兜底）；⑤ 审计扩面（数据源/用户/租户/许可/嵌入/缓存等敏感端点全覆盖）；⑥ Docker 全栈交付（backend/frontend Dockerfile + compose + .env.example + nginx）；⑦ 323 后端测试全绿（见第 29 节） |
| V2.3 | 2026-12-12 | 生产成熟·第二批：虚拟数据集前端管理页（/datasets，SQL/计算列编辑 + SQL 直传预览）+ Explore 数据集模式（列来源切换/联动抑制/datasetId 持久化与回填）+ ChartPreview 重构为"运行即预览不落库"（previewDataset 契约升级为 getData 同构 payload，支持 rawSql 直传）；325 后端测试全绿（见第 30 节） |
| V3.0 | 2026-12-12 | P4-A 快赢三项落地（零新增依赖）：① 审计业务码级失败区分（响应体捕获 16KB 上限 + HTTP/业务码双口径判定 + detail 结构化 JSON）；② 调度租约多节点防重复执行（Redis SETNX 优先 / DB 行级租约兜底 / fail-closed，migration_022）；③ 高级分析基础版真实统计（线性回归预测+95% 置信区间、z-score/IQR 双口径异常检测，`POST /ai/anomalies`）；352 后端测试全绿（见第 31 节）。剩余短板 8 → 5 |
| V3.1 | 2026-12-12 | P4-B 体验内核三项落地（零新增依赖）：① 自由栅格仪表盘布局（12 列 {x,y,w,h}、编辑器拖拽移动/手柄缩放/坐标输入、autoPlace 补空隙、重叠自动下移、旧布局编辑器侧自动迁移，后端导入导出兼容包装格式）；② 全局时间范围（看板级 timeColumn+起止，仅注入未自带时间列的图表，运行时可覆盖并同步 URL）；③ 注释层（t_annotation 看板/图表两级作用域、markLine/markArea 渲染、租户隔离、管理 UI，migration_023）；356 后端 + 94 前端测试全绿（见第 32 节）。剩余短板 5 → 2 |
| V3.2 | 2026-12-12 | P4-C 两线落地：① 截图 sidecar 全链路（sbai-shot 容器：/shot、/pdf、x-shot-key 鉴权、compose profile shot；后端 ScreenshotClient + ThumbnailService：EDIT 权限 + 服务 token 渲染 + data URI 落库 + 每日预热 + 前端缩略图卡片，migration 无、362 后端测试全绿）——6.12 缩略图 ❌→✅（启用条件：部署 sidecar + SBAI_SHOT_* env）；② Monaco/SCA（申请包 docs/SCA申请_Monaco编辑器.md + sqlEditor.js 适配层：Tab/Ctrl+/ 快捷键增强已上线，Monaco 过审后零改动接入）——4.1 SQL 编辑器 ❌→🔧；前端 100 测试全绿（见第 33 节）。剩余短板：Monaco 等审、插件/MCP/CLI（P4-D） |
| V3.3 | 2026-12-12 | P4-D 三项落地（零新增依赖）：① MCP 服务端（JSON-RPC 2.0，POST /api/v1/mcp，5 工具：资产发现/图表语义取数/只读 SQL；全走 ACL/RLS/列权限/租户/SqlGuard 无旁路；行数裁剪 200/500；370 后端测试全绿）——矩阵 10.1 ❌→✅（读类口径），AI 能力从演示级转向真实可用；② 零依赖 CLI（登录/资产/只读 SQL/迁移包导出导入，cli/sbai.mjs）——11.9 ❌→✅；③ chartRegistry 插件注册表地基（第三方图表类型注册渲染，会话级）——11.10 ❌→🔧；前端 107 测试全绿（见第 34 节）。至此"剩余短板 8 项"全部处理完毕（6 关闭、1 等 SCA、1 地基口径） |
| V3.4 | 2026-12-12 | 报表 PDF 附件挂接落地（P4-C 遗留闭环，376 后端测试全绿）：templateConfigJson.dashboardId 挂接看板 → exportPdf 为真实看板截图页（sidecar 失败回退文字 PDF）；generateAttachment PDF→xlsx 双级降级（纯 SQL/表模式为 xlsx 数据附件，P3-B 遗留一并关闭）；MailService multipart 附件 + NotificationService 附件派发（EMAIL 随件；IM/站内正文提示）；SchedulerTick 定时分发接线 + GET /reports/{id}/attachment；详见第 35 节 |

---

## 18. P0 实施进展（本轮已落地）

| 能力 | 状态 | 实现位置 | 验证方式 |
|------|------|----------|----------|
| 维度/指标分离、聚合白名单 | ✅ | `ChartSqlBuilder.compile`（`sum/avg/min/max/count/count distinct`） | `ChartSqlBuilderTest.semanticModelGroupsByDimensions`、`supportsCountDistinct` |
| 自动 `GROUP BY` | ✅ | `ChartSqlBuilder`：语义模型按维度列生成；旧 `fields` 含聚合时按非聚合字段生成 | `ChartSqlBuilderTest.groupsAggregateFields`、`ChartServiceTest.rendersFrontendShapeChart` |
| `HAVING` | ✅ | `ChartDatasetConfig.having` / `ChartDataRequest.having`；字段为裸指标名时自动替换为聚合表达式 | `ChartSqlBuilderTest.supportsHavingOnAggregate` |
| `ORDER BY` / TopN | ✅ | `orderBy` 解析 ASC/DESC，指标裸列名解析为聚合表达式；`LIMIT` 上限 5000 | `ChartSqlBuilderTest.orderByBareMetricUsesAggregate`、`capsLimit` |
| 时间列 + 时间粒度 | ✅ | `timeColumn`/`timeGrain`；方言适配 H2/PG、MySQL、Oracle/达梦、SQL Server、ClickHouse、BigQuery | `appliesTimeGrainForAnsiDialect`、`appliesTimeGrainForMysql`、`appliesTimeGrainForOracle`、`ChartServiceTest.rendersTimeGrainAndMultipleMetrics` |
| 多指标多系列 | ✅ | 后端返回 `dimensionColumns`/`metricColumns`/`semantic`；前端按列位置对齐，方言改写列名也能正确拆系列 | `chartOptions.spec.js` 多指标与时间粒度用例 |
| 真实空态/错误态、移除假数据 | ✅ | `chartOptions.extractSeries` 无有效指标返回 `null`；`ChartPreview`/`DashboardChart` 展示空态与错误信息，不再 `mockSeries` 编造数据 | `ChartPreview.spec.js` 空态/异常用例、`chartOptions.spec.js` 空指标用例 |
| 编辑回填与聚合方式 UI | ✅ | `Explore.vue` 增加聚合方式、时间字段、时间粒度；`parseMetrics/effectiveMetrics` 负责表达式与表单互转 | `chartOptions.spec.js` 回填用例 |

测试结果（本轮执行）：

```text
后端：mvn -Djava.version=17 "-Dtest=ChartSqlBuilderTest,ChartServiceTest" test
      Tests run: 30, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
回归：ChartSqlBuilder/ChartService/DashboardService/DataSourceService/JdbcUrlBuilder/SqlGuard
      Tests run: 58, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
前端：npm.cmd run test
      Test Files 7 passed / Tests 53 passed
```

> 说明：当前开发机仅安装 JDK 17，使用 `-Djava.version=17` 覆盖项目默认的 Java 21 进行验证；CI/生产构建仍建议使用 JDK 21。

---

## 19. P1 实施进展（本轮已落地）

### 19.1 仪表盘原生筛选器（保存进布局，运行时不再临时拼）

| 能力 | 状态 | 实现位置 | 说明 |
|------|------|----------|------|
| 筛选器作为画布控件持久化 | ✅ | `Editor.vue`：`type: 'Filter'` 控件随 `layoutJson` 整体保存 | `handleDrop` 新增筛选器分支；保存时不再为筛选器/布局控件误建 Chart |
| 筛选器配置项 | ✅ | `filterType / filterField / filterDefault / targetWidgetIds / dataSourceId / tableName` | 调色板“筛选组件”5 类：多选、单选、搜索、日期区间、数值区间 |
| 默认值 | ✅ | `dashboardFilters.defaultFilterValue`，进入页面即按默认值过滤 | 支持逗号分隔多值、`起,止` 区间、日期解析（纯日期按本地时区） |
| 作用域 | ✅ | `dashboardFilters.filtersForWidget`：`targetWidgetIds` 白名单 → 数据源一致性 → 同表校验 | 避免 A 源字段拼进 B 源 SQL；不指定目标时按源表/维度匹配 |
| 候选值 | ✅ 后端 + 客户端兜底 | `ChartService.filterValues`（`SELECT DISTINCT ... ORDER BY ... LIMIT`，标识符走 `SqlTokens` 白名单）+ `POST /charts/filter-values` | 运行时优先用后端候选值，行数据去重值合并兜底 |
| 查询条件生成 | ✅ | `buildFilterClauses`：multi→`IN`、single→`=`、search→`LIKE %x%`、dateRange/range→`>=/<=` | 空/全选不生成条件；`DashboardChart` 请求体剥离内部 `id` |
| 客户端兜底过滤 | ✅ | `applyClientFilters/clauseMatchesRow` | 行缺字段不误删；支持 LIKE/比较/IN 语义 |
| URL 同步兼容 | ✅ | `applyClausesToStates`：旧扁平 `[{field,values}]` 链接按字段回填到筛选器控件 | `filters/cross/drill` 三参数仍全部同步 |

### 19.2 自动刷新

| 能力 | 状态 | 实现位置 | 说明 |
|------|------|----------|------|
| `autoRefreshSeconds` 编辑 | ✅ | `Editor.vue` 工具栏下拉（关/10/30/60/300 秒），随看板保存 | `Dashboard.autoRefreshSeconds` 后端链路已存在（entity/DAO/schema） |
| 运行时定时刷新 | ✅ | `DashboardRuntime.vue`：`setInterval` 递增 `refreshToken` | `DashboardChart` 监听 `refreshToken` 防抖重取；0=关闭；卸载清除定时器 |

### 19.3 非图表组件真实渲染

| 组件 | 状态 | 说明 |
|------|------|------|
| Markdown / Rich Text | ✅ | 零依赖 `utils/markdown.js`（默认 HTML 转义，仅自动链接 http(s)，`javascript:` 不成链）；编辑器与运行时均真实渲染 |
| Text | ✅ | 保留换行的纯文本 |
| Title（Header） | ✅ | 内容 + 标题级别（H1–H4 配置） |
| Image | ✅ | `imageUrl` + `alt`，无图时占位 |
| Divider | ✅ | 真实分割线，不再占位图标 |

### 19.4 测试结果（本轮执行）

```text
后端：mvn -Djava.version=17 "-Dtest=ChartServiceTest,ChartSqlBuilderTest,DashboardServiceTest" test
      Tests run: 40, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增：filterValues 去重/排序/非法字段拒绝、autoRefreshSeconds 持久化与更新
前端：npm.cmd run test
      Test Files 10 passed / Tests 71 passed
      新增：dashboardFilters.spec.js（状态/默认值/作用域/URL 恢复/兜底过滤）、
            markdown.spec.js（转义/链接白名单/代码块）、
            DashboardRuntime.spec.js（默认值下发、作用域隔离、自动刷新建立与清除、非图表渲染、旧版筛选条兜底）
前端构建：npm.cmd run build 成功（Editor.vue / DashboardRuntime.vue 模板可编译）
```

### 19.5 遗留事项（P1 未覆盖，转 P2）

- 后端 `filterValues` 的 `LIMIT` 语法未按 Oracle/SQL Server 方言改写（与 `ChartSqlBuilder` 主路径一致的已知项，建议统一抽方言 LIMIT 工具）。
- `HAVING` 已后端支持但 Explore UI 未暴露。
- 后端 21 个小写图表类型与前端 25 个 UI 名称映射不全（`typeNameMap` 覆盖 12 个）。

---

## 20. P2 实施进展（本轮已落地）

### 20.1 LIMIT 方言适配

| 数据库 | 行数上限语法 | 实现位置 | 验证 |
|--------|--------------|----------|------|
| Oracle / 达梦 | `FETCH FIRST n ROWS ONLY` | `ChartSqlBuilder.applyLimit`（公共静态工具） | `appliesFetchFirstForOracleDialect`（oracle/dameng） |
| SQL Server | `SELECT TOP n`（插在 SELECT 后） | 同上 | `appliesTopForSqlServerDialect` |
| H2/PG/MySQL/ClickHouse/BigQuery 等 | `LIMIT n`（维持原状） | 同上 | `keepsLimitForDefaultDialect` |
| 筛选器候选值查询 | 复用同一 `applyLimit`，随数据源方言生成 | `ChartService.filterValues` | 既有 `returnsDistinctFilterValues`（H2 → LIMIT）继续通过 |

> `applyLimit` 同时服务于主查询（`compile` 末尾）与 `filterValues`，limit 统一走 `resolveLimit` 收敛（默认 1000、上限 5000）。

### 20.2 图表类型映射收敛（25 = 25）

| 项 | 之前 | 现在 |
|----|------|------|
| 后端 `CHART_TYPES` | 21 个小写编码 | 25 个小写编码（新增 `dualaxis/effectscatter/geomap/geoheat`），顺序与前端 UI 清单一致 |
| 前端 `typeNameMap` | 12 条映射 | 25 条全量映射，后端任一编码均可还原 UI 名称 |
| 影响面 | 部分类型在编辑器/运行时回退为默认柱状图 | `GET /charts/types` → 编辑器类型下拉、仪表盘布局加载（`typeNameMap` 归一化）、运行时渲染全部对齐 |

验证：`chartOptions.spec.js` 新增用例断言 25 个 UI 名称与映射值集合完全相等。

### 20.3 Explore UI 暴露 HAVING

| 能力 | 状态 | 实现位置 | 说明 |
|------|------|----------|------|
| 指标过滤（HAVING）配置区 | ✅ | `Explore.vue` 数据面板，位于"聚合方式"之后 | 每行：指标（下拉，选项为有效指标表达式如 `sum(Revenue)`）+ 运算符（`>=/<=/>/</=/!=`）+ 阈值 |
| 保存 | ✅ | `datasetConfigJson.having`，阈值自动转数值 | 后端 `ChartDatasetConfig.having` → `HAVING SUM(Revenue) >= ...`（字段经 metricLookup 解析为聚合表达式） |
| 编辑回填 | ✅ | `editChart → backfillHaving` | 兼容 `values` 数组与旧 `value` 单值；切换数据源/表/指标时联动清空 |
| 无指标时禁用 | ✅ | 添加按钮 disabled + 提示文案 | HAVING 仅作用于聚合指标 |

### 20.4 测试结果（本轮执行）

```text
后端：mvn -Djava.version=17 "-Dtest=ChartServiceTest,ChartSqlBuilderTest,DashboardServiceTest" test
      Tests run: 43, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增：appliesFetchFirstForOracleDialect、appliesTopForSqlServerDialect、keepsLimitForDefaultDialect
前端：npm.cmd run test
      Test Files 10 passed / Tests 72 passed
      新增：typeNameMap 全量映射用例
前端构建：npm.cmd run build 成功（Explore.vue 模板可编译）
```

> 至此，第 19.5 节列出的三项 P2 遗留全部关闭。

---

## 21. P3 深度差距实测清单（告警/报告/缓存/行级权限/嵌入/审计等）

> 本节以全工程源码取证（非仅 visual 模块），对标 Superset 6.1.x。
> 结论口径：✅ 真实可用｜🔧 部分/仅管理界面｜⚠️ 空壳（接口在、实现假）｜❌ 缺失。

### 21.1 SBAI 已有且真实的能力（部分为相对 Superset 的优势）

| 能力 | Superset 6.1 对应 | SBAI 实测证据 | 结论 |
|------|-------------------|---------------|------|
| 列级权限（剔除/掩码） | ❌ 原生无（需 Jinja 变通） | `DataSourceService.query` L150-153 调 `ColumnPermissionService.applyToResult`（DENY 剔除列 / MASK 掩码，按 数据源+表+列+角色/用户）；图表、SQL Lab 同链路 | ✅ **SBAI 优势** |
| SSO（LDAP/OAuth2/OIDC/SAML） | ✅ | `SsoService`：LDAP Bind 真连（JNDI）、OAuth 授权码换 token（RestClient）、SAML SP 元数据；配置存 `t_system_config` | ✅ |
| 定时调度 | Celery beat | `SchedulerTick` 每分钟 cron 扫描 ETL/报表/质量规则（单机内存，多节点无分布式锁——代码注释自述） | ✅（⚠️ 多节点） |
| 通知渠道 | Slack/Email | 站内 + `MailService` + IM webhook（钉钉/企业微信/飞书，`ImWebhookService`） | ✅（信创渠道齐全，无 Slack/Teams） |
| 数据治理 | 元数据/血缘/质量（部分） | `governance`：元数据、血缘发现、质量规则评分、脱敏规则管理 | ✅ |
| SQL Lab 基础 | ✅ | `SqlLab.vue`：多 Tab、查询历史、保存查询、CSV 导出 | ✅（无异步执行） |
| 多租户/备份/License | ❌（Superset 无原生多租户） | `system`：Tenant/TenantUsage/BackupService/License | ✅ **SBAI 优势** |

### 21.2 空壳能力（宣称在、实现假——优先修复）

| 能力 | 实测证据 | 与 Superset 差距 | 结论 |
|------|----------|------------------|------|
| 审计日志 | `AuditService.insert` 全工程**零调用**；仅有 list/stats 查看接口 | Superset 全动作落 `logs` 表（查询/看板访问/CRUD） | ⚠️ 空壳 |
| 报表数据源 | `ReportService.buildQuerySql`：`summary/chart/tabular` 三种 reportType 全部**硬编码 SQL 查 `t_user`** | Superset 报表可挂任意 chart/dashboard | ⚠️ 演示级 |
| 嵌入令牌 | `EmbedTokenService.generateToken` 返回 `"token-"+id+时间戳hex`（可伪造）；`validateToken` 仅查前缀；apps 存内存 Map（重启丢失） | Superset guest token = 签名 JWT + 过期 + 资源校验 + RLS 参数 | ⚠️ 空壳 |
| 实时推送 | `RealtimeService.pause/resume/publish/broadcast` 全为**空方法**；后端无 WebSocket 端点（仅 DTO） | Superset 有 async 查询 + Redis stream/socketio | ⚠️ 空壳 |
| Redis 缓存 | `RedisService` 存在但全工程**零调用**；图表查询、仪表盘无任何缓存层 | Superset 结果缓存 + 每图表 cache timeout + 预热 | ⚠️ 未接线 |
| 缩略图 | `Dashboard.thumbnailUrl` 仅存储字段，无生成逻辑（全工程无 Playwright/截图代码） | Superset Playwright 自动截图 | ⚠️ 字段占位 |

### 21.3 完全缺失的 Superset 能力

| # | 能力 | Superset 6.1 行为 | SBAI 现状 | 建议批次 |
|---|------|-------------------|-----------|----------|
| 1 | **行级安全 RLS** | `row_level_security_filters`：Regular/Base 过滤器，按角色/用户注入 WHERE，支持 Jinja `current_username()` | ❌ 全工程无 row-level 概念（列级有、行级无） | **P3-A** |
| 2 | **指标告警** | metric alert：SQL 指标 + 阈值/比较 + Slack/邮件重试 | ❌ 无阈值告警（通知/调度基建已具备，缺"指标+阈值+评估"一环） | **P3-A** |
| 3 | 查询结果缓存 + 预热 | Redis 结果缓存、每图表 cache timeout、Celery 预热任务 | ❌ 无缓存 | P3-C |
| 4 | Jinja/SQL 模板 | dataset/viz SQL 支持 `{{ }}`、`filter_values()` | ❌ 无模板引擎 | P3-D（注入风险高，谨慎） |
| 5 | 仪表盘/图表截图报告 | Alerts&Reports 定时截图邮件 | ❌ 报表为硬编码 SQL 表格导出（PDF/Word/PPT 真实但数据源假） | P3-B |
| 6 | 异步查询执行 | Celery worker + 查询进度 | ❌ 全同步（`maxRows`+timeout 兜底） | P3-D |
| 7 | 仪表盘导出 PDF/PNG、XLSX | headless browser 导出 | ❌ 仅看板 JSON 导出；SqlLab 有 CSV | P3-B/D |
| 8 | 数据库 impersonation / SSH 隧道 | proxy user、SSH tunnel | ❌ 无 | P3-D |
| 9 | 仪表盘/图表 RBAC | 资源级 ACL（角色可访问哪些看板/数据集） | 🔧 `auth.Permission` 表有 `resourceType/resourceAction` 字段，但**未发现 dashboard/chart 资源级 ACL 接线**；看板仅 `share_status` 布尔 | P3-A |
| 10 | 导入/导出（YAML/ZIP） | dashboard+dataset 打包迁移 | ❌ 仅看板 JSON 单导 | P3-D |
| 11 | 缓存预热 / force refresh | warm_up cache、强制刷新按钮 | ❌ 无（自动刷新已有，走实时查询） | P3-C |

### 21.4 P3 建议排序（按价值/风险/依赖）

| 批次 | 内容 | 依据 |
|------|------|------|
| **P3-A 安全合规**（信创刚需，先做） | ① 审计埋点（登录/查询/看板访问/导出，AOP 统一拦截写入 `AuditService.insert`）；② 行级安全 RLS（规则=数据源+表+角色+条件表达式，接入 `ChartSqlBuilder`/`DataSourceService`/`CubeSqlBuilder` 三条查询链路）；③ 嵌入令牌升级 HMAC 签名 JWT（过期、dashboardId 校验、可选 RLS 参数）；④ 看板/图表资源级 ACL（利用现有 Permission 表） | 审计与 RLS 是等保/审计硬要求；嵌入令牌当前可伪造属安全漏洞 |
| **P3-B 可信报表/告警** | ⑤ 报表数据源泛化（reportType=dataset/sql，真实数据导出）；⑥ 指标阈值告警（复用 SchedulerTick + Notification 渠道）；⑦ 看板/图表定时截图（内网无 Playwright 时先做数据附件邮件，逐步补截图） | 现有报表中心数据源是硬编码 `t_user`，属"宣称-实现"落差最大的项 |
| **P3-C 性能** | ⑧ Redis 结果缓存（`RedisService` 已就绪：key=SQL hash+数据源，TTL 按图表配置）；⑨ 缓存预热接入 SchedulerTick | 全同步查询 + 无缓存，看板多图并发时数据库压力大 |
| **P3-D 对齐项**（工程量大/风险高，后排） | ⑩ Jinja 模板（白名单函数+转义）；⑪ 异步查询；⑫ 缩略图/导出；⑬ impersonation/SSH；⑭ 导入导出包 | 属 Superset 深水区，收益依赖前几批 |

---

## 22. P3-A 实施进展（本轮已落地：安全合规）

### 22.1 审计埋点（关闭 21.2"审计空壳"）

| 项 | 实现 | 位置 |
|----|------|------|
| 写入器 | `AuditRecorder`：补齐 userId/username/IP（含 X-Forwarded-For）/UA/耗时/状态，**任何异常只记 warn 不影响业务** | `monitor/support/AuditRecorder.java` |
| 拦截 | `AuditInterceptor`（Spring MVC HandlerInterceptor，零新增依赖）+ `AuditWebConfig` 按路径注册 | `monitor/support/` |
| 覆盖端点 | 登录/登出/注册/刷新、LDAP 登录、OAuth 回调、数据源查询/连接测试、图表取数/筛选候选值、看板访问（recordView）、报表导出 | `AuditWebConfig.addInterceptors` |
| 动作识别 | `LOGIN/LOGOUT/REGISTER/TOKEN_REFRESH/LDAP_LOGIN/OAUTH_LOGIN/DASHBOARD_VIEW/CHART_DATA_QUERY/FILTER_VALUES_QUERY/DATA_QUERY/CONNECTION_TEST/REPORT_EXPORT` | `AuditInterceptor.actionOf` |
| 成败口径 | HTTP 状态 + 异常判定（业务码级失败暂不区分，已记为后续可扩展点） | `afterCompletion` |

### 22.2 行级安全 RLS（关闭 21.3 #1）

| 项 | 实现 | 位置 |
|----|------|------|
| 规则模型 | 数据源 + 表 + 角色/用户 + 过滤表达式（角色与用户同时为空 = 基础过滤器，全员生效） | `governance/entity/RowLevelRule.java`，表 `t_row_level_rule`（mysql/h2 schema + `migration_013_row_level.sql`） |
| 注入防护 | 表达式按 `AND` 拆分后逐条件过 `SqlTokens.filter` 白名单（`=`/`!=`/`>`/`<`/`>=`/`<=`/`LIKE`/`IN`/`IS NULL`），保存时即归一化，拒绝子查询/注入 | `RowLevelSecurityService.validate/normalizeExpression` |
| 生效链路 | ① 图表：`ChartService.getData` → `conditionsFor(ds, table)` → `ChartSqlBuilder.compile(..., rowFilters)` 以 `AND (条件)` 并入 WHERE；② OLAP Cube：`OlapService.query → CubeSqlBuilder.build(..., rowFilters)` 同机制 | 与 Superset 一致：RLS 作用于数据集/图表，SQL Lab 裸 SQL 不注入（跟随数据库权限） |
| 豁免 | `ROLE_ADMIN` 豁免（与列级权限口径一致）；评估失败按"拒绝查询"处理（fail-closed） | `RowLevelSecurityService` / `ChartService.rowFiltersFor` |
| 管理 API | `GET/POST/PUT/DELETE /api/v1/governance/row-level` | `RowLevelRuleController` |
| 管理 UI | 治理 → 安全 新增"行级安全（RLS）"面板（表格 + 新建/编辑/删除/启停弹窗） | `governance/Security.vue`、`api/governance.js` |

### 22.3 嵌入令牌 JWT 化（关闭 21.2"令牌可伪造"）

| 项 | 之前（空壳） | 现在 |
|----|--------------|------|
| 令牌 | `"token-"+id+时间戳`（可伪造） | `v1.<payload>.<HMAC-SHA256>`，payload 含 `dashboardId/userId/permissions/appId/iat/exp/jti` |
| 校验 | 仅查前缀 | 常量时间签名比对 + 过期校验 + **dashboardId 绑定校验** |
| 密钥 | 无 | 优先 `t_embed_app.app_secret`（按应用隔离），未建应用回落全局 `embed.secret` |
| 应用存储 | 内存 Map（重启丢失） | 落库 `EmbedAppDao`（insert 改 KeyHolder 返回 id；create 自动生成 appKey/appSecret） |
| API 兼容 | `/embed/token`、`/embed/validate` 保留，`validate` 新增可选 `dashboardId` 绑定校验，`token` 支持传 `appId` | `EmbedController` |

### 22.4 看板资源级 ACL（关闭 21.3 #9）

| 项 | 实现 | 位置 |
|----|------|------|
| 模型 | `t_visual_dashboard_acl`：dashboardId × (roleCode 或 userId) × VIEW/EDIT | `visual/entity/DashboardAcl.java` + `migration_014_dashboard_acl.sql` |
| 判定 | 查看 = 管理员 / 创建者 / share_status=1 公开 / ACL VIEW 或 EDIT；编辑（更新/删除/发布/克隆/图表挂接）= 管理员 / 创建者 / ACL EDIT | `visual/service/DashboardAccessService.java` |
| 接线 | `DashboardController`：`get/charts`（VIEW）、`update/delete/publish/clone/linkCharts/unlinkChart`（EDIT） | 拒绝统一抛 `SecurityException` → `GlobalExceptionHandler` 新增 403 |
| 未覆盖 | ① `/dashboards/{id}/view`（recordView）暂不做 ACL，避免破坏公开链接/嵌入链路（待与嵌入 guest token 打通后收紧）；② 列表接口不过滤（Superset 同样在详情层做 ACL）；③ ACL 管理 UI 后续补 | 已记 22.6 |

### 22.5 测试结果（本轮执行）

```text
后端：mvn -Djava.version=17 "-Dtest=RowLevelSecurityServiceTest,EmbedTokenServiceTest,DashboardAccessServiceTest,
      AuditInterceptorTest,ChartSqlBuilderTest,ChartServiceTest,DashboardServiceTest,DataSourceServiceTest,
      JdbcUrlBuilderTest,SqlGuardTest" test
      Tests run: 83, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 18 用例：
        RowLevelSecurityServiceTest 5（角色匹配/不匹配/基础过滤器/管理员豁免/注入拒绝）
        EmbedTokenServiceTest 5（签名验签/防篡改/看板绑定/过期/停用拒绝）
        DashboardAccessServiceTest 4（创建者/分享/ACL 区分 VIEW·EDIT/管理员）
        AuditInterceptorTest 4（访问审计/失败审计/URI 解析/跳过条件）
        ChartSqlBuilderTest +1（RLS 条件以 AND (…) 并入 WHERE）
前端：npm.cmd run test → 10 files / 72 tests passed；npm.cmd run build 成功（Security.vue 编译通过）
```

### 22.6 P3-A 遗留（转后续批次）

- 嵌入链路与看板 ACL 联动：嵌入 token 校验通过后按 token claims 视作临时身份访问 `/dashboards/{id}/view`（需 EmbedController 颁发的 token 传给前端 runtime）。
- 看板 ACL 管理 UI（后端 API 已就绪）。
- 审计的业务码级失败区分（拦截器读响应体）与更多敏感端点（数据源增删、用户管理）。

---

## 23. P3-B 实施进展（本轮已落地：可信报表/告警）

### 23.1 报表数据源泛化（关闭 21.2"报表硬编码 t_user"）

| 能力 | 实现 | 位置 |
|------|------|------|
| SQL 模式 | `templateConfigJson.sql`：自定义只读 SQL，保存与执行均过 `SqlGuard`（拒绝 INSERT/UPDATE/DDL） | `ReportService.buildQuerySql/validateSourceConfig` |
| 表模式 | `templateConfigJson.table` + 可选 `columns/where/orderBy`：标识符走 `SqlTokens.identifier`、条件走 `SqlTokens.filter` 白名单，保存时即校验 | 同上 |
| 兼容 | 未配置时回退旧 `summary/chart/tabular` 演示类型；`templateConfigJson` 里 Editor 的页面配置（pageSize/边距等）与数据源键合并互不覆盖 | 前端 `reports/List.vue saveSource` 合并策略 |
| Excel 导出 | 新增 `xlsx` 格式（POI，真实数据按列写入），`ReportController` 补 Content-Type 与文件名 | `ReportService.exportExcel` |
| 管理 UI | 报表列表新增"数据源配置"弹窗（模式切换 + SQL/表字段 + Excel 下载按钮） | `reports/List.vue` |

### 23.2 指标阈值告警（关闭 21.3 #2）

| 能力 | 实现 | 位置 |
|------|------|------|
| 规则模型 | 数据源 + 只读指标 SQL（单行单列数值）+ 运算符（`=/!=/ >/< >=/<=` 白名单）+ 阈值 + cron + **静默窗口**（默认 60 分钟防轰炸）+ 订阅人/渠道 | 表 `t_metric_alert_rule`（h2/mysql schema + `migration_015_metric_alert.sql`） |
| 评估 | `MetricAlertService.evaluate`：SQL 过 `SqlGuard` 只读校验 → 取值（非数值 → ERROR）→ 比较 → 越界时落 `t_metric_alert_log` 并按 `IN_APP/EMAIL/IM` 通知订阅人（`NotificationService`，单订阅失败不串播） | `metric/service/MetricAlertService.java` |
| 调度 | `SchedulerTick.tickAlerts`：每分钟扫描启用规则的 cron（`CronSupport.isDue`），到期自动评估 | `scheduler/SchedulerTick.java` |
| 手动触发 | `POST /api/v1/metrics/alerts/{id}/evaluate`（前端"立即检测"按钮）+ `GET /{id}/logs` 历史 | `MetricAlertController` |
| 管理 UI | 指标中心新增"指标阈值告警"面板：规则表（最近状态/最近值）+ 新建/编辑/删除 + 立即检测 + 告警历史弹窗 | `metrics/Index.vue`、`api/metrics.js` |
| 失败处理 | SQL 失败/取值失败 → `last_status=ERROR` + ERROR 日志（不通知，不中断调度） | `evaluate` catch 分支 |

### 23.3 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 234, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 11 用例：
        MetricAlertServiceTest 6（越界触发+通知/未越界/静默窗口防重复/校验拒绝/非数值 ERROR/运算符语义）
        ReportSourceSqlTest 5（table 模式拼 SQL/sql 模式直传/旧类型兼容/SqlGuard 拒绝/标识符与条件注入拒绝）
前端：npm.cmd run test → 10 files / 72 tests passed；npm.cmd run build 成功
```

### 23.4 P3-B 遗留（转后续批次）

- 报表截图附件（Superset Alerts&Reports 的截图邮件）：需 headless browser（Playwright）或服务端渲染，内网环境限制下建议先做"数据附件邮件"（xlsx 随通知发送）。
- 告警去重键升级：当前静默窗口按规则整体，可细化到"条件+维度"组合。
- 报表订阅与告警通知的渠道级配置完善（IM 群机器人 vs 个人通知）。

---

## 24. P3-C 实施进展（本轮已落地：性能缓存）

### 24.1 查询结果缓存（关闭 21.2"Redis 零接线"）

| 能力 | 实现 | 位置 |
|------|------|------|
| 缓存层 | `QueryResultCache`：Redis 存储（`sbai:qcache:v1:<sha256>`），JSON 序列化 `QueryResult`，TTL 可配 | `datasource/cache/QueryResultCache.java` |
| **安全分键** | 键 = sha256(数据源 \| maxRows \| SQL \| **userId \| 角色集合**)；写入发生在**列级权限应用之后**，不同用户/角色互不命中；RLS 因按用户拼 SQL 自然分键 | 缓存键含身份；`DataSourceService.query` 接线 |
| 接线范围 | `DataSourceService.query` 单点覆盖全部查询链路（SQL Lab/图表/OLAP Cube/报表/筛选候选值）；`cacheable=false` 强制回源（为前端"强制刷新"预留），`allowDml=true` 不缓存 | `datasource/service/DataSourceService.java` |
| 容错降级 | Redis 不可用/序列化失败一律视为未命中，绝不影响查询主链路 | get/put 全 catch |
| 默认关闭 | `query.cache.enabled=false`（TTL 300s），配置显式开启；权限/RLS 变更在 TTL 内生效 | `application.yml`（env 覆盖 `QUERY_CACHE_*`） |
| 管理 | `GET /api/v1/monitor/cache/status`；`POST /monitor/cache/flush`（**仅 ROLE_ADMIN**，403 拒绝） | `monitor/controller/CacheController.java` + `RedisService.keys` |

### 24.2 缓存预热（关闭 21.3 #11"预热缺失"）

| 能力 | 实现 | 位置 |
|------|------|------|
| 预热任务 | `ChartCacheWarmService.warmAll`：从全部看板布局提取去重 chartId → 按默认数据集配置逐个 `chartService.getData(chartId, null)` 写缓存（单图失败计入 failed 不中断） | `visual/service/ChartCacheWarmService.java` |
| 调度 | `SchedulerTick.tickCacheWarm`：`@Scheduled(cron = "${query.cache.warm-cron:0 0 4 * * *}")`（6 段含秒，默认每天 04:00） | `scheduler/SchedulerTick.java` |
| 跳过条件 | 缓存未开启时直接返回 `enabled=false`，不触发任何取数 | `warmAll` 首行判定 |

### 24.3 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 247, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 13 用例：
        QueryResultCacheTest 6（往返序列化/用户与角色隔离/SQL·maxRows 分键/禁用跳过/Redis 异常降级/flush 仅清前缀）
        DataSourceCacheTest 3（二次命中/强制回源不读写/不同 SQL 分键）
        ChartCacheWarmServiceTest 4（开启预热/未开启跳过/失败不中断/chartId 去重提取）
```

### 24.4 P3-C 说明与遗留

- 缓存键含用户身份是刻意设计（比 Superset 的匿名键更严格）：同 SQL 不同用户各自缓存，防止列级权限/RLS 差异导致数据泄漏；代价是共享命中率略低，TTL 期间按用户各自命中。
- 预热按"看板默认配置"执行（无 URL 筛选），用户带筛选的查询首访仍会回源。
- 遗留：按数据集粒度的缓存失效（数据集保存时主动 flush 对应前缀）、Redis 集群大 key 监控、前端"强制刷新"按钮消费 `cacheable=false` 通道。

---

## 25. P3-D 实施进展（本轮已落地三项 + 两项说明后遗留）

### 25.1 SQL 模板（零依赖 Jinja 风格安全子集，对齐 Superset Jinja 模板）

| 能力 | 实现 | 位置 |
|------|------|------|
| 模板引擎 | 仅支持 `{{ 变量 }}` 表达式；**变量白名单**：`today / yesterday / week_start / month_start / current_user_id / current_username / current_roles`；`{% %}` 控制块一律拒绝（模板不可执行逻辑） | `common/sql/SqlTemplate.java` |
| 注入防线 | 数值原样；其余一律作为带引号字符串字面量输出并转义单引号（模板自带引号 `'{{ x }}'` 亦可正确还原），变量值无法逃逸出字面量 | `toSqlLiteral` + 引号感知正则 |
| 生效位置 | ① 报表 SQL 模式：保存与执行双重校验（静态白名单 → 渲染 → SqlGuard）；② 告警指标 SQL 同机制 | `ReportService`、`MetricAlertService` |
| 上下文 | `currentUserContext`：日期取本地日期；用户取 Spring Security 上下文（未认证退化 anonymous） | — |

### 25.2 异步查询（对齐 Superset SQL Lab async 的轻量实现）

| 能力 | 实现 | 位置 |
|------|------|------|
| 提交/轮询 | `POST /api/v1/datasources/query/async` → `{jobId,status=RUNNING}`；`GET /query/async/{id}` → DONE(含 QueryResult) / ERROR(含信息) | `datasource/service/AsyncQueryService.java` + `DataSourceController` |
| 执行 | 固定 4 线程守护池；SQL 提交即快速校验（SqlGuard）；结果保留 60 分钟，过期惰性清理 | — |
| 权限 | 任务按提交者 userId 隔离；仅本人或 ROLE_ADMIN 可查看结果（防横向越权读数据） | `canAccess` |
| 审计 | 异步提交与查询端点纳入审计拦截 | `AuditWebConfig` |

### 25.3 看板导入导出包（对齐 Superset dashboard export/import）

| 能力 | 实现 | 位置 |
|------|------|------|
| 导出 | `GET /api/v1/dashboards/{id}/export`：`{version, dashboard, charts[]}`（实体转 Map，JSR310 时间序列化），需 VIEW 权限 | `DashboardService.exportBundle` |
| 导入 | `POST /dashboards/import`：先按包内图表定义新建 Chart → 重映射布局 chartId → 建新看板（名称可加后缀）并重建链接；`created_by` 取当前用户 | `DashboardService.importBundle` |
| 权限 | 导入产生的新看板归属导入者；导出挂 ACL assertCanView | `DashboardController` |

### 25.4 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 261, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 14 用例：
        SqlTemplateTest 6（变量渲染/未知变量拒绝/控制块拒绝/单引号转义防注入/缺值与纯 SQL/上下文完备性）
        ReportSourceSqlTest +2（模板渲染后再过只读校验/保存拒绝非法变量与控制块）
        AsyncQueryServiceTest 4（提交轮询/错误保留信息/任务按用户隔离·管理员可见/提交快速失败）
        DashboardBundleTest 2（导出导入重映射/坏包拒绝）
```

### 25.5 P3-D 剩余（需外部基建，明确遗留）

| 项 | 原因 | 建议路径 |
|----|------|----------|
| 缩略图自动生成 / 仪表盘导出 PDF·PNG | 需 headless browser（Playwright/Chromium），当前内网无该依赖 | 部署 Playwright sidecar 后接入 Alerts&Reports 截图链路 |
| 数据库 impersonation / SSH 隧道 | 需要 DBA 配置 proxy user 与 SSH 基建 | 按 Superset `impersonate_user` + SSH Tunnel 模型补 `JdbcUrlBuilder` |
| SQL 模板 `{% %}` 控制块 | 有意不支持（可执行逻辑=注入面），如需再评估 Pebble/Jinjava 并过 SCA | — |

---

## 26. P0 安全收口实施进展（2026-12-12 已落地：接口级 RBAC + 凭据加密）

> 对应第 13 节细节差距 #25（接口级鉴权）、#27（凭据明文）、第 8 节 8.1/3.6 与《全量功能矩阵》V2.1。

### 26.1 接口级 RBAC（关闭 #25"任意登录用户可调用户/租户/许可/数据源接口"）

| 项 | 实现 | 位置 |
|----|------|------|
| 方法级注解 | `@PreAuthorize("hasRole('ADMIN')")`（`@EnableMethodSecurity` 原已开启）覆盖：用户管理（list/create/import/update/角色 CRUD）、租户、租户用量、许可、系统配置、审计日志（查看/导出）、嵌入应用管理（apps CRUD/code/snippet，token 签发校验除外）、AI 模型管理、缓存 status/flush、数据源变更（create/update/delete/test） | 各 Controller；回归测试 `auth/SecurityAnnotationTest`（按方法名逐个断言，注解被移除即失败） |
| 查询类保持登录可用 | 数据源 list/get/query/元数据浏览、`/users/me`、`/users/roles`、嵌入 token 签发/校验不强制 ADMIN | `DataSourceController`、`UserController`、`EmbedController` |
| 登录返回角色/权限 | `login` 返回 `{token, refreshToken, userId, username, displayName, roles, permissions, user}`，对齐前端 `stores/auth.js` 读取契约（原 store 读 `roles/permissions` 恒 undefined）；permissions 当前以角色编码承载，细粒度权限（t_role_permission）接入后替换 | `AuthService.buildAuthPayload` |
| 刷新不降权 | `refreshToken` 从数据库重取当前角色重签（原硬编码 `ROLE_USER` 导致管理员刷新后掉权）；用户被禁用/删除后拒绝刷新 | `AuthService.refreshToken` |
| 登录状态校验 | deleted=1 或 status≠1 的用户拒绝登录 | `AuthService.isDisabled` |
| 403 统一出口 | `AccessDeniedException` → 403 `{"code":403,"msg":"无权限执行该操作"}` | `GlobalExceptionHandler` |

### 26.2 连接凭据加密（关闭 #27"数据源密码明文入库"）

| 项 | 实现 | 位置 |
|----|------|------|
| 加密器 | AES-256-GCM；密文 `enc:v1:<b64(iv)>:<b64(ct+tag)>`；敏感字段清单与前端 `config/datasource-types.js` 对齐（password/secretKey/apiKey/…/developerToken 共 14 个）；已是密文/掩码/空值幂等跳过 | `datasource/support/CredentialCipher.java` |
| 密钥注入 | {env:SBAI_DS_CRYPTO_KEY}：32 字节 base64 原文直接用，或任意口令 SHA-256 派生；未配置时透传模式（明文存储，仅限开发，启动告警）；换钥后旧密文解密显式报错，绝不静默带错凭据连接 | `application.yml sbai.datasource.crypto-key` |
| 保存加密 | create/update 落库前加密；**掩码哨兵保真**：前端编辑回传 `******` 的敏感字段保留库里原值（密文），避免"改个名字把密码改成 ******" | `DataSourceService.create/update/preserveMaskedSecrets` |
| 用时解密 | 构建连接池前解密（`parseConfig`）；解密失败抛 `IllegalStateException`（明确提示检查密钥） | `DataSourceService.parseConfig` |
| 出参掩码 | list/get/create/update 响应返回副本并掩码 ******（不改变 DAO 实体，掩码与是否配置密钥无关——明文模式同样防泄露） | `DataSourceService.maskedCopy` |
| 存量迁移 | 启动后（DemoDataSeeder @Order(1) 之后 @Order(2)）扫描 `t_connector_datasource` 批量加密仍是明文的敏感字段；幂等可重复执行；未配置密钥时跳过 | `datasource/support/CredentialMigrationRunner.java` |

### 26.3 安全设计决策

| 决策 | 理由 |
|------|------|
| 密钥一律 env 注入、无硬编码；未配置则明文+告警而非随机临时密钥 | 团队规范（密钥 {env:VAR}）；临时密钥重启即失解密能力，比明文更危险 |
| 掩码与加密解耦：未配置密钥也掩码 | 明文开发模式下接口出参同样不应泄露凭据 |
| 掩码作用于响应副本 | DAO 实体可能被后续调用方（如 ChartService 取 typeCode）继续使用，变更共享对象有隐患 |
| 篡改/换钥解密失败显式报错 | 宁可拒绝连接不可静默用错凭据（与 RLS fail-closed 同口径） |
| 嵌入 token 签发/校验不强制 ADMIN | 嵌入 SDK 场景由应用侧持有 appKey，保持现有调用链 |
| RBAC 用反射回归测试固化 | 防止后续重构悄悄移除注解（"全仓 0 个 @PreAuthorize"的复发防线） |

### 26.4 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 282, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 21 用例：
        CredentialCipherTest 9（透传/口令派生往返/base64 密钥/幂等/换钥失败/篡改失败/掩码/非 JSON/非敏感字段不加密）
        DataSourceCredentialTest 5（创建加密+掩码/查询解密链路（H2 真实密码校验）/详情掩码/哨兵保真/新密码加密）
        SecurityAnnotationTest 5（用户/系统域/数据源变更/嵌入应用/缓存 的注解覆盖）
        AuthServiceTest +2（登录契约字段/管理员刷新不掉权+禁用用户拒绝）
```

### 26.5 遗留（P0 安全后续）

- ~~登录防爆破/锁定~~（已于 2026-12-12 第二批落地，见第 27 节）。
- ~~数据库/数据集级访问控制~~（同上）。
- ~~开放注册治理~~（同上）。
- 生产部署清单：`JWT_SECRET`、`SBAI_DS_CRYPTO_KEY` 必须注入；首次开启加密后执行一次存量迁移（自动）；建议 `SBAI_REGISTRATION_MODE` 设为 `invite-code` 或 `closed`。

---

## 27. P0 安全收口·第二批实施进展（2026-12-12 已落地：防爆破/数据源 ACL/注册治理）

> 对应第 13 节细节差距 #25 残余（数据库级访问）、第 8 节 8.4/8.9 与《全量功能矩阵》V2.2。

### 27.1 登录防爆破/锁定（接线 t_user 既有字段）

| 项 | 实现 | 位置 |
|----|------|------|
| 失败计数 | 密码错误时 `login_fail_count` +1（UserDao.updateLoginFailCount） | `AuthService.handleLoginFailure` |
| 锁定 | 达到阈值（默认 5，`LOGIN_MAX_FAIL_ATTEMPTS`）写 `locked_until`（默认 15 分钟，`LOGIN_LOCK_MINUTES`）；锁定窗口内即使密码正确也拒绝 | `migration_016_login_lock.sql` + 4 个 schema 同步 + `User.lockedUntil` |
| 成功重置 | 登录成功清零计数、解除锁定、记录 `last_login_at` | `UserDao.recordLoginSuccess` |
| 其他校验 | 密码过期（`pwd_expire_at` 已过 → 拒绝并提示重置）；账号禁用/删除拒绝；登录失败统一"用户名或密码错误"（防账号枚举） | `AuthService.login` |
| 提示文案 | 锁定后返回"账号已锁定，请稍后再试或联系管理员解锁"/"失败次数过多，账号已锁定 N 分钟"（401 透出消息） | `GlobalExceptionHandler` AuthenticationException → 401 |

### 27.2 数据库/数据源级访问控制（对齐 Superset database-level access）

| 项 | 实现 | 位置 |
|----|------|------|
| 模型 | `t_datasource_acl`：数据源 × (role_code 或 user_id)；**限制模式**——数据源配置规则后仅命中用户/角色（及管理员、创建者）可查询，未配置规则默认开放（开箱可用，规则即收紧） | `migration_017_datasource_acl.sql` + 4 个 schema + `DataSourceAcl`/`DataSourceAclDao` |
| 判定 | 管理员 → 创建者（username == created_by）→ 无规则开放 → 规则命中（角色 ∈ SecurityContext authorities 或 user_id 匹配）；拒绝抛 `SecurityException` → 403 | `datasource/service/DataSourceAccessService.java` |
| 生效链路 | `DataSourceService.query` 在**缓存命中判断之前**校验（杜绝越权读缓存）；`list()` 过滤不可见数据源；图表/OLAP/SQL Lab/报表/异步查询全部经 `query` 单点覆盖 | `DataSourceService` |
| 管理 API | `GET/POST /datasources/{id}/acl`、`DELETE /datasources/{id}/acl/{aclId}`（仅 ADMIN） | `DataSourceController` |
| 异步修正 | **顺手修复**：异步查询工作线程原无 SecurityContext，导致 ACL/RLS/列级权限在线程内失效；现捕获提交者身份传递到工作线程并在完成后清理 | `AsyncQueryService.submit` |
| 遗留 | ACL 管理 UI（后端 API 已就绪，与看板 ACL UI 同批后补） | — |

### 27.3 开放注册治理

| 模式 | 行为 | 配置 |
|------|------|------|
| `open`（默认，兼容演示） | 开放注册 | `SBAI_REGISTRATION_MODE=open` |
| `invite-code` | 注册须携带有效邀请码（`SBAI_REGISTRATION_INVITE_CODE`），错误/缺失拒绝 | 生产推荐 |
| `closed` | 注册一律拒绝，仅管理员建号 | 强管控 |
| 默认角色 | 注册成功即赋予默认角色（默认 `ROLE_USER`，`SBAI_REGISTRATION_DEFAULT_ROLE`），保证 token 携带角色 | `UserDao.assignDefaultRole`（INSERT...SELECT，角色不存在静默跳过） |
| 其他 | 用户名/密码非空校验；注册接口改收 Map（支持 `inviteCode` 字段）；生产建议设 `invite-code` 或 `closed` | `AuthController.register` |

### 27.4 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 299, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 17 用例：
        AuthServiceTest +6（邀请码缺失/错误拒绝与正确通过/closed 拒绝/锁定触发/锁定窗口拒绝/
                            成功清零/密码过期拒绝；原登录失败用例改为防账号枚举口径）
        DataSourceAccessServiceTest 7（无规则开放/角色命中/用户命中/未命中 403/管理员与创建者豁免/
                                       列表过滤/匿名 fail-closed）
        DataSourceAccessControlTest 4（未命中拒绝且不读缓存/命中与管理员放行/无规则放行/
                                       缓存不跨用户共享）
```

### 27.5 P0 安全清单收口状态

| 项 | 状态 |
|----|------|
| 接口级 RBAC | ✅（第一批） |
| 连接凭据加密 | ✅（第一批） |
| 登录防爆破/锁定 | ✅（本批） |
| 数据库/数据源级访问控制 | ✅（本批；数据集（表/列）粒度仍属 RLS+列权限范畴） |
| 开放注册治理 | ✅（本批，默认 open，生产建议收紧） |
| ACL 管理 UI | 🔧 后端就绪，UI 后补 |

---

## 28. 安全收口·第三批实施进展（2026-12-12 已落地：SSO 授权打通 / License 强制 / ACL 管理 UI）

### 28.1 SSO 与后端授权打通（关闭 8.5"认证 ≠ 授权"）

| 项 | 实现 | 位置 |
|----|------|------|
| 载荷同构 | LDAP/OAuth 登录返回与本地登录完全一致的认证载荷（token/refreshToken/userId/username/displayName/roles/permissions/user），前端登录态/权限菜单可直接消费 | `SsoService.buildSsoAuthPayload` |
| 自动开通即授权 | SSO 首次登录自动开通的本地用户赋予默认角色 ROLE_USER（对齐注册治理），token 携带角色进入授权体系 | `provisionLocalUser` → `userDao.assignDefaultRole` |
| 禁用拦截 | 已禁用/删除的账号经 SSO 登录（LDAP/OAuth）一律拒绝 | `SsoService.isDisabled` |

### 28.2 License 强制拦截（商业双轨，关闭 8.11"有表无强制"）

| 项 | 实现 | 位置 |
|----|------|------|
| 签名授权密钥 | `v1.<payload>.<HMAC-SHA256>`（payload: edition/issuedTo/expiry；密钥 {env:SBAI_LICENSE_SECRET}，32B base64 或口令 SHA-256 派生；常量时间比对） | `system/service/LicenseKeyCodec.java` |
| 校验规则 | 无授权记录 → community（放行）；过期 → 失效；带 license_key 且签名不匹配/被篡改 → 失效；无密钥的既有记录 → 人工登记按有效期判定（兼容升级） | `LicenseService.validate` |
| 强制拦截 | {env:SBAI_LICENSE_ENFORCE}（默认关闭，开发/演示兼容）：开启后授权无效拒绝业务 API（403 + 明确原因），白名单：认证 /license 管理 /health | `system/support/LicenseEnforcementFilter.java`（SecurityConfig addFilterAfter JwtAuthFilter） |
| 导入入口 | `POST /api/v1/license`（ADMIN）：校验签名成功后覆盖授权记录，失败 400 | `LicenseController` |
| Schema | `t_license` 增加 `license_key`（migration_018 + full_schema 同步） | — |

### 28.3 ACL 管理界面（看板 + 数据源，关闭"后端就绪 UI 后补"）

| 项 | 实现 | 位置 |
|----|------|------|
| 看板 ACL 管理 API | `GET/POST /dashboards/{id}/acl`、`DELETE /{id}/acl/{aclId}`（仅 ADMIN；effect 限 VIEW/EDIT） | `DashboardController` |
| 通用弹窗组件 | `AclDialog.vue`：规则表格 + 新增（角色下拉/用户 ID/权限）+ 删除；看板模式带 effect，数据源模式无 | `components/admin/AclDialog.vue` |
| 看板入口 | 看板卡片悬浮操作新增"访问规则（仅管理员可见）" | `views/visualize/List.vue` |
| 数据源入口 | 数据源行操作新增"访问规则（仅管理员可见）" | `views/datasource/List.vue` |
| 看板导出/导入接线 | 卡片"导出迁移包"（下载 JSON）+ 顶部"Import"真实导入（解析 JSON → POST import → 刷新） | 同上 |
| 注解回归 | SecurityAnnotationTest 新增看板 ACL/License 导入用例 | `auth/SecurityAnnotationTest` |

### 28.4 测试结果（本批执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 308, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 9 用例：LicenseKeyCodecTest 5（往返/篡改/密钥不匹配/格式非法/永久授权）
                  LicenseServiceTest +4（签名通过/签名失败失效/导入成功/导入拒绝不落库）
前端：npm.cmd run test → 10 files / 72 tests passed；npm.cmd run build 成功
```

### 28.5 收口状态更新

| 项 | 状态 |
|----|------|
| SSO 与授权打通 | ✅ |
| License 强制拦截 | ✅（开关默认关闭，生产开启） |
| 看板/数据源 ACL 管理 UI | ✅ |
| 看板导出/导入前端 | ✅ |
| 多租户请求级隔离 | 📋 下一批（涉及 t_user/主业务表 tenant_id 迁移） |
| 审计业务码级失败区分 / 审计扩面 | 🔧 保留 |
| 缩略图/看板截图导出 | 📋 需 headless browser（外部基建） |

---

## 29. 生产成熟·第一批实施进展（2026-12-12 已落地，参照 Superset 6.1 成熟度基线）

### 29.1 多租户请求级隔离（关闭"租户只有台账"）

| 项 | 实现 | 位置 |
|----|------|------|
| 模型 | `t_user` + 核心资产（数据源/看板/图表/报表）挂载 `tenant_id`；存量归默认租户 1（migration_019 + 4 个 schema 同步）；NULL 视为默认租户（兼容升级） | `migration_019_tenant_isolation.sql` |
| 创建归属 | 数据源/看板/图表/报表创建时自动带上创建者租户（含看板导入包） | `TenantIsolationService.currentTenantId` 注入 4 个服务 create/import |
| 列表过滤 | 非管理员仅见本租户资产；管理员跨租户可见 | `DataSourceService/DashboardService/ChartService/ReportService.list` |
| 跨租户访问拒绝 | `DataSourceAccessService.canQuery` 增加租户校验（fail-closed）——数据查询链路（图表/OLAP/SQL Lab/报表）全覆盖 | 同左 |
| 用户归属 | 注册/SSO 自动开通用户归默认租户；UserDao.insert 带 tenant_id | `UserDao` |

### 29.2 虚拟数据集语义层（对齐 Superset Virtual Dataset，分析内核最大缺口）

| 项 | 实现 | 位置 |
|----|------|------|
| 数据集一等公民 | `t_visual_dataset`：name/datasource_id/sql_text/columns_json（列元数据 + 计算列）/tenant_id（migration_020 + schema） | `VisualDataset`/`VisualDatasetDao` |
| CRUD API | `/api/v1/datasets`（列表/详情/创建/更新/删除；租户过滤；SQL 保存时 SqlGuard 只读校验） | `DatasetService`/`DatasetController` |
| 子查询建图 | 图表 datasetConfigJson 携带 `datasetId` → `ChartSqlBuilder` 以 `FROM (<sql>) sbai_ds` 包装（尾分号剥离）；图表数据源须与数据集一致；执行前二次 SqlGuard 校验 | `ChartService.applyVirtualDataset` + `ChartSqlBuilder` |
| 计算列 | columns_json.computed = [{name, expression}]；表达式白名单（标识符/函数/算术/字面量，禁分号/注释/DML/DDL） | `SqlTokens.expression`（DatasetService 保存校验） |
| 预览不落库 | `POST /charts/preview`：数据集配置直接取数返回，不创建/更新图表资产（对齐 Superset ad-hoc Explore） | `ChartService.previewDataset` |
| 隔离一致性 | 预览/取数均经 `DataSourceService.query` → ACL/RLS/列权限/租户/缓存全链路生效 | 同链路 |

### 29.3 SQL Lab 服务端化 + 结果导出（关闭 localStorage 短板）

| 项 | 实现 | 位置 |
|----|------|------|
| 查询历史 | `t_sql_history`（user/datasource/sql/status/duration/rows）；`GET /sqllab/history`（本人；管理员全量）+ `POST /sqllab/history`（前端执行时记录，含成功/失败）；服务端失败回落 localStorage | `SqlLabDao`/`SqlLabController` + `SqlLab.vue` |
| 保存查询 | `t_saved_query`（user+name 唯一，同名覆盖）；`GET/POST /sqllab/saved`、`DELETE /saved/{id}`；服务端失败回落本地 | 同左 |
| 结果导出 | `POST /datasources/query/export-csv`（服务端全量真实数据，RFC 4180 转义，经列权限/RLS/ACL 同链路）；图表侧 `POST /charts/{id}/export-csv` | `CsvUtil` + 两 Controller |

### 29.4 审计扩面（等保"可追溯"精细化）

新增敏感端点审计覆盖：数据源管理（CRUD/ACL）、用户/角色管理、租户/系统配置、License 导入、嵌入应用、缓存管理、看板导出/导入/ACL、图表预览/导出。业务码级失败区分（读响应体）仍为遗留。

### 29.5 Docker 全栈交付（信创口径）

| 交付物 | 说明 |
|--------|------|
| `sbai-ai-startup/Dockerfile` | 多阶段构建（Maven+JDK21 → JRE21），非 root 运行，JAVA_OPTS 可注入 |
| `sbai-vue-startup/Dockerfile` + `nginx.conf` | Vite 构建 + Nginx（SPA 回退 + /api/v1 反代 backend） |
| `deploy/docker/docker-compose.yml` | mysql + redis + backend + frontend 全栈；healthcheck；**全部密钥 {env:VAR}**（缺失即启动失败，杜绝默认密钥） |
| `deploy/docker/.env.example` | 生产部署密钥清单（JWT_SECRET/SBAI_DS_CRYPTO_KEY/SBAI_LICENSE_SECRET/注册模式等） |

### 29.6 测试结果

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 323, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 14 用例：TenantIsolationServiceTest 5（跨租户拒绝/默认租户/管理员跨租户/租户解析/列表过滤模式）
                  ChartSqlBuilderVirtualDatasetTest 2（子查询包装/尾分号剥离）
                  VirtualDatasetFlowTest 7（子查询建图/跨源拒绝/不存在拒绝/预览不落库×2/CSV 导出/同链路执行）
前端：npm.cmd run test → 10 files / 72 tests passed；npm.cmd run build 成功
```

### 29.7 生产成熟剩余清单（诚实口径）

| 项 | 状态 | 依赖 |
|----|------|------|
| ~~虚拟数据集前端管理页（Explore 数据集选择 UI）~~ | ✅ 2026-12-12 已落地（见第 30 节） | — |
| 全局时间范围 / 自由栅格布局 / 注释层 | 📋 规划 | 零依赖自研，工程量大 |
| 缩略图/看板截图导出 | 📋 | headless browser（内网无 Playwright） |
| Monaco/ACE SQL 编辑器 | 📋 | 新增依赖须过 SCA（当前零依赖方案：Schema 浏览器双击插入 + 服务端历史/保存） |
| viz 插件生态 / MCP / CLI | 📋 | 生态级，按客户场景排 |
| SchedulerTick 多节点分布式锁 | 🔧 已知限制（代码注释自述） | — |

---

## 30. 生产成熟·第二批实施进展（2026-12-12 已落地：虚拟数据集前端管理页 + Explore 接入）

### 30.1 数据集管理页（`/datasets`，左侧导航"虚拟数据集"）

| 能力 | 实现 |
|------|------|
| 列表 | DataTable（ID/名称/数据源/SQL 截断/创建时间），租户过滤继承后端 |
| 新建/编辑弹窗 | 名称/描述/数据源下拉/**SQL 文本域**/计算列行编辑（name + expression，前端即拼 columns_json.computed） |
| SQL 预览 | `POST /charts/preview` + `sql` 直传（后端 SqlGuard 只读校验 + 子查询包装），弹窗内表格展示真实数据，失败显示错误信息 |
| 删除 | 二次确认，提示"已挂接图表将无法再取数" |

### 30.2 Explore 数据集模式

| 能力 | 实现 |
|------|------|
| 数据面板 | 数据源下方新增"虚拟数据集"下拉（按当前数据源过滤 + 清除），选中后隐藏 Schema/表选择，显示数据集模式提示 |
| 列来源切换 | 数据集声明列（columnsJson.columns + computed，计算列带标识）替代 information_schema；声明为空时预览一次自动推导列名 |
| 联动抑制 | 数据集绑定数据源时以 backfilling 抑制 schema/table watcher 次序问题（nextTick 恢复） |
| 持久化 | datasetId 写入 chartConfigJson + datasetConfigJson；编辑回填（editChart 读 datasetId → 恢复列选项） |
| 时间列 | 数据集唯一日期列时自动选中 |

### 30.3 运行即预览不落库（ChartPreview 重构，关闭 5.11 完整闭环）

- `ChartPreview.run()` 由"create/update + getData"（预览即落库）改为 **`POST /charts/preview`**（datasetId/table 二态，dataRequest 携带维度/指标/HAVING/时间粒度）
- 图表**仅在显式"保存/发布"时落库**；后端 previewDataset 返回与 getData 同构 payload（含 rawSql 直传支持）
- 虚拟数据集模式同样支持预览/保存/编辑回填

### 30.4 测试结果

```text
后端全量回归：Tests run: 325, Failures: 0, Errors: 0（BUILD SUCCESS）
      新增 +2：VirtualDatasetFlowTest（rawSql 预览 / DML 拒绝；preview 契约改为 getData 同构 payload）
后端：npm.cmd run test → 10 files / 72 tests passed；npm.cmd run build 成功
      ChartPreview.spec.js 重写为"运行即预览不落库"契约（5 用例：不落库断言/虚拟数据集 datasetId/无数据源/空态/错误态）
```

---

## 31. P4-A 实施进展（2026-12-12 已落地：快赢三项，关闭剩余短板 3/8）

> 对应第 31 节前规划口径的"剩余短板清单"三项：⑦ 审计业务码级失败区分、⑧ 调度多节点分布式锁、③ 高级分析基础版。全部零新增第三方依赖。

### 31.1 审计业务码级失败区分（关闭 21.2"审计口径"遗留）

| 项 | 实现 | 位置 |
|----|------|------|
| 响应体捕获 | `AuditBodyCaptureFilter`（OncePerRequestFilter，仅 /api/v1/）+ `AuditResponseWrapper`（上限 16KB 的镜像包装：字节先透传真实响应、再镜像进缓冲，超限即停——不延迟写出、内存恒定，CSV/大数据导出不受影响） | `monitor/support/AuditResponseWrapper.java`、`AuditBodyCaptureFilter.java` |
| 双口径判定 | `AuditInterceptor.afterCompletion`：解析捕获体 JSON 的 `code` 字段 → **HTTP 状态 + 业务码**判定（业务失败 `HTTP 200 + code=500` 如 SSO LDAP 登录失败不再误记成功）；非 JSON 响应体（CSV）按 HTTP 状态 | `AuditInterceptor` |
| detail 结构化 | detailJson 由裸 method 升级为 `{"method":"POST","httpStatus":200,"bizCode":500,"message":"..."}`（message 截断 200；序列化失败降级纯文本） | `AuditInterceptor.detailJson` |
| 字符集兜底 | 响应未显式声明字符集（ISO-8859-1 默认值）时按 UTF-8 解码（Spring JSON 惯例）；显式声明时按声明值 | `AuditResponseWrapper.capturedBody` |
| 测试 | `AuditInterceptorTest`（9 用例：业务码失败/成功、HTTP 优先、非 JSON 忽略、detailJson 截断等）+ `AuditResponseWrapperTest` 3 用例（透传/上限/字符流） | `monitor/support/*Test` |

### 31.2 调度租约（多节点防重复执行，关闭 21.4 "SchedulerTick 多节点限制"）

| 项 | 实现 | 位置 |
|----|------|------|
| 租约服务 | `ScheduleLeaseService`：`tryAcquire/release` 四模式——**redis**（SETNX+TTL，value=节点标识）、**db**（`t_schedule_lease` 行级租约，expire_at 过期即可抢占；INSERT 冲突=被抢占）、**auto**（默认：Redis 优先，Redis 异常才降级 DB；Redis 明确"被持有"**不**降级，否则锁失效）、**off**（单机显式关闭） | `scheduler/ScheduleLeaseService.java` |
| fail-closed | auto/db 模式连 DB 都失败 → 本节点跳过本轮（宁可少跑一轮——任务有 lastRunAt 判重，下轮 cron 仍会补上——不可多节点重复执行/重复通知） | 同上 |
| 释放安全 | Redis 释放用 Lua compare-and-del（校验持有者，防误删他人租约）；DB 释放置空 expire_at 且仅清自己持有者 | `RedisService.deleteIfValue`（新增 Lua） |
| 接线 | `SchedulerTick.tick`（`scheduler-tick` 租约）与 `tickCacheWarm`（`cache-warm` 租约）先抢后跑、finally 释放 | `SchedulerTick` |
| 配置 | `sbai.schedule.lease.mode`（{env:SBAI_SCHEDULE_LEASE_MODE}，默认 auto）/ `ttl-seconds`（默认 55 < 60s 扫描间隔）；DB 模式建表 `migration_022_schedule_lease.sql` + 4 个 schema 同步；Docker .env.example 已列 | `application.yml` |
| 测试 | `ScheduleLeaseServiceTest` 9 用例（off/redis 抢到与未抢到/redis 异常不降级/auto 被持有不降级/DB 首抢与冲突/DB fail-closed/release 两后端）+ `SchedulerTickLeaseTest` 3 用例（未抢到连 getIfAvailable 都不触发/抢到执行并释放/预热同口径） | `scheduler/*Test` |

### 31.3 高级分析·基础版（真实统计，关闭 21.3 #2 的预测/异常部分）

| 项 | 之前（空壳） | 现在 |
|----|--------------|------|
| 预测 | `ForecastService` 固定返回空数组 | **最小二乘线性回归外推 + 残差标准差 95% 置信区间**：逐步 `{index,yhat,lower,upper}`；`model` 含 slope/intercept/residualStdDev；horizon 默认 7、上限 90；有效点 <3 返回明确 error，**绝不编造数值** |
| 异常检测 | 无 | **z-score（默认阈值 3.0，可传 1.0–10.0）+ IQR（1.5 倍四分位距，线性插值百分位）双口径**，逐点 `{index,value,zScore,byZ,byIqr}`；返回 mean/stdDev/median/q1/q3/iqr 统计量 |
| 输入解析 | — | 宽容口径：数值数组 / 数值字符串 / `[{y|value}]` 对象 / `{values:[...],horizon,threshold}`；非数值项跳过 |
| 端点 | `POST /ai/forecast` | 保留 + 新增 `POST /api/v1/ai/anomalies`（契约回归已锁定） |
| 图表层现状 | — | 箱线/蜡烛图自 P0 起已为"指标不足（<5/<4）不渲染、绝不合成"（`chartOptions.js` 现行为与第 4.6 节首版基线不同，以现行为准） |
| 测试 | 旧用例断言"恒为空" | `ForecastServiceTest` 8 用例重写：趋势外推数值断言/置信区间/多形态输入/数据不足拒绝/horizon 上限/双口径检出/干净数据/点数不足拒绝 |

### 31.4 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 352, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 27 用例：AuditInterceptorTest 9（含业务码失败/成功、HTTP 优先、非 JSON、detailJson 截断）
                    AuditResponseWrapperTest 3（透传捕获/上限/字符流）
                    ScheduleLeaseServiceTest 9（四模式 + fail-closed + 释放）
                    SchedulerTickLeaseTest 3（租约接线）
                    ForecastServiceTest 8（真实统计断言）
前端：未改动（无前端用例变更）
```

### 31.5 剩余短板更新（8 → 5）

| 项 | 状态 |
|----|------|
| ~~审计业务码级失败区分~~ | ✅ 本轮关闭 |
| ~~SchedulerTick 多节点分布式锁~~ | ✅ 本轮关闭（Redis 优先 / DB 兜底 / fail-closed） |
| ~~高级分析（预测/异常检测真实统计）~~ | ✅ 基础版关闭（洞察/滑动窗口等深水区转 P4-D 口径） |
| 自由栅格仪表盘布局 | 📋 P4-B |
| 全局时间范围 / 注释层 | 📋 P4-B |
| Monaco/ACE SQL 编辑器 | 📋 P4-C（依赖 SCA） |
| 缩略图/看板截图导出 | 📋 P4-C（依赖 headless browser sidecar） |
| viz 插件生态 / MCP / CLI | 📋 P4-D |

---

## 32. P4-B 实施进展（2026-12-12 已落地：自由栅格 + 全局时间范围 + 注释层，剩余短板 5 → 2）

> 全部零新增第三方依赖。后端仅新增注释层表与 API；栅格与时间范围为前端实现（layoutJson 为不透明字符串，后端仅同步/重映射适配包装格式）。

### 32.1 自由栅格仪表盘布局（关闭 5.1/6.1"拖入即追加、位置写死"）

| 项 | 实现 | 位置 |
|----|------|------|
| 布局模型 | 12 列 CSS Grid，行高 80px/行距 16px；控件以 `{x,y,w,h}` 存 layoutJson；运行时与编辑器共用 `widgetGridStyle`（`grid-column/grid-row` 内联样式） | `sbai-vue-startup/src/utils/gridLayout.js`（新） |
| 编辑器画布 | 绝对定位（`top=(row-1)*200、width:50%` 写死）→ 栅格画布：**拖拽移动**（Pointer Events，按指针位移吸附栅格）、**右下手柄缩放**、样式面板 X/Y/W/H 精确输入；拖入控件 autoPlace 自动补空隙；落点重叠的其他控件自动下移（`resolveOverlaps` 迭代至稳定） | `views/visualize/Editor.vue` |
| 旧布局迁移 | `normalizeWidgets` 按"带模型"顺序布点复现旧观感（图表三列带/全宽组件独占带/图片半宽）；编辑器加载即迁移，保存时固化坐标；**运行时不做隐式迁移**，旧布局走原渲染分支兜底 | `gridLayout.js` + `Editor.vue`/`DashboardRuntime.vue` |
| 导入导出兼容 | 后端 `extractChartIds`/`remapChartIds` 兼容旧数组与 `{widgets:[...],globalTimeRange}` 包装两种格式（导入重映射 chartId 保结构回写） | `DashboardService.java` |
| 测试 | `gridLayout.spec.js` 13 用例（判定/默认尺寸/迁移带模型/autoPlace 补空隙与追加/重叠下移/样式与高度换算/钳制）；`DashboardRuntime.spec.js` 自由栅格分支 2 用例 | `sbai-vue-startup/src/utils|components` |

### 32.2 全局时间范围（关闭 6.6"无全局时间范围"）

| 项 | 实现 | 位置 |
|----|------|------|
| 配置 | layoutJson 包装对象顶层 `globalTimeRange: {enabled, timeColumn, timeStart, timeEnd}`；编辑器工具栏"全局时间"弹窗配置 | `Editor.vue` |
| 生效链路 | 运行时对**未自带时间列配置**（`datasetConfig.timeColumn`）的图表统一注入 `>= / <=` 条件（复用 P0 时间过滤 SQL 内核与既有 ChartFilter 白名单）；运行时 DatePicker 可覆盖默认值并同步 URL `?time=[start,end]` | `DashboardRuntime.vue` + `dashboardFilters.timeRangeClauses` |
| 安全边界 | 图表自带时间列时不注入（避免口径冲突）；条件走既有 `SqlTokens.filter` 校验，无新增注入面 | `dashboardFilters.js` |
| 测试 | `dashboardFilters.spec.js` +4 用例（生效判定/双条件端点/覆盖优先/半区间与 URL 解析）；`DashboardRuntime.spec.js` 注入与豁免用例 | 同上 |

### 32.3 注释层（关闭 5.8"注释层未规划"）

| 项 | 实现 | 位置 |
|----|------|------|
| 数据模型 | `t_annotation`（dashboard_id + 可空 chart_id + time_value + 可选 end_value + label/color + created_by + tenant_id；migration_023 + 4 schema） | `visual/entity/Annotation.java` 等 |
| API | `/api/v1/annotations`（按 dashboardId/chartId 查询、CRUD；创建归属当前租户，非管理员仅见本租户，管理员跨租户；color 十六进制校验、空 endValue 归一化） | `AnnotationController/Service/Dao` |
| 渲染 | 单点 → ECharts `markLine`（虚线+文案+颜色）；区间 → `markArea`（底色带）；附加到类目轴 series，非类目轴自动忽略 | `chartOptions.applyAnnotations` |
| 作用域 | chartId 为空 = 看板级注释（作用于全部图表）；否则仅该图表 | `DashboardRuntime.annotationsFor` |
| 管理 UI | 编辑器"交互"标签页：注释列表 + 新增（X 轴值/区间端点/文案/色板）+ 删除；未保存图表给出提示 | `Editor.vue` |
| 测试 | `AnnotationServiceTest` 4 用例（H2 真实建表：创建租户归属/作用域过滤/校验拒绝/更新删除/租户过滤）+ `chartOptions.spec.js` 注释标记 2 用例 | — |

### 32.4 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 356, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 4 用例：AnnotationServiceTest（H2 真实建表端到端）
前端：npm.cmd run test → 11 files / 94 tests passed；npm.cmd run build 成功
      新增 22 用例：gridLayout.spec.js 13、dashboardFilters.spec.js +4、
                    DashboardRuntime.spec.js +3（栅格/时间注入/注释下发）、chartOptions.spec.js +2（注释标记）
```

### 32.5 剩余短板更新（5 → 2）

| 项 | 状态 |
|----|------|
| ~~自由栅格仪表盘布局~~ | ✅ 本轮关闭 |
| ~~全局时间范围 / 注释层~~ | ✅ 本轮关闭 |
| Monaco/ACE SQL 编辑器 | 📋 P4-C（依赖 SCA） |
| 缩略图/看板截图导出 | 📋 P4-C（依赖 headless browser sidecar） |
| viz 插件生态 / MCP / CLI | 📋 P4-D |
| （口径说明）Ad-hoc 嵌套过滤、数值格式/样式深度、deck.gl 地理、4K/轮播、看板虚拟化 | 保留在"深度差距"口径，不再列为"剩余短板清单"顶层项 |

---

## 33. P4-C 实施进展（2026-12-12 已落地：截图 sidecar 全链路 + Monaco/SCA 过渡方案，剩余短板 2 → 1.5）

> 两项均涉及外部依赖：截图链路依赖独立容器（本批已交付，启用仅需部署+配置 env）；Monaco 依赖 SCA 评审（本批交付申请包 + 过渡增强，过审后零改动接入）。

### 33.1 截图 sidecar（sbai-shot）+ 缩略图（关闭 6.12"缩略图字段占位不生成"）

| 项 | 实现 | 位置 |
|----|------|------|
| sidecar 服务 | Playwright + Chromium 独立容器：`POST /shot`（png/jpeg，宽高/waitMs 硬上限）、`POST /pdf`（A4，报表 PDF 预留）、`/healthz`；`x-shot-key` 常量时间比对鉴权；每请求独立 BrowserContext 用毕即毁；token 经 `addInitScript` 注入 `localStorage.token`（与前端 auth store 同 key），页面以服务身份调数据接口 | `deploy/sidecar/shot/`（server.js / Dockerfile / README） |
| compose 集成 | `sbai-shot` 服务（profile: shot）+ backend 注入 `SBAI_SHOT_*` 四个 env；`.env.example` 同步；SHOT_SECRET 缺失即退出（防默认密钥） | `deploy/docker/docker-compose.yml` |
| 后端客户端 | `ScreenshotClient`：JDK HttpClient（零新增依赖）、60s 超时、`isAvailable()` = enabled+secret；失败一律 IllegalStateException（不阻塞主链路） | `screenshot/ScreenshotClient.java` |
| 缩略图服务 | `ThumbnailService.generate`：EDIT 权限校验 → JwtProvider 铸造服务 token（userId=0 + ROLE_ADMIN，仅传内网 sidecar）→ 960×720 截图 → data URI 写 `thumbnail_url`；每日预热 cron（05:10，仅刷新已生成过的看板，单图失败不中断） | `visual/service/ThumbnailService.java` |
| 端点/前端 | `POST /dashboards/{id}/thumbnail`（assertCanEdit）；看板卡片显示缩略图 + "生成缩略图"按钮（未启用时提示部署 sidecar） | `DashboardController`、`views/visualize/List.vue`、`api/dashboards.js` |
| 降级语义 | sidecar 未启用/不可用 → 422 明确报错，绝不静默伪造；列表无缩略图仍显示渐变占位 | 同上 |
| 测试 | `ThumbnailServiceTest` 6 用例（生成落库/未启用 fail-closed/异常上抛/不存在拒绝/预热跳过与容错/data URI 解码） | `visual/service/*Test` |

### 33.2 Monaco/SCA：申请包 + 过渡增强（4.1 SQL 编辑器从 ❌ 升为 🔧）

| 项 | 实现 | 位置 |
|----|------|------|
| SCA 申请包 | `monaco-editor@0.52.x`（MIT、零传递依赖、自托管无外联、体积影响/回滚方案/评审清单齐全），未过审前不引入依赖 | `docs/SCA申请_Monaco编辑器.md` |
| 适配层（零依赖） | `sqlEditor.js`：`mountSqlEditor` 优先探测 `window.__SBAI_SQL_EDITOR__`（过审后 loader 注册即升级 Monaco），否则增强 Textarea——**Tab/Shift+Tab 单行与整块缩进、Ctrl+/ 行注释、Ctrl+Enter/F5 运行**；事件委托口径适配动态 Tab | `utils/sqlEditor.js`、`views/olap/SqlLab.vue` |
| 回滚 | 移除 loader 注册即回落增强版 Textarea，业务零影响 | — |
| 测试 | `sqlEditor.spec.js` 6 用例（探测/缩进/反缩进/注释开关/快捷键/Monaco 优先与 onChange 同步） | `utils/sqlEditor.spec.js` |

### 33.3 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 362, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 6 用例：ThumbnailServiceTest
前端：npm.cmd run test → 12 files / 100 tests passed；npm.cmd run build 成功
      新增 6 用例：sqlEditor.spec.js
基建：deploy/sidecar/shot（server.js + Dockerfile + README）+ compose profile shot
```

### 33.4 遗留（明确口径）

| 项 | 状态 | 依赖 |
|----|------|------|
| Monaco 正式接入 | 📋 等 SCA 过审（申请包已备），过审后仅新增 loader 文件 | SCA 评审 |
| 报表 PDF/截图附件 | 🔧 链路就绪（sidecar `/pdf` + `ScreenshotClient.pdf`），报表生成挂接下一批 | — |
| sidecar 生产部署 | 📋 内网镜像仓库需同步 `mcr.microsoft.com/playwright:1.49.0-noble`，playwright 包须过 SCA | 内网镜像 + SCA |

---

## 34. P4-D 实施进展（2026-12-12 已落地：MCP + CLI + viz 插件注册表，"AI 演示级"叙事的关键转折）

> 三项全部零新增第三方依赖（MCP 手写 JSON-RPC 分发；CLI 用 Node 22 原生 fetch；注册表纯前端）。

### 34.1 MCP 服务端（关闭 21.3 #5 与矩阵 10.1"Superset 优"——AI 能力从演示级转向真实可用）

| 项 | 实现 | 位置 |
|----|------|------|
| 协议端点 | `POST /api/v1/mcp`：JSON-RPC 2.0 单端点（initialize/ping/tools/list/tools/call；通知 202；GET/SSE 405 明示） | `mcp/McpController.java`、`McpProtocol.java` |
| 工具集（5） | `list_datasources` / `list_dashboards` / `list_charts`（资产发现，租户过滤口径）；`get_chart_data`（图表语义取数：filters/timeGrain/limit）；`run_query`（只读 SQL，**allowDml 强制 false**，行数上限 500） | `mcp/McpService.java` |
| 安全边界 | 与平台同 JWT 认证；**所有工具走既有 数据源 ACL / RLS / 列级权限 / 租户隔离 / SqlGuard 单点链路，无旁路**；单次结果裁剪 200 行（附 truncated/totalRows，防上下文灌爆）；未知方法 -32601 / 参数错 -32602 / 无权限 -32003；工具失败按 MCP 约定返回 isError 文本结果 | 同上 |
| 接入方式 | AI 客户端配置 Bearer 用户 JWT（建议专用账号）；指南 `docs/MCP接入指南.md` | — |
| 测试 | `McpServiceTest` 8 用例（协议协商/工具清单/通知语义/发现工具/参数透传与截断/allowDml 强制/错误语义/必填校验） | — |

### 34.2 CLI（关闭矩阵 11.9"CLI ❌"）

| 项 | 实现 | 位置 |
|----|------|------|
| 命令 | `login`（凭据保存 ~/.sbai/credentials.json 0600 或 `--env` 输出 export）/ `status` / `datasource list` / `chart list` / `query <dsId> "<sql>"`（只读链路）/ `dashboard export <id> [-o]` / `dashboard import <file> [--suffix]` | `sbai-vue-startup/cli/sbai.mjs`（零依赖，Node 22 原生 fetch） |
| 认证 | `--token` / `SBAI_TOKEN` / 凭据文件三级解析；命令以登录用户身份执行，权限与 Web 端一致 | 同上 |
| 测试 | `sbai.spec.js` 3 用例（参数解析：--k v/--k=v/布尔/短选项；请求拼装与 Authorization；非 JSON 响应容错） | `cli/sbai.spec.js`（vitest include 已扩 cli/） |

### 34.3 viz 插件注册表（矩阵 11.10 从 ❌ 升为 🔧 地基）

| 项 | 实现 | 位置 |
|----|------|------|
| 注册表 | `registerChartType({type,name,group?,icon?,renderer})` / `unregisterChartType` / 重复注册覆盖 / 非法定义拒绝；`buildChartOption` **优先走插件 renderer**，注释层（markLine/markArea）与内置图表一致应用 | `utils/chartRegistry.js` + `chartOptions.js` 转发 API |
| 类型判定 | `isKnownChartType` = 内置 25 类 ∪ 已注册插件类型；`Editor.vue` 图表控件判定已接入 | `chartOptions.js`、`Editor.vue` |
| 诚实口径 | 插件类型为**前端会话级**：后端 CHART_TYPES 清单暂不感知，刷新后需重新注册才能渲染；持久化插件协议（结合后端类型白名单）为后续项 | — |
| 测试 | `chartRegistry.spec.js` 4 用例（注册渲染与注释/覆盖与幂等取消/非法拒绝/内置不受影响） | — |

### 34.4 测试结果（本轮执行）

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 370, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 8 用例：McpServiceTest
前端：npm.cmd run test → 14 files / 107 tests passed；npm.cmd run build 成功
      新增 7 用例：sbai.spec.js 3 + chartRegistry.spec.js 4
```

### 34.5 收敛总结（P4-A/B/C/D 全部完成）

| 项 | 状态 |
|----|------|
| ~~MCP~~ | ✅ 本轮关闭（读类口径与 Superset 6.1 相当，写类工具为后续差异化项） |
| ~~CLI~~ | ✅ 本轮关闭（资产口径；db upgrade 语义不适用——schema 由应用启动自管） |
| ~~viz 插件注册表~~ | 🔧 地基关闭（会话级；持久化插件协议为后续项） |
| Monaco 正式接入 | 📋 等 SCA 过审（申请包已备） |
| 报表 PDF/截图附件挂接 | 🔧 sidecar 链路就绪，下一批接 ReportService |

> 至此，2026-12-12 实测基线提出的"剩余短板 8 项"全部处理完毕（6 项关闭、1 项等外部审批、1 项为地基口径）。短板清单收敛为体验/生态深度项（全屏/4K/轮播、看板虚拟化、deck.gl、Helm、社区规模等）。

---

## 35. 报表 PDF 附件挂接（2026-12-12 已落地：P4-C 遗留"报表截图附件"闭环）

> 打通"链路就绪"的最后一环：sidecar `/pdf` + `ScreenshotClient` 真正接入报表生成与定时分发。

### 35.1 挂接模型与降级链

| 项 | 实现 | 位置 |
|----|------|------|
| 挂接配置 | `templateConfigJson.dashboardId`（可选，与 sql/table 模式正交）；前端"数据源配置"弹窗新增看板下拉（清空即取消挂接） | `ReportService.attachedDashboardId`、`views/reports/List.vue` |
| 截图 PDF | `dashboardPdf`：看板存在校验 → JwtProvider 铸造服务 token（仅传内网 sidecar）→ `screenshotClient.pdf(dashboardViewUrl)` | `ReportService` |
| **导出** | `exportPdf`：挂接看板且 sidecar 可用 → PDF = 真实看板截图页；**sidecar 失败自动回退文字 PDF**（导出永不被截图故障阻塞） | `ReportService.exportPdf` |
| **附件生成** | `generateAttachment`：挂接看板 → 截图 PDF；sidecar 失败 → **降级 xlsx 数据附件**；未挂接但配置 sql/table → xlsx 数据附件（P3-B 遗留"先做数据附件"）；演示类型 → null（不带附件，与旧行为一致） | `ReportService.generateAttachment` |
| 端点 | `GET /reports/{id}/attachment`：附件预生成/下载（人工验证 sidecar 链路；无可附件内容时 204） | `ReportController` |

### 35.2 分发通道（诚实口径）

| 渠道 | 行为 |
|------|------|
| EMAIL | **附件随邮件发送**（`MailService.sendWithAttachment`，multipart）；文件名 `报表名-dashboard.pdf` / `报表名.xlsx` |
| IM（钉钉/企微/飞书） | webhook 无任意文件通道，正文提示"附件已生成，请到报表中心下载"（与 Superset 的 Slack 口径一致） |
| 站内信 | 同 IM：正文提示 |
| 调度接线 | `SchedulerTick.tickReports`：生成附件 → 订阅通知带附件 → 通知正文含附件名；单订阅失败不影响他人（既有口径） |

### 35.3 测试结果

```text
后端全量回归：mvn -Djava.version=17 test
      Tests run: 376, Failures: 0, Errors: 0, Skipped: 0（BUILD SUCCESS）
      新增 6 用例：MailServiceTest 2（multipart 附件部件与字节透传/未配置跳过）
                    ReportAttachmentTest 4（dashboardPdf 渲染与 fail-closed/
                    附件优先级 PDF→xlsx 降级/SQL 模式数据附件/演示类型 null）
前端：npm.cmd run test → 14 files / 107 tests passed；npm.cmd run build 成功（List.vue 弹窗编译通过）
```

### 35.4 遗留（诚实口径）

- sidecar 未部署时：PDF 导出回退文字版、附件降级 xlsx、`/attachment` 端点提示明确——功能整体可用但不产生截图；
- IM 渠道文件直传依赖各平台文件上传 API（钉钉机器人不支持），维持"正文提示 + 报表中心下载"口径；
- 定时分发无"运行历史列表"（仅 lastRunAt），Superset 的执行日志/重试仍为深度差距项。

