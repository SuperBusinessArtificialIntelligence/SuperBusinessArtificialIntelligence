# 网格拖拽仪表盘编辑器 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 把 `/visualize/edit/:id` 设计画布改造成 PowerBI/Tableau 式网格拖拽布局（拖拽/缩放/碰撞/多选/对齐参考线/缩放/锁定/复制粘贴/撤销）。

**Architecture:** 用 gridstack.js 13 核心库 + 自建 `GridCanvas.vue` 薄封装（DOM 驱动：Vue 渲染 `.grid-stack-item` 并绑定 `gs-*` 属性，gridstack 接管几何），`Editor.vue` 持有控件状态/选择/撤销/右键菜单，通过 scoped slot 提供控件内容渲染。查看/预览页与后端零改动。

**Tech Stack:** Vue 3.4 · PrimeVue 4（组件自动导入）· Tailwind · ECharts · gridstack@13.0.2 · Vite 5

## Global Constraints

- 前端工作目录：`/Users/caosunliu/Documents/Super Business Artificial Intelligence/sbai-vue-startup`（下文所有命令均在该目录执行，简称 FE）
- 构建命令：`npm run build`，期望 `vite v5.3.1 building for production...` + `✓ built in ...`，无报错
- **本项目无 git 仓库**，所有任务末尾的验证步骤**不执行 git commit**
- 新增依赖固定 `gridstack@13.0.2`（可 `npm i gridstack@13` 取 13.x latest）
- gridstack CSS：组件内 `import 'gridstack/dist/gridstack.min.css'`，全局生效
- Vue 模板中 `gs-*` 为普通属性绑定（Vue 会设置未知属性），`locked` 用 `:gs-locked="w.locked ? 'true' : undefined"`（undefined 时不渲染属性）
- 控件数据模型向后兼容：`col`(1-12) = gridstack `x+1`，`row` = `y+1`，`w/h` 单位一致；新增 `locked`(bool)。`layoutJson` 保存格式不变
- 坐标映射：`toGs(w) = { id, x: col-1, y: row-1, w, h, minW: 3, minH: 2, locked, noMove, noResize }`
- gridstack 事件签名（v13 实测）：`change/added/removed` → `(event, nodes[])`；`drag/dragstop/resize/resizestop` → `(event, el)`（node 取 `el.gridstackNode`）；`dropped` → `(event, previousNode, newNode)`
- 对齐吸附用 `grid.update(el, {x,y})` 实现（gridstack 的 onDrag 每次从元素 rect 重算位置，吸附可持续）；若手动验证发现抖动，降级为仅显示参考线不吸附（代码注释注明）
- i18n 词条需补 zh/en/ja/ko/zh-TW 五语言，`t()` 对缺失词条回退为 key 本身
- PrimeVue 4 组件（Button/ContextMenu/Toolbar/Divider 等）自动导入，无需手动 import

---

### Task 1: 安装 gridstack 依赖

**Files:**
- Modify: `package.json`（经 `npm i` 自动写入）
- 无代码改动

- [ ] **Step 1: 安装依赖**

Run（工作目录 FE）：`npm i gridstack@13`
Expected: 依赖写入 package.json，`node_modules/gridstack/` 存在，版本 `13.0.2`

- [ ] **Step 2: 验证构建**

Run: `npm run build`
Expected: `✓ built in ...`，无报错

---

### Task 2: 新建 GridCanvas.vue 网格引擎封装

自包含组件：渲染 `.grid-stack` 容器 + 控件项（`gs-*` 属性绑定）、初始化 gridstack、转发事件、暴露命令、控件选中高亮、hover 删除按钮、对齐参考线叠加层与缩放包装（本次实现骨架与引擎，对齐线/缩放逻辑一并写入）。

**Files:**
- Create: `src/components/grid/GridCanvas.vue`

**Interfaces:**
- Props: `widgets: Array`（控件对象，含 col/row/w/h/locked）、`zoom: Number`（默认 1）、`selectedIds: Set`
- Emits:
  - `change({ id, col, row, w, h })` — 任一控件几何变化写回
  - `dragstop` / `resizestop` — 交互结束（父组件入撤销栈）
  - `dropped({ x, y })` — 外部元素（调色板）拖入，x/y 为 0 基网格坐标
  - `item-click(w, event)` / `context-menu(w, event)` / `canvas-click` / `delete(id)`
- Expose（后续任务调用）:
  - `addWidget(widget)` — Vue 渲染后 `makeWidget` 接管该控件 DOM
  - `removeWidget(id)` — 注销节点（removeDOM=false, triggerEvent=false）
  - `applyLayout(widgets)` — 全量对账（删除失效节点/更新位置/接管新增），撤销重做/加载用
  - `setLocked(id, locked)`
- 内容由父组件经 scoped slot `#content="{ widget }"` 提供

- [ ] **Step 1: 创建组件**

