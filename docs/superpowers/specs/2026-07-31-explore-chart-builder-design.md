# P1: Explore 图表构建器 + 图表画廊接入 — 设计

## Overview
参照 Apache Superset 的 Explore（无代码图表构建器）能力，为 SBAI 前端新增独立的图表探索模块 `/explore`，并将高级图表类型（sankey/boxplot/sunburst/candlestick/waterfall/parallel/双轴/词云/日历热力图/涟漪散点，共 10 种）接入仪表盘编辑器与 Explore 共享的图表类型注册表。

本 spec 为整体功能补齐（P1–P5，共 15 项，见附录）中的 P1 批次。

## 背景与现状
- 现有 `visualize/Editor.vue`：拖拽式仪表盘编辑器，图表 widget 即 charts 实体（`chartsApi.create/update` 保存 chartType + dataSourceId + datasetConfigJson），预览用模拟数据
- `typeNameMap` 已有 12 种：bar/line/pie/scatter/area/radar/funnel/gauge/kpi/table/heatmap/treemap
- `chartsApi.getData(id)`（POST `/charts/:id/data`）存在但从未被 UI 调用
- 依赖：echarts ^6.1 + vue-echarts ^8.0.1；词云需新增 `echarts-wordcloud`
- 菜单"数据分析"组：AI 智能分析 / 仪表盘 / 指标中心 / 报表中心 / 图表市场

## 决策记录（已与用户确认）
1. Explore 以独立菜单页 `/explore` 落地（登录保护），与仪表盘编辑器并存
2. 预览数据策略：真实优先 + 模拟回退。点"运行"→ 自动保存草稿 → 调 `charts.getData(id)` 渲染；失败/返回空 → 回退现有模拟数据生成逻辑，并在预览区显示"模拟数据"Tag 徽标
3. 图表类型：10 种全量接入（7 种零新依赖 + 词云 `echarts-wordcloud` + 日历热力图 + 涟漪散点）
4. 双向联动：Explore 保存后"添加到仪表盘"→ 跳转 `/visualize/edit/new?id=<chartId>` 预置为可编辑 widget；编辑器 palette 新增"我的图表"分区可拖入已存图表
5. 已保存图表管理：Explore 页内 TabView 双标签（新建图表 / 我的图表），不新增路由

## 架构
```
src/utils/chartOptions.js          # 新增：图表类型注册表（单一来源）
src/components/ChartPreview.vue    # 新增：VChart 封装 + 数据获取 + 模拟回退 + 徽标
src/views/explore/Explore.vue      # 新增：/explore 页面（双标签）
src/views/visualize/Editor.vue     # 改造：palette 图表类目走注册表 + "我的图表"分区 + ?id= 预置
src/router/index.js                # 新增 /explore 路由（登录保护）
src/layout/AppMenu.vue             # "数据分析"组新增"图表探索"菜单项
src/locales/{zh,en,ko,ja,zh-TW}.json  # 新增 explore 命名空间 + menu.explore
```

### 1. 共享图表类型注册表 `src/utils/chartOptions.js`
- 导出 `CHART_TYPES`（分组列表，供 palette/选择器生成）与 `buildChartOption(type, config)`（type → ECharts option，保持与现有 getPreviewOption 同构）
- 分组：比较/分布/趋势/构成/流程/统计/层级/其他，与 EChartsDemo 分组风格一致
- 新增 10 种：
  | type | 说明 | 依赖 |
  |------|------|------|
  | sankey | 桑基图 | 无 |
  | boxplot | 箱线图 | 无 |
  | sunburst | 旭日图 | 无 |
  | candlestick | K 线图 | 无 |
  | waterfall | 瀑布图 | 无 |
  | parallel | 平行坐标 | 无 |
  | dualAxis | 双轴混合（柱+线） | 无 |
  | wordCloud | 词云 | `echarts-wordcloud`（npm i） |
  | calendar | 日历热力图 | 无 |
  | effectScatter | 涟漪散点 | 无 |
- `buildChartOption` 内部按 `data`（真实数据或模拟数据统一形态 `{ dimensions, series }`）生成 option；模拟数据生成器从 Editor 现有逻辑迁移到本模块统一维护

### 2. 预览组件 `src/components/ChartPreview.vue`
- props: `type`, `config`（维度/指标/数据集配置）, `dataSourceId`；`height`
- 内部：`run()` → 保存草稿（create/update，经回调由父组件执行）→ `chartsApi.getData(id)` → 渲染；失败/空 → `buildChartOption` 走模拟数据分支
- `emit('saved', chart)` 通知父组件拿到 chart id
- `isMock` 状态 → 预览区右上角 Tag（`explore.mockData`）

