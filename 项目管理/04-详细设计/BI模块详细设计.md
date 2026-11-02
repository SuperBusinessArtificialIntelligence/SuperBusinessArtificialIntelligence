---
编号: SBAI-DD-006
版本: V2.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# BI模块详细设计文档

## 1. 文档概述

定义SBAI平台BI核心模块的详细设计，涵盖可视化引擎（50+图表类型）、仪表板构建器、OLAP引擎、交叉筛选和智能洞察。

---

## 2. 可视化引擎

### 2.1 图表类型清单（50+）

| 类别 | 图表类型 |
|------|---------|
| 基础图表 | 柱状图、折线图、饼图、环形图、面积图、散点图、气泡图 |
| 统计图表 | 直方图、箱线图、小提琴图、雷达图、热力图 |
| 地理图表 | 地图、热力地图、散点地图、路线图、区域分布图 |
| 关系图表 | 桑基图、网络图、树图、旭日图、韦恩图 |
| 时序图表 | 时间线、甘特图、河流图、动态柱状图 |
| 业务图表 | 漏斗图、仪表盘、KPI卡片、进度条、排名表 |
| 高级图表 | 平行坐标、子弹图、克里夫图、矩形树图、词云 |
| 3D图表 | 3D柱状图、3D散点图、3D曲面图 |
| 大屏组件 | 数字翻牌、跑马灯、轮播、倒计时、自定义SVG |

### 2.2 图表配置模型

```
ChartConfig
├── type: ChartType
├── data: DataSource | QueryResult
├── encoding:                    // 数据映射
│   ├── x: FieldBinding
│   ├── y: FieldBinding
│   ├── color: FieldBinding
│   ├── size: FieldBinding
│   └── tooltip: FieldBinding[]
├── style:                       // 样式
│   ├── colors: ColorPalette
│   ├── axes: AxisConfig
│   ├── legend: LegendConfig
│   └── animation: AnimationConfig
└── interaction:                 // 交互
    ├── tooltip: Boolean
    ├── zoom: Boolean
    ├── brush: Boolean
    └── drillDown: DrillConfig
```

### 2.3 拖拽式操作

| 操作 | 说明 |
|------|------|
| 字段拖拽 | 将字段拖入维度/度量区域 |
| 图表切换 | 一键切换图表类型 |
| 样式调整 | 实时调整颜色/大小/字体 |
| 筛选器 | 拖拽添加全局/局部筛选器 |
| 联动设置 | 点击联动其他图表 |
| 下钻配置 | 配置下钻层级 |

---

## 3. 仪表板构建器

### 3.1 布局系统

- 网格布局：12列自适应网格
- 自由布局：像素级定位（大屏场景）
- 响应式布局：适配PC/平板/手机
- 锁定/解锁：固定元素位置

### 3.2 仪表板组件

| 组件 | 说明 |
|------|------|
| 图表组件 | 50+种图表 |
| 文本组件 | 标题/富文本/Markdown |
| 图片组件 | 静态图片/动态图片 |
| 筛选器组件 | 下拉/日期/滑块/树选择 |
| KPI卡片 | 指标展示 |
| Tab组件 | 多页签切换 |
| 容器组件 | 分组/布局容器 |
| 内嵌组件 | iframe嵌入外部页面 |

### 3.3 全局筛选器

| 筛选器类型 | 说明 |
|-----------|------|
| 下拉筛选 | 单选/多选/搜索 |
| 日期筛选 | 日期范围/相对日期/自定义 |
| 数值筛选 | 区间/大于/小于 |
| 文本筛选 | 模糊/精确/正则 |
| 树形筛选 | 组织架构/分类树 |
| 联动筛选 | 由其他图表触发 |

---

## 4. OLAP引擎

### 4.1 OLAP操作

| 操作 | 说明 |
|------|------|
| 上卷（Roll-up） | 细粒度→粗粒度（城市→省份→国家） |
| 下钻（Drill-down） | 粗粒度→细粒度 |
| 切片（Slice） | 选择固定维度值 |
| 切块（Dice） | 选择维度范围 |
| 旋转（Pivot） | 维度行列互转 |
| 排序 | 按度量值排序 |
| 筛选 | 按条件过滤 |

### 4.2 维度层级

```
时间维度：年 → 季度 → 月 → 周 → 日
地理维度：国家 → 省份 → 城市 → 区县
产品维度：品类 → 子品类 → 品牌 → SKU
组织维度：集团 → 公司 → 部门 → 团队
```

### 4.3 缓存策略

- 查询结果缓存：Redis TTL 5min
- 维度成员缓存：Redis TTL 1h
- 聚合表缓存：ClickHouse Materialized View
- 热点查询预计算：定时任务

---

## 5. 交叉筛选与联动

### 5.1 联动模式