创建 `src/components/grid/GridCanvas.vue`，内容如下（完整代码）：

```vue
<template>
    <div ref="wrapEl" class="grid-canvas-wrap overflow-auto relative" style="min-height: 420px">
        <div ref="gridEl" class="grid-stack" :style="gridStyle" @click.self="emit('canvas-click')">
            <div
                v-for="w in widgets"
                :key="w.id"
                class="grid-stack-item widget-canvas-item"
                :gs-id="String(w.id)"
                :gs-x="Math.max(0, (w.col ?? 1) - 1)"
                :gs-y="Math.max(0, (w.row ?? 1) - 1)"
                :gs-w="w.w || 6"
                :gs-h="w.h || 3"
                :gs-min-w="MIN_W"
                :gs-min-h="MIN_H"
                :gs-locked="w.locked ? 'true' : undefined"
                :class="{ 'item-selected': selectedIds.has(w.id) }"
                @mouseenter="hoveredId = w.id"
                @mouseleave="hoveredId = null"
                @contextmenu.prevent.stop="emit('context-menu', w, $event)"
            >
                <div class="grid-stack-item-content" @click.stop="emit('item-click', w, $event)">
                    <slot name="content" :widget="w"></slot>
                </div>
                <Button
                    v-if="hoveredId === w.id"
                    icon="pi pi-times"
                    severity="danger"
                    rounded
                    text
                    size="small"
                    class="absolute -top-2 -right-2 z-20"
                    @click.stop="emit('delete', w.id)"
                />
            </div>
            <div v-for="g in guides" :key="g.id" class="grid-guide" :class="g.dir" :style="g.style"></div>
        </div>
    </div>
</template>

<script setup>
import { ref, nextTick, watch, onMounted, onBeforeUnmount } from 'vue';
import { GridStack } from 'gridstack';
import 'gridstack/dist/gridstack.min.css';

const props = defineProps({
    widgets: { type: Array, default: () => [] },
    zoom: { type: Number, default: 1 },
    selectedIds: { type: Object, default: () => new Set() }
});

const emit = defineEmits(['change', 'dragstop', 'resizestop', 'dropped', 'item-click', 'context-menu', 'canvas-click', 'delete']);

const wrapEl = ref(null);
const gridEl = ref(null);
const hoveredId = ref(null);
const guides = ref([]);
const gridStyle = ref({});

const MIN_W = 3;
const MIN_H = 2;
const SNAP_PX = 5;

let grid = null;
let snapBestX = null;
let snapBestY = null;

function toGs(w) {
    return {
        id: String(w.id),
        x: Math.max(0, (w.col ?? 1) - 1),
        y: Math.max(0, (w.row ?? 1) - 1),
        w: w.w || 6,
        h: w.h || 3,
        minW: MIN_W,
        minH: MIN_H,
        locked: !!w.locked,
        noMove: !!w.locked,
        noResize: !!w.locked
    };
}

function initGrid() {
    grid = GridStack.init(
        {
            column: 12,
            cellHeight: 70,
            margin: 8,
            float: false,
            animate: true,
            minRow: 6,
            acceptWidgets: '.widget-palette-item',
            resizable: { handles: 'all', autoHide: true }
        },
        gridEl.value
    );
    grid.on('change', (event, nodes) => {
        nodes.forEach((n) => emit('change', { id: n.id, col: n.x + 1, row: n.y + 1, w: n.w, h: n.h }));
    });
    grid.on('drag', (event, el) => handleMoving(el));
    grid.on('resize', (event, el) => handleMoving(el));
    grid.on('dragstop', () => {
        emit('dragstop');
        clearGuides();
    });
    grid.on('resizestop', () => {
        emit('resizestop');
        clearGuides();
    });
    grid.on('dropped', (event, previousNode, newNode) => {
        if (!newNode) return;
        const x = newNode.x ?? 0;
        const y = newNode.y ?? 0;
        if (newNode.el) grid.removeWidget(newNode.el, true, false);
        emit('dropped', { x, y });
    });
    nextTick(syncZoom);
}

function handleMoving(el) {
    const node = el.gridstackNode;
    if (!node) return;
    const others = props.widgets.filter((w) => String(w.id) !== String(node.id));
    if (!others.length) {
        clearGuides();
        return;
    }
    const cellW = grid.cellWidth();
    const cellH = grid.getCellHeight(true);
    const mine = {
        left: node.x * cellW,
        centerX: (node.x + node.w / 2) * cellW,
        right: (node.x + node.w) * cellW,
        top: node.y * cellH,
        centerY: (node.y + node.h / 2) * cellH,
        bottom: (node.y + node.h) * cellH
    };
    snapBestX = null;
    snapBestY = null;
    others.forEach((o) => {
        const theirs = {
            left: (o.col - 1) * cellW,
            centerX: (o.col - 1 + (o.w || 1) / 2) * cellW,
            right: (o.col - 1 + (o.w || 1)) * cellW,
            top: (o.row - 1) * cellH,
            centerY: (o.row - 1 + (o.h || 1) / 2) * cellH,
            bottom: (o.row - 1 + (o.h || 1)) * cellH
        };
        ['left', 'centerX', 'right'].forEach((k) => {
            const d = Math.abs(mine[k] - theirs[k]);
            if (d <= SNAP_PX && (!snapBestX || d < snapBestX.d)) snapBestX = { px: theirs[k], d };
        });
        ['top', 'centerY', 'bottom'].forEach((k) => {
            const d = Math.abs(mine[k] - theirs[k]);
            if (d <= SNAP_PX && (!snapBestY || d < snapBestY.d)) snapBestY = { px: theirs[k], d };
        });
    });
    const list = [];
    const opt = {};
    if (snapBestX) {
        opt.x = Math.round(snapBestX.px / cellW);
        list.push({ id: 'gx', dir: 'v', style: { left: snapBestX.px + 'px', top: '0px', height: '100%', width: '2px' } });
    }
    if (snapBestY) {
        opt.y = Math.round(snapBestY.px / cellH);
        list.push({ id: 'gy', dir: 'h', style: { top: snapBestY.px + 'px', left: '0px', width: '100%', height: '2px' } });
    }
    guides.value = list;
    if (opt.x !== undefined || opt.y !== undefined) {
        const nx = opt.x ?? node.x;
        const ny = opt.y ?? node.y;
        if (nx !== node.x || ny !== node.y) grid.update(el, { x: nx, y: ny });
    }
}

function clearGuides() {
    guides.value = [];
    snapBestX = null;
    snapBestY = null;
}

function syncZoom() {
    if (!wrapEl.value || !gridEl.value) return;
    const z = props.zoom;
    const natW = gridEl.value.scrollWidth || gridEl.value.offsetWidth;
    const natH = gridEl.value.scrollHeight || gridEl.value.offsetHeight;
    wrapEl.value.style.width = z === 1 ? '100%' : Math.round(natW * z) + 'px';
    wrapEl.value.style.height = z === 1 ? 'auto' : Math.round(natH * z) + 'px';
    gridStyle.value = z === 1 ? {} : { transform: `scale(${z})`, transformOrigin: '0 0' };
}

watch(
    () => [props.zoom, props.widgets.length],
    () => nextTick(syncZoom)
);

onMounted(initGrid);
onBeforeUnmount(() => {
    if (grid) grid.destroy(false);
});

defineExpose({
    addWidget(widget) {
        nextTick(() => {
            const el = gridEl.value && gridEl.value.querySelector(`[gs-id="${widget.id}"]`);
            if (el && grid) {
                if (!el.gridstackNode) grid.makeWidget(el, toGs(widget));
                else grid.update(el, toGs(widget));
            }
        });
    },
    removeWidget(id) {
        const el = gridEl.value && gridEl.value.querySelector(`[gs-id="${id}"]`);
        if (el && grid) grid.removeWidget(el, false, false);
    },
    applyLayout(widgets) {
        nextTick(() => {
            if (!grid || !gridEl.value) return;
            const ids = new Set(widgets.map((w) => String(w.id)));
            [...grid.engine.nodes].forEach((n) => {
                if (!n.el || !n.el.isConnected || !ids.has(String(n.id))) grid.removeWidget(n.el, false, false);
            });
            gridEl.value.querySelectorAll('.grid-stack-item').forEach((el) => {
                const id = el.getAttribute('gs-id');
                const w = widgets.find((x) => String(x.id) === id);
                if (!w) return;
                if (!el.gridstackNode) grid.makeWidget(el, toGs(w));
                else grid.update(el, toGs(w));
            });
            nextTick(syncZoom);
        });
    },
    setLocked(id, locked) {
        const el = gridEl.value && gridEl.value.querySelector(`[gs-id="${id}"]`);
        if (el && grid) grid.update(el, { locked: !!locked, noMove: !!locked, noResize: !!locked });
    }
});
</script>

<style lang="scss" scoped>
.item-selected .grid-stack-item-content {
    box-shadow: inset 0 0 0 2px var(--p-primary-color);
}
.grid-guide {
    position: absolute;
    background: var(--p-primary-color);
    opacity: 0.85;
    z-index: 30;
    pointer-events: none;
}
.grid-guide.v {
    top: 0;
}
.grid-guide.h {
    left: 0;
}
</style>
```

