# P2 剩余：仪表盘运行时（全局过滤器 / 联动 / 下钻）— 设计

## Overview
为已发布的仪表盘提供消费者级运行时：新增查看页 `/visualize/view/:id`，并以共享运行时组件实现 Superset 式能力——全局过滤器栏（筛选全盘图表）、同数据源交叉联动（点击图表过滤其他图表）、四种点击行为接线（None/明细弹窗/跳转/服务端下钻）。编辑器预览弹窗复用同一运行时，做到"编辑预览 = 查看所得"。

本 spec 对应 P1–P5 总路线附录（`2026-07-31-explore-chart-builder-design.md`）中 P2 批次的"仪表盘过滤器/联动/下钻接线"部分。

## 背景与现状
- `visualize/Editor.vue`（814 行）：拖拽式仪表盘编辑器；画布 widget 全部用模拟数据渲染（`buildChartOption(w.type, w)`）；palette 的 Filters 类目（Date/Dropdown/Search/Slider/Tree）与 Interaction 页控件（`clickAction`/`crossFiltering`/`hoverTooltip`）均为装饰性 refs，无任何行为
- `visualize/List.vue`：无消费者查看页——"查看"按钮只是重新打开编辑器；已发布仪表盘无法以只读视角消费
- 真实取数路径仅存在于 Explore：`chartsApi.getData(id)` POST **无 body**，无法传过滤/下钻参数；后端查询/聚合行为未知（P1 spec 明言"真实数据聚合查询依赖后端行为"未做）
- `ChartPreview.vue` 已确立"真实优先 + 模拟回退"模式；widget 的 `chartConfigJson` 已含 `filters` 字段
- 依赖：echarts ^6.1 + vue-echarts ^8.0.1；项目不用 Pinia（P1 spec 明言"本页 refs 即可，不引入 Pinia"）

## 决策记录（已与用户逐项确认）
1. **运行时表面**：新增查看页 `/visualize/view/:id`（消费者体验）；编辑器预览弹窗复用同一共享运行时组件
2. **过滤器形态**：全局过滤器栏（Superset 式），候选维度自动取自全盘图表 dimensions 并集，无需额外配置
3. **数据管线**：混合——`getData` POST body 传 `filters`/`drill` 请求后端重新聚合；后端忽略/报错/空 → 前端对已返回 rows 做客户端过滤 → 再回退模拟数据
4. **联动范围**：点击图表数据点 → 按点击维度值过滤，作用于**同一 dataSourceId** 的其他图表；异源图表不受影响
5. **点击行为**：四种全接线（None / DetailPopup / Navigate / DrillDown），其中 DrillDown 走服务端层级聚合 + 前端回退
6. **状态 URL 化**：全局过滤器与联动状态同步到 URL 查询参数，分享链接保留筛选态

## 架构
```
src/components/DashboardRuntime.vue   # 新增：运行时中枢（状态 + 过滤器栏 + 网格 + 事件调度 + URL 同步）
src/components/DashboardChart.vue     # 新增：单图渲染器（真实取数 + 三层回退 + 点击上报）
src/views/visualize/Viewer.vue        # 新增：/visualize/view/:id 消费者查看页
src/api/charts.js                     # 改造：getData(id, body) 支持 body 参数（向后兼容）
src/views/visualize/Editor.vue        # 改造：预览 Dialog 改用 DashboardRuntime；Interaction 页控件落到 widget 配置
src/router/index.js                   # 新增 /visualize/view/:id 路由（登录保护 + 面包屑）
src/views/visualize/List.vue          # 改造："查看"按钮 → /visualize/view/:id
src/locales/{zh,en,ko,ja,zh-TW}.json  # 新增 dashboardRuntime 命名空间（约 35 键 ×5）
```

### 1. 运行时中枢 `src/components/DashboardRuntime.vue`
- props：`dashboardId`（Number/String）、`mode`（`'view' | 'preview'`）
- 职责：
  - 加载仪表盘（`dashboards.getById`）+ charts（`chartsApi.list` 关联 chartId），按 Editor `loadDashboard` 同构还原 layoutJson 与 chart 元数据
  - 持有状态：`globalFilters`（`{ field, values[] }[]`）、`crossFilters`（`{ field, value }[]`）、`drillState`（每源图下钻路径）
  - 顶部全局过滤器栏：候选维度 = 全盘图表 `dimensions` 并集；选字段 → 值源 = 已返回 rows 中该字段 distinct 值（跨含该字段图表合并）；取不到则该项禁用
  - 按 layoutJson 渲染 widget 网格（对齐现有预览 Dialog 的 CSS grid 样式）；图表 widget → DashboardChart；Rich Text/布局类 → 图标+标签原样渲染
  - 事件调度：接收 DashboardChart 的 `point-click` → 按该图 `clickAction` 执行明细弹窗 / 跳转 / 下钻；若 `crossFiltering` 开 → 同时写入 `crossFilters`（仅同源生效）
  - URL 同步：`?filters=<JSON>&cross=<JSON>` 经 `router.replace` 写回（不触发导航）；加载/刷新/分享时从 query 恢复，`try/catch` 丢弃非法/已失效字段