| 模式 | 说明 |
|------|------|
| 点击联动 | 点击图表A的数据点，筛选图表B |
| 悬浮联动 | 鼠标悬浮触发联动 |
| 框选联动 | 框选区域触发联动 |
| 全局筛选 | 筛选器影响所有图表 |

### 5.2 下钻与穿透

- 层级下钻：按预定义层级逐级深入
- 自定义下钻：用户自定义下钻路径
- 穿透查询：直接跳转到原始明细数据
- 弹窗穿透：在当前页面弹窗展示明细

---

## 6. 智能洞察

### 6.1 自动洞察

| 洞察类型 | 说明 |
|---------|------|
| 异常检测 | 自动识别数据异常点 |
| 趋势分析 | 识别上升/下降/平稳趋势 |
| 对比分析 | 同比/环比自动计算 |
| 排名变化 | Top N变化检测 |
| 分布分析 | 数据分布特征描述 |

### 6.2 AI图表解释（InsightService）

基于LLM的图表解释和归因分析服务：

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/ai/insights/explain | POST | 图表自然语言解释 |
| /api/v1/ai/insights/attribute | POST | 数据变化归因分析 |

处理流程：
1. 接收图表数据和分析请求
2. 组装Prompt模板（chart_explain/chart_attribute）
3. 调用LLM生成解释
4. 结构化输出结果

### 6.3 What-if分析（ForecastService）

基于Apache Commons Math SimpleRegression的预测分析服务：

- **线性回归预测**：基于历史数据的趋势外推
- **置信区间**：95%置信区间计算
- **参数调整模拟**：调整输入参数观察预测结果变化
- **敏感性分析**：分析各参数对结果的影响程度
- **预测评估**：R²、MAE等指标评估模型拟合度

#### 技术实现

- 算法：Apache Commons Math `SimpleRegression`，支持线性回归拟合与预测
- 不依赖GPU或深度学习框架，轻量级纯Java实现
- 支持增量数据输入，实时更新回归模型

#### 预测评估指标

| 指标 | 说明 | 公式 |
|------|------|------|
| R² | 决定系数，衡量模型拟合度 | 1 - SS_res/SS_tot |
| MAE | 平均绝对误差 | Σ|y_i - ŷ_i| / n |
| 置信区间 | 95%置信范围 | β ± t * SE(β) |

### 6.4 AI Copilot集成

通过CopilotService提供一站式AI分析入口：

| 工具 | 说明 |
|------|------|
| nl2sql | 自然语言转SQL查询 |
| insight | 图表解释/归因分析 |
| rag | 知识库智能问答 |
| generate_report | 自动生成分析报告 |

支持SSE流式输出，实时返回分析结果。

---

## 7. 数据质量评分

### 7.1 质量评分引擎

新增 `QualityScoreService`，按表/列/数据源聚合质量得分：

```
质量得分 = Σ(规则得分 × 权重) / Σ权重
规则得分 = passRate × 100
严重度权重：CRITICAL=1.0, HIGH=0.8, MEDIUM=0.5, LOW=0.2
```

### 7.2 质量评分卡

新增API端点：
| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/governance/quality/scorecard | GET | 质量评分卡（按数据源/表/列） |
| /api/v1/governance/quality/trend | GET | 质量趋势（按天/周/月） |
| /api/v1/governance/quality/alerts | GET | 质量告警列表 |

### 7.3 前端增强

- Quality.vue 增加评分卡展示（环形图 + 趋势折线图）
- 增加告警通知面板

---

## 8. 数据血缘可视化

### 8.1 血缘自动发现

新增 `LineageDiscoveryService`，在ETL任务执行时自动记录血缘：
- 从SQL解析表级血缘（SQL正则解析器）
- 从ETL配置提取血缘

### 8.2 列级血缘

扩展 LineageEdge 支持列级追踪（已有 source_column/target_column 字段）。

### 8.3 影响分析

新增 `ImpactAnalysisService`，基于BFS算法遍历血缘图：
- 表级影响分析
- 字段级影响分析
- 变更影响评估

### 8.4 D3.js血缘图可视化

前端新增交互式血缘图：
- D3.js force-directed graph
- 支持节点拖拽、缩放、点击展开
- 支持列级血缘展示
- 支持搜索和过滤

---

## 9. GIS地图增强

### 9.1 Leaflet地图组件

前端新增 GIS 地图组件 `GisMap.vue`，基于 Leaflet：
- 支持图层：底图、热力图、散点图、聚类图、行政区域图
- 支持 world.json（世界级）、district.json（区县级）

### 9.2 地理编码

新增后端服务 `GeocodingService`（调用Nominatim）：
- 地址 → 经纬度（正向地理编码）
- 经纬度 → 地址（反向地理编码）

### 9.3 空间查询

新增 `SpatialQueryService`：
- 矩形范围内数据查询
- 圆形范围内数据查询