- [ ] **Step 2: 验证构建**

Run: `npm run build`
Expected: 构建成功。组件暂未被引用，仅验证可编译。

---

### Task 3: Editor.vue 接入网格画布（基础可用）

替换原绝对定位画布为 GridCanvas；接入事件（change 写回 / dragstop 入栈 / dropped 建控件 / 选择 / 删除 / 空画布清选择）；调色板拖入改走 gridstack dropped；加载仪表盘时补默认字段并 applyLayout；画布面板可滚动。撤销/重做改走 applyLayout。

**Files:**
- Modify: `src/views/visualize/Editor.vue`

- [ ] **Step 1: 脚本区改动（imports / 状态 / 工具函数）**

在 `<script setup>` 顶部 import 区加入：

```js
import GridCanvas from '@/components/grid/GridCanvas.vue';
```

新增状态与工具函数（放在 `selectedWidget` 相关声明附近；**删除原 `const selectedWidget = ref(null);` 声明**，改为 computed，覆盖原 ref 的所有引用）：

```js
const gridCanvasRef = ref(null);
const selectedIds = ref(new Set());
const zoom = ref(1);
const clipboard = ref(null);

const selectedWidget = computed(() => {
    const arr = canvasWidgets.value.filter((w) => selectedIds.value.has(w.id));
    return arr[arr.length - 1] || null;
});

function createWidget(src, col, row) {
    const id = Date.now() + Math.floor(Math.random() * 1000);
    return {
        id,
        label: src.name || src.label,
        type: src.chartType || src.type || src.name,
        col: col || 1,
        row: row || 1,
        w: 6,
        h: 3,
        color: widgetColors[canvasWidgets.value.length % widgetColors.length],
        dimensions: [...(src.dimensions || [])],
        metrics: [...(src.metrics || [])],
        dataSourceId: src.dataSourceId ?? null,
        tableName: src.chartConfig?.tableName ?? src.tableName ?? null,
        chartId: src.chartId ?? null,
        clickAction: 'None',
        hoverTooltip: true,
        crossFiltering: false,
        drillFields: [],
        navigateUrl: '',
        locked: false
    };
}

function onGridChange({ id, col, row, w, h }) {
    const wdg = canvasWidgets.value.find((x) => String(x.id) === String(id));
    if (!wdg) return;
    wdg.col = col;
    wdg.row = row;
    wdg.w = w;
    wdg.h = h;
}

function onGridDropped({ x, y }) {
    if (!draggedItem.value) return;
    pushUndo();
    const w = createWidget(draggedItem.value, x + 1, y + 1);
    canvasWidgets.value.push(w);
    selectedIds.value = new Set([w.id]);
    selectedChartType.value = w.type;
    nextTick(() => gridCanvasRef.value.addWidget(w));
    draggedItem.value = null;
    toast.add({ severity: 'success', summary: t('viz.added'), detail: t('viz.addedToCanvas', { label: w.label }), life: 2000 });
}

function onGridItemClick(w, e) {
    if (e.ctrlKey || e.metaKey) {
        const s = new Set(selectedIds.value);
        if (s.has(w.id)) s.delete(w.id);
        else s.add(w.id);
        selectedIds.value = s;
    } else {
        selectedIds.value = new Set([w.id]);
    }
    selectedChartType.value = w.type;
}

function clearSelection() {
    selectedIds.value = new Set();
}

function removeWidget(id) {
    const w = canvasWidgets.value.find((x) => x.id === id);
    if (!w) return;
    pushUndo();
    canvasWidgets.value = canvasWidgets.value.filter((x) => x.id !== id);
    const s = new Set(selectedIds.value);
    s.delete(id);
    selectedIds.value = s;
    if (gridCanvasRef.value) gridCanvasRef.value.removeWidget(id);
}

function handleDragStart(item, e) {
    draggedItem.value = item;
    if (e && e.dataTransfer) {
        e.dataTransfer.setData('text/plain', item.name || item.label || '');
        e.dataTransfer.effectAllowed = 'copy';
    }
}
```