### 3. Explore 页面 `src/views/explore/Explore.vue`
- TabView：
  - **新建图表**：左数据面板（数据源 Select → schema Select → 表 Select，复用 datasources API；维度 MultiSelect（数值列自动归入指标，沿用 Editor 逻辑）；指标 MultiSelect + 自定义指标输入框；过滤器列表（字段/操作符/值，操作符复用 `= != > < >= <= LIKE IN`））；中预览画布（ChartPreview）；右栏（图表类型分组选择 + 图表名称 + 保存 + 保存并发布 + "添加到仪表盘"）
  - **我的图表**：DataTable（`chartsApi.list()`：名称/类型/数据源/更新时间/状态；搜索、分页、发布开关 `update(id,{shareStatus})`、删除确认、行点击回填新建标签页继续编辑）
- 状态管理：本页 refs 即可，不引入 Pinia
- 交互细节：编辑已存图表时右侧显示"运行"高亮；未保存配置切换标签页时提示（ConfirmDialog，复用 common 键）

### 4. 编辑器改造 `visualize/Editor.vue`
- palette Charts 类目改为从 `CHART_TYPES` 生成（自动获得 10 种新类型，渲染走 `buildChartOption`）。服务端 `chartsApi.getTypes()` 保留为追加来源：返回类型若在注册表已存在则跳过，未知类型忽略（不再作为类目唯一来源，消除双来源漂移）
- 新增 palette 分区"我的图表"：`chartsApi.list()` 加载，拖入画布 → 复用现有 widget 落盘逻辑（chartType/dataSourceId/datasetConfigJson 从图表实体映射）
- 路由参数 `?id=<chartId>`：onMounted 加载 `chartsApi.getById(id)` → 生成 widget 并选中
- 保留现有行为：保存时 widget 仍按原 chartsApi.create/update 落盘

### 5. 路由与菜单
- 路由：`/explore` → Explore.vue（套用现有 Layout，认证守卫自动生效）
- AppMenu "数据分析"组在仪表盘之后插入 `{ label: t('menu.explore'), icon: 'pi pi-fw pi-chart-pie', to: '/explore' }`

## 数据流
1. 新建：选数据源/表 → 选维度/指标/过滤 → 选类型 → 点运行（ChartPreview 内部保存草稿 + getData）→ 渲染
2. 保存：`create({ name, chartType, dataSourceId, datasetConfigJson })` → toast（复用 explore.saved）→ 按钮区出现"添加到仪表盘"
3. 添加到仪表盘：`router.push('/visualize/edit/new?id=' + chartId)`
4. 编辑器 `?id=`：getById → widget 预置
5. 我的图表拖入：list → 落盘 widget

## 错误处理
- getData 失败/空 → 模拟数据回退 + `explore.mockData` 徽标（不阻断用户继续编辑）
- 保存失败 → toast `explore.saveFailed`（含 err.message 回退）
- 删除确认 → ConfirmDialog 复用 common.confirm/cancel/delete
- 未保存切换标签页 → 确认提示

## i18n
- 新增命名空间 `explore`（约 60 键 ×5 语言）：newChart/myCharts/dataPanel/dimensions/metrics/filters/filterAdd/chartType/chartName/run/save/saveAndPublish/addToDashboard/mockData/... 等
- `menu` 命名空间 + `explore` 键（5 语言）
- 复用：common（save/cancel/delete/search/confirm）、dashboard（已有图表相关键按需复用）
- 键冲突规避沿用下划线后缀约定；locale 更新用 Python 批量脚本（ensure_ascii=False + 按键排序）

## 依赖变更
- `npm i echarts-wordcloud`（唯一新增依赖）
- 其余全部使用现有 echarts/vue-echarts

## 验证
- 每完成一个步骤：`npx vite build`（预期 3–4s 通过，仅有无害 chunk 体积警告）
- 完成后验证点：
  - `/explore` 可访问且受登录保护
  - 10 种新图表类型在 Explore 与编辑器 palette 均可选、可渲染（模拟数据路径）
  - 运行按钮触发保存+getData；getData 失败时显示模拟数据徽标
  - 保存 → 添加到仪表盘 → 编辑器预置 widget
  - palette"我的图表"可拖入
  - 5 语言切换后 Explore 页无硬编码字符串
- 本批不做：真实数据聚合查询（依赖后端行为，按真实优先+回退策略已覆盖）、词云若依赖安装失败则回退为不注册该项并记录

## 附录：P1–P5 总路线（后续批次另行出 spec）
- P2: SQL Lab 工作台（多标签/结构树/结果导出/保存查询/历史）+ 仪表盘过滤器/联动/下钻接线
- P3: 数据集/语义层（数据集 CRUD、虚拟数据集、列配置）+ 缓存配置 UI
- P4: 告警规则 CRUD + 报表定时发送 + API 密钥管理
- P5: 行级安全策略构建器 + 对象级分享权限 + 仪表盘版本历史/布局增强
