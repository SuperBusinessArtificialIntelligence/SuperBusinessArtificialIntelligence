# 网格拖拽仪表盘编辑器（设计）

- 日期：2026-08-01
- 状态：已批准
- 范围：仅 `sbai-vue-startup` 的**设计画布**（`/visualize/edit/:id`）。查看/预览页（`DashboardRuntime.vue`）与后端保持零改动。

## 背景

`Editor.vue` 的画布当前是固定 600px 高度 + `overflow-hidden` 的绝对定位简易堆叠：每个控件独占一行（`col:1, w:6`），第 4 个起被裁剪、不可见、不可达。用户要求 PowerBI/Tableau 式的**网格拖拽布局**。

## 目标（v1 能力全集）

- 拖拽移动、边缘/角点缩放（`resizable.handles='all'`）
- 自动避让碰撞（`float:false`，控件互不重叠、自动下推）
- 从左侧调色板拖入新控件，按落点定位
- 删除（右键 + 现有 × 按钮）
- 单选 + 多选（ctrl/cmd+点击），多选批量：删除 / 复制
- 拖拽/缩放时的**对齐参考线**（≤5px 吸附 + 虚线）
- 画布缩放（CSS `zoom`，0.5–2.0，视图辅助、不持久化）
- 控件锁定/解锁（不可移动/缩放/被推动）
- 复制/粘贴（键盘 Ctrl+C/V、右键；粘贴即深拷贝并清 `chartId`）
- 撤销/重做（沿用现有栈，`grid.load()` 还原）
- 画布随内容增高、面板可滚动（解决原 600px 裁剪问题）

**明确不做（v1）**：置顶/置底按钮（`float:false` 下无重叠、无视觉意义；数组顺序即 z 顺序并照常持久化，未来开放 `float:true` 时再补）；多控件编组拖拽；浮层上的辅助对齐按钮组；移动端专项适配。

## 方案

采用 **gridstack.js 13.0.2**（核心库，纯 TS、零依赖）作为网格引擎 + 自建薄封装组件 + 三个自定义交互层（多选 / 对齐参考线 / 缩放）。官方 Vue 封装未发布到 npm（404），第三方 `vue-gridstack` 仅 1.0.1 且高级能力不确定，故直接使用核心库的经典集成方式（`GridStack.init()` + `grid.makeWidget()` + 事件监听）。

新增依赖：`gridstack@13`。样式：引入 `gridstack/dist/gridstack.min.css`。

## 数据模型（向后兼容）

- 每个控件保留现有字段：`col`(1-12)、`row`、`w`、`h`、`color`、`dimensions`、`metrics`、`dataSourceId`、`tableName`、`chartId`、`clickAction`、`hoverTooltip`、`crossFiltering`、`drillFields`、`navigateUrl`、`label`、`type`。
- 新增字段：`locked`（bool，默认 false）。
- z 顺序 = `canvasWidgets` 数组顺序，不新增存储字段。
- 与 gridstack 0 基坐标映射：`x = col - 1`，`y = row - 1`；`w/h` 单位一致（12 列网格，行高 70px）。
- 保存格式不变（`layoutJson` 仍序列化 `canvasWidgets`），**已存仪表盘与 `DashboardRuntime.vue` 零改动兼容**。
- 映射辅助函数：
  - `toGs(w)` → `{ id: w.id, x: w.col-1, y: w.row-1, w: w.w, h: w.h, minW: 3, minH: 2, locked: !!w.locked, noMove: !!w.locked, noResize: !!w.locked }`
  - `fromGs(node)` → 写回 `col = node.x+1, row = node.y+1, w = node.w, h = node.h`

## 组件架构

### `src/components/grid/GridCanvas.vue`（新增，纯引擎封装）

职责：渲染 `.grid-stack` 容器与控件项、初始化/同步 gridstack、转发事件。

- Props：`widgets`（控件数组）、`zoom`（number）。
- 模板：`.grid-stack` 容器内 `v-for`（`:key="w.id"`）渲染 `.grid-stack-item`，内容区复用现有渲染逻辑（图表 `VChart` / 表格占位 / 布局图标 / 富文本等），整体包进 `.grid-stack-item-content`。选中 ring、hover 删除按钮、右键 `@contextmenu.prevent` 挂在 item 上。
- `onMounted` → `grid = GridStack.init({ column:12, cellHeight:70, margin:8, float:false, animate:true, minRow:6, resizable:{ handles:'all', autoHide:true } })`（init 自动接管 DOM 中现有 `.grid-stack-item`）。
- 新增控件：父组件推入数组 → `nextTick` → `grid.makeWidget(el)`。
- 事件转发（均 emit 给父组件）：
  - `change` → 父组件把 x/y/w/h 写回对应控件
  - `dragstop` / `resizestop` → 父组件 `pushUndo()`
  - `drag` / `resize` → 交给对齐参考线逻辑
  - `dropped` → 父组件创建新控件并 `addWidget`（带落点坐标）