删除原 `handleDrop` 与 `handleDragOver` 函数（不再使用），保留 `selectWidget`（改为调用 `onGridItemClick` 语义）或删除——模板不再直接使用，删除即可。

- [ ] **Step 2: 撤销/重做改为 applyLayout**

把 `undoAction` / `redoAction` 函数体替换为：

```js
function undoAction() {
    if (undoStack.value.length === 0) {
        toast.add({ severity: 'warn', summary: t('viz.undo'), detail: t('viz.nothingToUndo'), life: 2000 });
        return;
    }
    redoStack.value.push(JSON.parse(JSON.stringify(canvasWidgets.value)));
    canvasWidgets.value = undoStack.value.pop();
    selectedIds.value = new Set();
    nextTick(() => gridCanvasRef.value && gridCanvasRef.value.applyLayout(canvasWidgets.value));
}

function redoAction() {
    if (redoStack.value.length === 0) {
        toast.add({ severity: 'warn', summary: t('viz.redo'), detail: t('viz.nothingToRedo'), life: 2000 });
        return;
    }
    undoStack.value.push(JSON.parse(JSON.stringify(canvasWidgets.value)));
    canvasWidgets.value = redoStack.value.pop();
    selectedIds.value = new Set();
    nextTick(() => gridCanvasRef.value && gridCanvasRef.value.applyLayout(canvasWidgets.value));
}
```