### 2. 单图渲染器 `src/components/DashboardChart.vue`
- props：`widget`、`globalFilters`、`crossFilters`、`drill`
- 取数：`getData(chartId, { filters: 合并后的过滤条件, drill })`
- 三层回退：
  1. 后端成功且非空 → `buildChartOption(type, { ...config, data })` 真实渲染
  2. 后端空/报错，且返回 rows 可过滤 → 前端按 filters/drill 匹配字段值过滤后再渲染；仍空 → 转 3
  3. 模拟数据渲染 + `explore.mockData` Tag
- 变更触发：watch `[globalFilters, crossFilters, drill]` → 防抖 300ms 重新取数
- 保留 rows（供明细弹窗）；渲染前保留最近一次成功 option 避免闪白
- `emit('point-click', { widget, params })` 上报点击（params 含数据点 name/dataItem 第一维度）

### 3. 消费者查看页 `src/views/visualize/Viewer.vue`
- 薄封装：`<DashboardRuntime mode="view" :dashboard-id="route.params.id" />`
- 套用现有 Layout，登录守卫自动生效；面包屑 meta 复用 viz 键

### 4. 编辑器改造 `visualize/Editor.vue`
- 预览 Dialog：现有静态 Card 网格 → `<DashboardRuntime mode="preview" :dashboard-id="dashboardId" />`
- Interaction 页控件落为每 widget 配置（随 layoutJson 保存，无需后端字段变更）：
  - `clickAction`：None/DrillDown/DetailPopup/Navigate
  - `hoverTooltip` → ECharts `tooltip.show`（默认开）
  - `crossFiltering`（每图开关，默认关）
  - `drillFields`：DrillDown 的二级维度列表（从该图可用列中选）
  - `navigateUrl`：Navigate 跳转目标（支持 `{field}` 占位插值，如 `/reports?region={region}`，新标签页打开）
- 画布编辑态保持现有模拟渲染不变（零回归风险）

### 5. 路由与列表
- 路由 `/visualize/view/:id` → Viewer.vue（登录保护）
- List.vue "查看"按钮 → `/visualize/view/:id`（编辑仍走 `/visualize/edit/:id`）

## 数据流
1. 查看页/预览加载：getById(dashboard) → layoutJson + charts 关联 → 渲染网格 → 每图 getData(chartId, {}) 首轮取数
2. 全局过滤：过滤器栏选字段/值 → globalFilters 更新 → 相关图表 watch → getData(chartId, { filters, cross }) → 渲染/回退
3. 联动：点击 A 图数据点 → crossFilters 写入 {field, value}（A 自身跳过）→ 同源 B/C 图重取数 → 再次点击同点或清除联动重置
4. 下钻：点击 → drill 状态更新 → getData(chartId, { drill }) 传后端层级聚合 → 回退链路；弹窗内面包屑可逐级返回
5. 明细弹窗：点击 → 源图 rows 按维度值匹配 → Dialog DataTable 行级明细
6. URL：状态变更 → router.replace 写 query；加载时读 query 恢复（非法丢弃）

## 错误处理
- 取数失败 → 三层回退，不阻断查看；stale-while-revalidate 保留最近成功渲染
- 过滤器值源取不到 → 该项禁用 + 占位，静默不报 toast
- 明细弹窗无匹配 → "无匹配明细"空态文案
- 查看页加载失败 → toast（复用 viz.loadFailed）+ 空态
- URL 解码失败/字段失效 → 丢弃非法部分保留合法部分

## i18n
- 新增 `dashboardRuntime` 命名空间（约 35 键 ×5 语言）：filterBar/addFilter/selectField/clearAll/filters/values/crossFilter.clear/detail.title/detail.empty/drill.breadcrumb/drill.back/view.title 等
- 复用：`explore.mockData`（模拟数据徽标）、`common`（保存/取消/确认）、`viz`（loadFailed 等）
- 键冲突规避沿用下划线后缀约定；locale 更新用 Python 批量脚本（ensure_ascii=False + 按键排序，byte-exact 校验）

## 依赖变更
- 无新增依赖（全部 PrimeVue 组件 + 既有 echarts/vue-echarts + CHART_TYPES 注册表）

## 验证
- 每完成一个步骤：`npx vite build`（预期约 6.3s 通过，仅有无害 chunk 体积警告）+ 每任务子代理评审
- 完成后验证点：
  - `/visualize/view/:id` 可访问且受登录保护
  - 过滤器栏：选维度→选值→同源图表重新取数（真实优先）；后端无响应时前端过滤生效、模拟回退有徽标
  - 联动：点击 A 图 → 同源 B/C 图过滤、异源 D 不动、A 自身不动；清除联动恢复
  - 四种 clickAction 分别验证；下钻请求带 drill body、回退链路生效、面包屑逐级返回
  - URL 分享：带 filters/cross 参数打开还原状态；非法参数被丢弃
  - 编辑器预览弹窗与查看页渲染一致
  - 5 语言切换后查看页无硬编码字符串
- 浏览器手动清单因无浏览器环境记录延期（沿用 P2 惯例）

## 范围外（本批不做）
- 服务端聚合的真实正确性（依赖后端行为，已由三层回退覆盖）
- 过滤器栏隐藏/固定等高级配置、全局过滤器字段显式配置（自动派生已覆盖）
- Pinia/全局状态库、布局拖拽调整（Editor 已有）