- `defineExpose`：`addWidget(widget)`、`removeWidget(id)`、`load(widgets)`（撤销/重做全量还原）、`setLocked(id, bool)`。
- `zoom` prop 变化时对容器元素设置 CSS `zoom`。

### `Editor.vue`（改造）

- 状态：`canvasWidgets`（不变）、`selectedIds`（Set，新增）、`selectedWidget`（computed 主选中，供右侧面板）、`zoom`（ref）、`clipboard`（ref，深拷贝+清 chartId）、`contextMenuRef`。
- `handleDrop` → 改为 gridstack `dropped` 事件创建控件（保留现有默认 w:6/h:3/配色循环/图表类型默认）。
- 撤销/重做：保留 `pushUndo()`（在新增/删除/复制/`dragstop`/`resizestop`/锁定/改色/改类型/缩放尺寸变更处调用）；撤销/重做 → 恢复深拷贝数组 + `GridCanvas.load()`。
- 多选：`toggleSelect(id, ctrl)`；空白点击清空；`selectedWidget` 取最后一个选中项。
- 复制/粘贴：`copy()` 存深拷贝（清 `chartId`）；`paste()` 生成新 id 后 `addWidget`；`duplicate()` 同粘贴。
- 键盘快捷键：Ctrl+C/V/D、Ctrl+Z/Y、Esc 清选择、Ctrl+A 全选（输入框/下拉聚焦时忽略）。
- 右键菜单（PrimeVue `ContextMenu`）：删除 / 复制 / 粘贴（有剪贴板时）/ 锁定解锁。置顶/置底不出现。
- 画布面板：`SplitterPanel` 改 `overflow-y-auto`，`.grid-stack` 随内容增高。

### 对齐参考线（并入 GridCanvas）

- 叠加层 `.grid-guides`（`absolute`、`pointer-events:none`）。
- `drag`/`resize` 事件中计算移动控件 6 条边线（left/centerX/right × top/centerY/bottom）与其它控件对应边线的像素差，`≤5px` 时吸附（写回 x/y）并渲染 2px 虚线；`dragstop`/`resizestop` 清除。
- 行内吸附由 gridstack 网格本身保证，参考线主要提供跨控件对齐反馈。

### 缩放

- 工具条 +/−/100%（0.5–2.0，步进 0.1），对 `.grid-stack` 容器施加 CSS `zoom`。仅视图辅助，不持久化。
- 依据：2026 年 Chrome/Edge/Firefox/Safari 均支持 CSS `zoom`，且 `zoom` 同时缩放布局盒与 `getBoundingClientRect`，gridstack 的 DnD 坐标计算保持一致。

### 调色板拖入

- 左侧列表项改为可拖（`draggable`），经 `GridStack.setupDragIn(el, { helper, appendTo: 'body' })` 绑定；`dropped` 事件按落点创建控件。
- 保留从「我的图表」拖入与 `route.query.id` 追加图表的现有逻辑（新控件落到 dropped 坐标或首个空位）。

## 持久化与兼容

- `saveDashboard()` 不变：仍 `JSON.stringify(canvasWidgets)` → `layoutJson`。
- `DashboardRuntime.vue` 不变：仍按 `w.row` 排序的响应式流式网格渲染。
- 已存仪表盘（含无 `col/row/w/h` 的旧数据）：加载时对缺失值兜底（`row:1, col:1, w:6, h:3`），避免渲染错位。
- 加载时对 `locked` 缺省为 `false`。

## i18n

新增词条（补 zh/en/ja/ko/zh-TW 五语言）：复制、粘贴、删除、锁定/解锁、缩放、对齐、多选提示、空画布提示等。

## 错误处理与边界

- 预览 Dialog 打开时画布不可交互（现有行为）。
- 复制粘贴控件清 `chartId`，保存时 `saveDashboard()` 自动为其新建图表记录（现有逻辑：无 `chartId` → `chartsApi.create`）。
- 空画布提示保留。
- 若运行环境不支持 CSS `zoom`（理论风险，2026 各主流浏览器均已支持），回退方案为 `transform: scale` + 修正外层尺寸；不阻塞 v1。

## 测试/验证

- 无浏览器自动化环境，验证方式：
  1. `npm run build` 通过（含类型/打包）。
  2. dev server 手动流程：拖入多控件 → 逐行下排、可滚动、无裁剪；拖拽/缩放 + 对齐吸附；多选 + 批量删除/复制；复制粘贴；锁定/解锁；撤销/重做；缩放画布；保存 → 重新加载位置保持；`DashboardRuntime.vue` 渲染不受影响；已存仪表盘兼容。
- 后端无改动，无需后端测试。

## 相关文件

- `src/views/visualize/Editor.vue`（改造画布）
- `src/components/grid/GridCanvas.vue`（新增）
- `package.json`（新增 gridstack@13）
- `src/main.js` 或 GridCanvas（引入 gridstack CSS）
- `src/locales/{zh,en,ja,ko,zh-TW}.json`（i18n 词条）