- [ ] **Step 3: loadDashboard 补默认字段 + applyLayout**

在 `loadDashboard` 的 `canvasWidgets.value.forEach(...)` 回调内（现有字段兜底处）追加：

```js
w.col = w.col ?? 1;
w.row = w.row ?? 1;
w.w = w.w || 6;
w.h = w.h || 3;
w.locked = !!w.locked;
```

在该函数 `forEach` 结束后追加：

```js
nextTick(() => gridCanvasRef.value && gridCanvasRef.value.applyLayout(canvasWidgets.value));
```

同时在 `route.query.id` 追加图表分支（`onMounted` 内 line ~241）：widget 对象追加字段 `locked: false`；**把 `selectedWidget.value = widget;` 改为 `selectedIds.value = new Set([widget.id]);`**（`selectedWidget` 已是 computed，直接赋值会抛错）。

- [ ] **Step 4: 模板画布替换**

把中面板 `SplitterPanel` 内整个带网格背景的 `<div ... @drop="handleDrop" @dragover="handleDragOver" ...>` 块（含其内部全部内容，含 `v-for="w in canvasWidgets"` 与空画布提示）替换为：

```vue
<div class="h-full overflow-auto">
    <GridCanvas
        ref="gridCanvasRef"
        :widgets="canvasWidgets"
        :zoom="zoom"
        :selected-ids="selectedIds"
        @change="onGridChange"
        @dragstop="pushUndo"
        @resizestop="pushUndo"
        @dropped="onGridDropped"
        @item-click="onGridItemClick"
        @context-menu="openContextMenu"
        @delete="removeWidget"
        @canvas-click="clearSelection"
    >
        <template #content="{ widget: w }">
            <template v-if="isChartWidget(w)">
                <div class="flex flex-col h-full">
                    <div class="flex-1 min-h-0 p-1">
                        <VChart v-if="buildChartOption(w.type, w)" :option="buildChartOption(w.type, w)" autoresize style="height: 100%; width: 100%" />
                        <div v-else-if="w.type === 'Table'" class="h-full flex flex-col p-1 overflow-auto">
                            <table class="w-full text-xs border-collapse">
                                <thead>
                                    <tr>
                                        <th v-for="d in (w.dimensions?.length ? w.dimensions : [t('viz.dimension')])" :key="d" class="border border-surface-300 px-2 py-1 bg-surface-100 text-left font-medium">{{ d }}</th>
                                        <th v-for="m in (w.metrics?.length ? w.metrics : [t('viz.value')])" :key="m" class="border border-surface-300 px-2 py-1 bg-surface-100 text-left font-medium">{{ m }}</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <tr v-for="i in 5" :key="i">
                                        <td v-for="d in (w.dimensions?.length ? w.dimensions : [t('viz.dimension')])" :key="d" class="border border-surface-300 px-2 py-1">{{ d }} {{ i }}</td>
                                        <td v-for="m in (w.metrics?.length ? w.metrics : [t('viz.value')])" :key="m" class="border border-surface-300 px-2 py-1">{{ (i * 13 + i * 7) }}</td>
                                    </tr>
                                </tbody>
                            </table>
                        </div>
                        <div v-else class="h-full flex flex-col items-center justify-center">
                            <span class="text-2xl font-bold" :style="{ color: w.color }">{{ w.metrics?.[0] || '—' }}</span>
                            <span class="text-xs text-surface-400 mt-1">{{ w.dimensions?.join(', ') || '' }}</span>
                        </div>
                    </div>
                    <div class="text-xs font-medium text-center px-1 py-0.5 truncate" :style="{ color: w.color, backgroundColor: w.color + '08' }">
                        {{ w.label }}
                    </div>
                </div>
            </template>
            <template v-else>
                <div class="flex flex-col items-center justify-center h-full w-full">
                    <i :class="[typeIconMap[w.type] || 'pi pi-question', 'text-2xl mb-1']" :style="{ color: w.color }"></i>
                    <span class="text-xs font-medium px-1 truncate max-w-full text-center" :style="{ color: w.color }">{{ w.label }}</span>
                </div>
            </template>
        </template>
    </GridCanvas>
</div>
```

注意：`openContextMenu` 将在 Task 5 实现，本任务先留一个空占位函数避免引用报错：

```js
function openContextMenu(w, e) {}
```

- [ ] **Step 5: 调色板项加拖拽标记**

在左侧 `AccordionContent` 的 `.grid-cols-2` 网格内控件项 div 上（现有 `class="flex flex-col items-center gap-1 p-2 rounded ..."`），追加 class、`data-gs-widget` 与事件传参：