---

## 10. Excel融合增强

### 10.1 在线Excel编辑器

前端集成 Luckysheet（开源在线表格）：
- 支持公式、格式、图表
- 支持多人协作
- 支持保存为数据库

### 10.2 Excel导出

新增 `ExcelExportService`：
- 查询结果 → Excel文件
- 支持模板导出
- 支持多sheet导出

### 10.3 融合分析

新增 `ExcelFusionService`：
- Excel数据 + 数据库数据 INNER JOIN
- Excel数据 + 数据库数据 LEFT JOIN
- Excel数据作为维度表关联
- 融合结果可视化

---

## 11. 实时数据能力

### 11.1 WebSocket推送

新增 Spring WebSocket 配置（STOMP over WebSocket）：
- `WebSocketConfig`：配置STOMP端点
- `RealtimeService`：订阅Kafka topic，转发到WebSocket
- 支持客户端订阅特定数据源的实时更新

### 11.2 Kafka集成

新增 `KafkaConsumerService`：
- 消费Kafka topic数据
- 写入Redis缓存（最新N条）
- 推送到WebSocket客户端

### 11.3 实时大屏

前端新增 `RealtimeDashboard.vue`：
- 自动刷新（WebSocket推送或轮询）
- 实时指标卡片
- 实时图表（ECharts动态更新）

---

## 版本历史

| 版本 | 日期 | 变更说明 |
|------|------|----------|
| V1.0 | 2026-07-27 | 初稿，包含可视化引擎、仪表板、OLAP、交叉筛选、智能洞察 |
| V2.0 | 2026-08-06 | 更新智能洞察章节：AI图表推荐改为InsightService、What-if分析改为ForecastService（SimpleRegression）、新增AI Copilot集成 |
| V2.1 | 2026-08-10 | 新增5大功能模块：数据质量评分、数据血缘可视化（D3.js）、GIS地图增强（Leaflet）、Excel融合增强、实时数据能力（WebSocket+Kafka） |

---

## 行业对标分析（基于Top 20 BI工具）

### BI核心能力对标

| 能力维度 | Power BI | Tableau | Qlik | Looker | FineBI | SBAI设计 |
|---------|----------|---------|------|--------|--------|---------|
| 图表类型 | 50+ | 50+(顶尖) | 40+ | 40+ | 50+ | 50+ |
| 拖拽操作 | ✅ | ✅(顶尖) | ✅ | ✅ | ✅ | ✅ |
| 交互式分析 | 钻取/联动 | 钻取/联动(顶尖) | 关联引擎 | 钻取/联动 | 钻取/联动 | 钻取/联动/关联 |
| OLAP分析 | ✅ | ✅ | ✅ | LookML | ✅ | 多引擎OLAP |
| 嵌入式分析 | ✅(Premium) | ✅ | ✅ | ✅ | ✅ | ✅ |
| 移动端 | ✅ | ✅(顶尖) | ✅ | ✅ | ✅ | ✅ |
| 数据大屏 | 有限 | 有限 | - | - | ✅ | ✅ |
| 数据血缘 | ✅(Purview) | Tableau Catalog | ✅(Governance) | ✅ | ✅ | D3.js交互式 |

### 架构对标

| 架构维度 | Power BI | Tableau | Qlik | SBAI设计 | 对标分析 |
|---------|----------|---------|------|---------|---------|
| 语义层 | Power BI Dataset | Extract/Hyper | Qlik Engine | 指标中心 | SBAI指标中心对标LookML |
| 缓存策略 | VertiPaq内存 | 内存数据引擎 | 全内存关联 | 多级缓存 | SBAI多级缓存更灵活 |
| 计算引擎 | DAX引擎 | VizQL | Qlik Associative | 多引擎OLAP | SBAI多引擎覆盖更广 |
| 实时能力 | DirectQuery | Live | Live | Flink实时 | SBAI Flink实时ETL领先 |
| 数据准备 | Power Query(M) | Tableau Prep | Data Integration | 可视化ETL | SBAI对标Tableau Prep |

### SBAI差异化优势

| 差异化维度 | SBAI独特设计 | 行业对标 |
|-----------|------------|---------|
| 5大AI Agent | BI/AI/数据/ETL/运维Agent | Power BI仅Copilot Agent |
| 指标中心 | 完整指标管理+血缘 | FineBI指标中心为对标基准 |
| 实时数据能力 | WebSocket+Kafka+实时大屏 | 行业实时能力普遍薄弱 |
| Excel融合 | Luckysheet在线编辑+融合分析 | Power BI原生Excel融合为标杆 |
| GIS地图 | Leaflet+地理编码+空间查询 | Tableau内置地图为行业标杆 |
| 数据血缘 | D3.js交互式+影响分析 | Power BI Purview为标杆 |