```vue
<div
    v-for="item in cat.items"
    :key="item.chartId || item.name"
    class="flex flex-col items-center gap-1 p-2 rounded cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-700 transition-colors text-xs widget-palette-item"
    :data-gs-widget="JSON.stringify({ w: 6, h: 3, minW: 3, minH: 2 })"
    draggable="true"
    @dragstart="handleDragStart(item, $event)"
>
```

- [ ] **Step 6: 验证构建**

Run: `npm run build`
Expected: 构建成功。

- [ ] **Step 7: 手动验证基础能力**

Run: `npm run dev`（若未运行）→ 打开 `http://localhost:5173/visualize/edit/new`
- 从左侧图表区拖入 4 个控件 → 逐行自动下排、无重叠、第 4 个仍可见且中面板可滚动
- 拖拽/缩放到任意位置，画布随内容增高
- 点击控件出现选中框；hover 出现右上角 ×，点击删除
- 点击空白画布清空选中
- 点保存 → 刷新页面 → 位置保持不变（`loadDashboard` + `applyLayout`）
- 撤销/重做按钮可用

---

### Task 4: 多选 + 批量工具栏 + 键盘操作

**Files:**
- Modify: `src/views/visualize/Editor.vue`

- [ ] **Step 1: 批量操作函数**

在脚本区追加：

```js
function deleteSelected() {
    [...selectedIds.value].forEach((id) => removeWidget(id));
}

function duplicateSelected() {
    const src = [...canvasWidgets.value].filter((w) => selectedIds.value.has(w.id));
    if (!src.length) return;
    pushUndo();
    src.forEach((w) => addWidgetFromClone(w));
}

function addWidgetFromClone(src) {
    const id = Date.now() + Math.floor(Math.random() * 1000);
    const copy = { ...src, id, chartId: null };
    canvasWidgets.value.push(copy);
    if (gridCanvasRef.value) gridCanvasRef.value.addWidget(copy);
    selectedIds.value = new Set([copy.id]);
}

function selectAllWidgets() {
    selectedIds.value = new Set(canvasWidgets.value.map((w) => w.id));
}
```

- [ ] **Step 2: 键盘快捷键**

在脚本区追加全局 keydown 处理，并在 `onMounted` 开头注册、`onBeforeUnmount` 注销：

```js
function onKeydown(e) {
    const tag = (e.target.tagName || '').toLowerCase();
    const typing = tag === 'input' || tag === 'textarea' || tag === 'select' || e.target.isContentEditable;
    if (typing) return;
    const mod = e.ctrlKey || e.metaKey;
    const k = e.key.toLowerCase();
    if (mod && k === 'z') {
        e.preventDefault();
        if (e.shiftKey) redoAction();
        else undoAction();
        return;
    }
    if (mod && k === 'y') {
        e.preventDefault();
        redoAction();
        return;
    }
    if (mod && k === 'c') {
        copySelectedWidgets();
        return;
    }
    if (mod && k === 'v') {
        e.preventDefault();
        pasteWidgets();
        return;
    }
    if (mod && k === 'd') {
        e.preventDefault();
        duplicateSelected();
        return;
    }
    if (mod && k === 'a') {
        e.preventDefault();
        selectAllWidgets();
        return;
    }
    if (e.key === 'Escape') {
        clearSelection();
        return;
    }
    if ((e.key === 'Delete' || e.key === 'Backspace') && selectedIds.value.size) {
        e.preventDefault();
        deleteSelected();
    }
}
```

`copySelectedWidgets` / `pasteWidgets` 在 Task 5 定义，本任务先加空占位：

```js
function copySelectedWidgets() {}
function pasteWidgets() {}
```

在 `onMounted` 内（任意处）加：

```js
window.addEventListener('keydown', onKeydown);
```

新增 `onBeforeUnmount`：

```js
onBeforeUnmount(() => {
    window.removeEventListener('keydown', onKeydown);
});
```

（需从 `vue` import 中补充 `onBeforeUnmount`。）

- [ ] **Step 3: 批量工具栏**

在画布外层容器（GridCanvas 外包的那层 `<div class="h-full overflow-auto">`）改为 `relative`，并在其中、GridCanvas 之前加入（`selectedIds.size > 1` 时显示）：

```vue
<div v-if="selectedIds.size > 1" class="absolute top-2 left-1/2 -translate-x-1/2 z-30 flex items-center gap-2 px-3 py-1.5 bg-surface-0 dark:bg-surface-800 shadow-lg rounded-lg border border-surface-200 dark:border-surface-700">
    <span class="text-xs text-surface-500">{{ selectedIds.size }}</span>
    <Button :label="t('viz.duplicate')" icon="pi pi-copy" size="small" severity="secondary" @click="duplicateSelected" />
    <Button :label="t('viz.delete')" icon="pi pi-trash" size="small" severity="danger" outlined @click="deleteSelected" />
</div>
```

- [ ] **Step 4: 验证构建**

Run: `npm run build`
Expected: 构建成功。

- [ ] **Step 5: 手动验证**

- 拖入 3 个控件，ctrl/cmd+点击选中多个 → 顶部批量工具栏出现
- 批量删除 / 批量复制（各生成带新 id 的副本，原位置附近自动避让）
- Ctrl+A 全选、Esc 清空、Delete 删除选中、Ctrl+Z/Y 撤销重做（含几何还原）
- 在输入框（如标题）中按 Ctrl+A / Ctrl+Z 不应触发画布操作

---

### Task 5: 右键菜单 + 复制/粘贴/复制副本 + 锁定

**Files:**
- Modify: `src/views/visualize/Editor.vue`

- [ ] **Step 1: 菜单相关状态与函数**

在脚本区追加（替换 Task 4 的 `copySelectedWidgets` / `pasteWidgets` 空占位与 Task 3 的 `openContextMenu` 空占位）：

```js
const contextMenu = ref();
const contextMenuItems = ref([]);

function copySelectedWidgets() {
    const src = [...canvasWidgets.value].filter((w) => selectedIds.value.has(w.id));
    if (!src.length) return;
    clipboard.value = JSON.parse(JSON.stringify(src)).map((w) => {
        delete w.chartId;
        delete w.id;
        return w;
    });
    toast.add({ severity: 'info', summary: t('viz.copy'), detail: t('viz.copied'), life: 2000 });
}

function pasteWidgets() {
    if (!clipboard.value?.length) return;
    pushUndo();
    clipboard.value.forEach((w) => addWidgetFromClone(w));
    toast.add({ severity: 'success', summary: t('viz.paste'), detail: t('viz.pasted'), life: 2000 });
}

function toggleLock(w) {
    pushUndo();
    w.locked = !w.locked;
    if (gridCanvasRef.value) gridCanvasRef.value.setLocked(w.id, w.locked);
}

function openContextMenu(w, e) {
    const isLocked = !!w.locked;
    contextMenuItems.value = [
        { label: t('viz.copy'), icon: 'pi pi-copy', command: () => { selectedIds.value = new Set([w.id]); copySelectedWidgets(); } },
        { label: t('viz.paste'), icon: 'pi pi-clipboard', disabled: !clipboard.value?.length, command: () => pasteWidgets() },
        { label: t('viz.duplicate'), icon: 'pi pi-copy', command: () => { selectedIds.value = new Set([w.id]); duplicateSelected(); } },
        { separator: true },
        { label: isLocked ? t('viz.unlock') : t('viz.lock'), icon: isLocked ? 'pi pi-lock-open' : 'pi pi-lock', command: () => toggleLock(w) },
        { separator: true },
        { label: t('viz.delete'), icon: 'pi pi-trash', command: () => removeWidget(w.id) }
    ];
    contextMenu.value.show(e);
}
```

- [ ] **Step 2: 模板加入 ContextMenu**

在模板根部（`.card` 内任意位置）加入：

```vue
<ContextMenu ref="contextMenu" :model="contextMenuItems" />
```

- [ ] **Step 3: 验证构建**

Run: `npm run build`
Expected: 构建成功。

- [ ] **Step 4: 手动验证**

- 右键控件 → 菜单弹出：复制/粘贴/复制副本/锁定/删除
- 复制 → 粘贴：新控件生成且不共享原图表（保存后是独立图表记录）
- 锁定控件后：不可拖拽/缩放/被碰撞推动，锁图标可见
- 解锁恢复可编辑
- Ctrl+C / Ctrl+V / Ctrl+D 快捷键与右键等效

---

### Task 6: 对齐参考线与吸附

对齐线与吸附逻辑已在 Task 2 的 GridCanvas 中实现（`handleMoving`），本任务为**验证与降级决策**。若验证发现 `grid.update` 在拖拽中造成抖动/闪烁，按 Step 3 降级。

**Files:**
- Modify（可选降级）: `src/components/grid/GridCanvas.vue`

- [ ] **Step 1: 手动验证吸附与参考线**

Run: `npm run dev` → 编辑页拖入 2 个控件
- 拖动 A 使其左边线靠近 B 左边线（5px 内）→ 出现蓝色虚线 + A 吸附对齐
- 顶部/中心/底部同理；缩放时右/下边缘对齐有效
- 拖动到不对齐位置 → 参考线消失、无吸附
- 松手后参考线清除

- [ ] **Step 2: 记录结果**

若 Step 1 全部符合预期 → 本任务完成，进入 Task 7。
若出现抖动/闪烁/位置跳跃 → 执行 Step 3。

- [ ] **Step 3: 降级为仅视觉参考线**

把 `handleMoving` 中构造吸附的部分替换为仅显示参考线、不写回位置：

```js
    guides.value = list;
    // 降级模式：仅显示参考线，不调用 grid.update 吸附（避免拖拽抖动）
```

即删除 `if (opt.x !== undefined || opt.y !== undefined) { ... grid.update(...) }` 整块，保留 `guides.value = list`。然后重新构建并复测 Step 1（吸附不再生效，参考线保留）。

---

### Task 7: 画布缩放工具条

**Files:**
- Modify: `src/views/visualize/Editor.vue`

- [ ] **Step 1: 工具条按钮**

在顶部 `Toolbar` 的 `#end` 模板中、撤销/重做按钮之后加入：

```vue
<Divider layout="vertical" />
<Button icon="pi pi-minus" text rounded severity="secondary" :disabled="zoom <= 0.5" @click="zoom = Math.max(0.5, Math.round((zoom - 0.1) * 10) / 10)" />
<Button :label="Math.round(zoom * 100) + '%'" text severity="secondary" @click="zoom = 1" />
<Button icon="pi pi-plus" text rounded severity="secondary" :disabled="zoom >= 2" @click="zoom = Math.min(2, Math.round((zoom + 0.1) * 10) / 10)" />
```

（`zoom` ref 已在 Task 3 声明。）

- [ ] **Step 2: 验证构建**

Run: `npm run build`
Expected: 构建成功。

- [ ] **Step 3: 手动验证**

- 50% / 100% / 200% 缩放，画布整体缩放、滚动条随缩放尺寸出现
- 200% 下拖拽控件位置仍准确（不偏移）——gridstack 通过 transform 探测自动补偿
- 缩放不持久化：保存重载后仍 100%

---

### Task 8: i18n 词条（五语言）

**Files:**
- Modify: `src/locales/zh.json`, `src/locales/en.json`, `src/locales/ja.json`, `src/locales/ko.json`, `src/locales/zh-TW.json`

- [ ] **Step 1: 在每个 locale 的 `viz` 区块追加词条**

在 `viz` 对象内（与现有 `viz.save` 等同级）追加以下 key：

| key | zh | en | ja | ko | zh-TW |
|---|---|---|---|---|---|
| copy | 复制 | Copy | コピー | 복사 | 複製 |
| paste | 粘贴 | Paste | 貼り付け | 붙여넣기 | 貼上 |
| duplicate | 复制副本 | Duplicate | 複製 | 복제 | 複製副本 |
| delete | 删除 | Delete | 削除 | 삭제 | 刪除 |
| lock | 锁定 | Lock | ロック | 잠금 | 鎖定 |
| unlock | 解锁 | Unlock | ロック解除 | 잠금 해제 | 解鎖 |
| copied | 已复制 | Copied | コピーしました | 복사됨 | 已複製 |
| pasted | 已粘贴 | Pasted | 貼り付けました | 붙여넣기 완료 | 已貼上 |

若某语言文件已有同名 key（如 `delete`），以现有值为准，不重复添加。

- [ ] **Step 2: 校验 JSON 并构建**

Run（FE）: `node -e "['zh','en','ja','ko','zh-TW'].forEach(l=>JSON.parse(require('fs').readFileSync('src/locales/'+l+'.json')))" && npm run build`
Expected: 无 JSON 解析报错，构建成功。

---

### Task 9: 全量回归验证

**Files:**
- 无代码改动（仅验证）

- [ ] **Step 1: 后端与前端就绪**

- 后端（`/Users/caosunliu/Documents/Super Business Artificial Intelligence/sbai-ai-startup`）运行中：`curl -s http://localhost:8080/api/v1/datasources/types` 返回 44 类型
- 前端 `npm run dev` 运行中（:5173）

- [ ] **Step 2: 回归清单逐项验证**

1. 新建仪表盘：拖入 2 图表 + 1 布局（Title）→ 自动排布无重叠、可拖拽/缩放/对齐吸附
2. 多选 2 控件 → 批量复制副本 → Ctrl+D 复制、Ctrl+C/V 复制粘贴
3. 锁定一个控件 → 拖拽/缩放被禁用、不被推动；解锁恢复
4. 撤销/重做贯穿以上操作，几何与存在性均正确还原
5. 缩放 50%/200% 拖拽位置准确
6. 保存 → 新建图表记录成功；`GET /api/v1/dashboards/:id` 的 layoutJson 含 col/row/w/h/locked；刷新页面位置一致
7. 用「我的图表」项拖入已保存图表 → 生成带 chartId 的控件；其「复制副本」保存后产生**独立**新图表记录（`/api/v1/charts` 数量 +1）
8. 从图表页「添加到仪表盘」路由（`?id=`）跳转 → 控件正常入画布
9. 查看/预览页（`DashboardRuntime.vue`）渲染不受影响：`/visualize/view/:id`、预览 Dialog 图表正常
10. 兼容旧数据：任一历史 layoutJson 无 col/row/w/h 的仪表盘打开不报错、控件兜底到 row1/col1/w6/h3
11. 构建：`npm run build` 通过

- [ ] **Step 3: 完成确认**

全部通过后标记本计划完成。若有失败项，按 superpowers:systematic-debugging 流程定位修复后复测。
