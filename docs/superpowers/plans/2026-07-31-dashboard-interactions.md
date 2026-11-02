# 仪表盘运行时（全局过滤器 / 联动 / 下钻） Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为已发布仪表盘提供消费者运行时——新增 `/visualize/view/:id` 查看页，并以共享 `DashboardRuntime`/`DashboardChart` 组件实现 Superset 式全局过滤器栏、同数据源交叉联动、四种点击行为（None/明细弹窗/跳转/服务端下钻），编辑器预览复用同一运行时。

**Architecture:** 共享运行时组件持有全部状态（全局过滤器/联动/下钻/URL 同步），每个图表由独立渲染器取数并三层回退（真实→前端过滤→模拟）。新增查看页薄封装运行时；编辑器预览 Dialog 改为复用运行时；Interaction 页控件落为每 widget 配置（随 layoutJson 持久化）。不引入 Pinia。

**Tech Stack:** Vue 3.4 + PrimeVue 4.3.1（PrimeVueResolver 自动导入，模板内无需手动 import 组件）+ vue-echarts 8（`@chart-click` 事件转发）+ echarts 6 + 既有 `src/utils/chartOptions.js` 注册表 + axios（`@/api`）。

## Global Constraints

- 零新增 npm 依赖；不引入 Pinia；模板内组件全部走 PrimeVueResolver 自动导入，**不要手动 import 任何 PrimeVue 组件**
- 不写代码注释；不执行 git 操作（本项目非 git 仓库）
- 每个任务验收门 = `npx vite build`（在 `sbai-vue-startup` 下执行，预期约 6.3s 通过，仅有无害 chunk 体积警告）+ 子代理评审；无测试框架，纯逻辑不单独建测试文件
- i18n 经 `t('namespace.key')` 点路径访问；locale 更新用 Python 脚本（ensure_ascii=False + 按键排序）并保持 5 语言键集一致
- 真实取数契约：`chartsApi.getData(id, body)`，`body = { filters: [{field, values}], drill: {field, value, next} }`；返回 `{ rows }`（rows 为对象数组 `[{field:value,...}]` 或扁平数值数组）
- vue-echarts 事件前缀：`@chart-click="handler"`，handler 收到 echarts `params`（`params.name` 为类别标签）
- 视觉/行为沿用 spec：过滤器 AND 语义、同数据源联动、无字段图表不受影响、URL 同步仅在 view 模式
- 非 git 仓库：任务结束用"报告文件"替代 commit（记录到 `.superpowers/sdd/task-N-report.md`）

---

### Task 1: 脚手架（locale 命名空间 + 路由 + Viewer 骨架 + List 查看按钮）

**Files:**
- Modify: `src/locales/zh.json` / `en.json` / `ko.json` / `ja.json` / `zh-TW.json`（新增 `dashboardRuntime` 命名空间，14 键 ×5）
- Modify: `src/router/index.js:93`（`visualize-edit` 之后插入查看页路由）
- Create: `src/views/visualize/Viewer.vue`
- Modify: `src/views/visualize/List.vue:107-109`（`viewDashboard` 改跳查看页）

**Interfaces:**
- Consumes: 无
- Produces: `t('dashboardRuntime.*')` 14 键；路由 `visualize-view`；`src/views/visualize/Viewer.vue` 入口组件（供 Task 4 的 `DashboardRuntime` 挂入）

- [ ] **Step 1: 给 5 个 locale 文件插入 `dashboardRuntime` 命名空间**

用 Python 脚本插入（键值按字典序自动排序，`ensure_ascii=False`，保证 byte-exact）。脚本内容（在项目根执行）：

```python
import json, collections

NS = {
    "filterBar": {"zh": "仪表盘过滤器", "en": "Dashboard Filters", "ko": "대시보드 필터", "ja": "ダッシュボードフィルター", "zh-TW": "儀表板篩選器"},
    "addFilter": {"zh": "添加过滤器", "en": "Add Filter", "ko": "필터 추가", "ja": "フィルター追加", "zh-TW": "新增篩選器"},
    "clearAll": {"zh": "清除全部", "en": "Clear All", "ko": "전체 지우기", "ja": "すべてクリア", "zh-TW": "全部清除"},
    "clearCross": {"zh": "清除联动", "en": "Clear Cross-filter", "ko": "교차 필터 지우기", "ja": "クロスフィルター解除", "zh-TW": "清除連動"},
    "detailTitle": {"zh": "数据明细", "en": "Data Detail", "ko": "데이터 상세", "ja": "データ詳細", "zh-TW": "資料明細"},
    "detailEmpty": {"zh": "无匹配明细", "en": "No matching detail", "ko": "일치하는 상세가 없습니다", "ja": "一致する詳細はありません", "zh-TW": "無相符明細"},
    "drillBack": {"zh": "返回", "en": "Back", "ko": "뒤로", "ja": "戻る", "zh-TW": "返回"},
    "noData": {"zh": "暂无数据", "en": "No data", "ko": "데이터 없음", "ja": "データなし", "zh-TW": "暫無資料"},
    "noCharts": {"zh": "暂无图表", "en": "No charts", "ko": "차트 없음", "ja": "グラフなし", "zh-TW": "暫無圖表"},
    "viewFailed": {"zh": "仪表盘加载失败", "en": "Failed to load dashboard", "ko": "대시보드를 불러오지 못했습니다", "ja": "ダッシュボードの読み込みに失敗しました", "zh-TW": "儀表板載入失敗"},
    "drillFields": {"zh": "下钻维度", "en": "Drill Fields", "ko": "드릴다운 차원", "ja": "ドリルダウン次元", "zh-TW": "向下鑽取維度"},
    "phNavigateUrl": {"zh": "跳转 URL（支持 {field} 占位）", "en": "Navigate URL (supports {field})", "ko": "이동 URL ({field} 지원)", "ja": "遷移 URL（{field} 使用可）", "zh-TW": "跳轉 URL（支援 {field} 佔位）"},
    "selectField": {"zh": "选择字段", "en": "Select Field", "ko": "필드 선택", "ja": "フィールド選択", "zh-TW": "選擇欄位"},
    "selectValues": {"zh": "选择值", "en": "Select Values", "ko": "값 선택", "ja": "値を選択", "zh-TW": "選擇值"},
}

for lang, file in [("zh","src/locales/zh.json"), ("en","src/locales/en.json"), ("ko","src/locales/ko.json"), ("ja","src/locales/ja.json"), ("zh-TW","src/locales/zh-TW.json")]:
    d = json.load(open(file), object_pairs_hook=collections.OrderedDict)
    d["dashboardRuntime"] = collections.OrderedDict((k, v[lang]) for k, v in NS.items())
    d = collections.OrderedDict(sorted(d.items()))
    d["dashboardRuntime"] = collections.OrderedDict(sorted(d["dashboardRuntime"].items()))
    json.dump(d, open(file, "w"), ensure_ascii=False, indent=4)
    open(file, "a").write("\n")
```

（脚本保证：`dashboardRuntime` 位于 `explore` 与 `sqlLab` 之间、14 键按字典序排列。键冲突不存在——`dashboardRuntime` 为新顶层命名空间。）

- [ ] **Step 2: 校验 locale byte-exact 且键集一致**

```bash
python3 -c "
import json
ref = None
for f in ['src/locales/zh.json','src/locales/en.json','src/locales/ko.json','src/locales/ja.json','src/locales/zh-TW.json']:
    d = json.load(open(f))
    keys = sorted(d['dashboardRuntime'].keys())
    assert len(keys) == 14, (f, len(keys))
    if ref is None: ref = keys
    assert keys == ref, (f, keys)
print('OK dashboardRuntime keys identical:', len(ref))
"
```

预期输出：`OK dashboardRuntime keys identical: 14`

- [ ] **Step 3: 新增查看页路由**

`src/router/index.js` 在 `visualize-edit` 路由（第 87-92 行）之后插入：

```js
            {
                path: '/visualize/view/:id',
                name: 'visualize-view',
                meta: { breadcrumb: ['Dashboard', 'View'] },
                component: () => import('@/views/visualize/Viewer.vue')
            },
```

- [ ] **Step 4: 创建 Viewer 骨架**

`src/views/visualize/Viewer.vue`（完整文件，Task 4 填充真实运行时）：

```vue
<script setup>
import { useRoute } from 'vue-router';
import { t } from '@/i18n';

const route = useRoute();
const dashboardId = route.params.id;
</script>

<template>
    <div class="card">
        <div class="p-8 text-center text-surface-400">{{ t('dashboardRuntime.noCharts') }}</div>
        <span class="hidden">{{ dashboardId }}</span>
    </div>
</template>
```

- [ ] **Step 5: List.vue 查看按钮改跳查看页**

`src/views/visualize/List.vue` 第 107-109 行：

```js
function viewDashboard(id) {
    router.push({ name: 'visualize-view', params: { id } });
}
```

（`editDashboard` 不变，仍走 `visualize-edit`。）

- [ ] **Step 6: 构建验证 + 报告**

Run: `npx vite build`
Expected: 构建通过（仅 chunk 体积警告），`dashboardRuntime` 改动无编译错误。

Append to `.superpowers/sdd/task-1-report.md`: 每个 locale 文件新增 14 键的 byte-exact 确认、路由块、Viewer.vue 骨架、List.vue 改动、build 结果。

---

### Task 2: 取数契约（getData body）与真实行渲染（chartOptions 对象行支持）

**Files:**
- Modify: `src/api/charts.js:23-25`
- Modify: `src/utils/chartOptions.js:47-53`（`mockSeries` 扩展对象行分支）

**Interfaces:**
- Consumes: 无
- Produces:
  - `chartsApi.getData(id, body)` —— `body` 可选对象，`body.filters` / `body.drill` 透传给后端
  - `buildChartOption(type, w, data)` —— 当 `data.rows` 为对象数组时：`dims` = 由第一维度字段取真实类别、`data` = 由第一指标字段取数值（保持"单 values 数组"既有契约不变），`isReal: true`；否则走原扁平数组分支

- [ ] **Step 1: getData 支持 body**

`src/api/charts.js` 第 23-25 行改为：

```js
export function getData(id, body) {
    return request.post(`/charts/${id}/data`, body);
}
```

（axios 传 `undefined` body 等价于无 body，向后兼容现有 `ChartPreview.run()` 的 `getData(id)` 调用。）

- [ ] **Step 2: chartOptions 支持对象行**

`src/utils/chartOptions.js` 第 47-53 行 `mockSeries` 改为：

```js
function mockSeries(w, count) {
    const color = w.color || '#6366f1';
    const dims = w.dimensions?.length ? w.dimensions : ['A', 'B', 'C', 'D'];
    const metrics = w.metrics?.length ? w.metrics : ['Value'];
    const rows = w.data?.rows;
    if (Array.isArray(rows) && rows.length && typeof rows[0] === 'object') {
        const catField = dims[0];
        const metField = metrics[0];
        return { color, dims: rows.map((r) => String(r[catField] ?? (r.name ?? r.label ?? ''))), metrics, data: rows.map((r) => Number(r[metField] ?? 0)), isReal: true };
    }
    const data = (rows || Array.from({ length: count || dims.length }, (_, i) => (i + 1) * 7 + ((i * 3) % 11)));
    return { color, dims, metrics, data, isReal: false };
}
```

（`buildChartOption` 其余部分无需改动——`dims`/`data` 语义不变，仍为"类别数组 + 数值数组"。KPI/Table 仍返回 `null`。）

- [ ] **Step 3: 构建验证 + 报告**

Run: `npx vite build`
Expected: 构建通过。注意 `ChartPreview.vue` 的 `getData(id)` 调用不受影响（undefined body）。

Append to `.superpowers/sdd/task-2-report.md`: getData 签名、mockSeries 扩展逻辑、build 结果。

---

### Task 3: 单图渲染器 DashboardChart.vue

**Files:**
- Create: `src/components/DashboardChart.vue`

**Interfaces:**
- Consumes: `chartsApi.getData(id, body)`（Task 2）、`buildChartOption(type, w, data)`（Task 2）、`t('explore.mockData')`、`t('dashboardRuntime.*')`（Task 1）
- Produces（供 Task 4 使用）：
  - props：`widget`、`globalFilters`（`[{field, values[]}]`）、`crossFilters`（`[{field, value}]`）、`drill`（`{field, value, next} | null`）
  - events：`point-click`（`{widget, field, value, rows, params}`）、`rows`（`{id, rows, dataSourceId, dims}`）、`drill-back`（widgetId）

- [ ] **Step 1: 创建完整组件**

`src/components/DashboardChart.vue`（完整文件）：

```vue
<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue';
import VChart from 'vue-echarts';
import { getData } from '@/api/charts';
import { buildChartOption } from '@/utils/chartOptions';
import { t } from '@/i18n';

const props = defineProps({
    widget: { type: Object, required: true },
    globalFilters: { type: Array, default: () => [] },
    crossFilters: { type: Array, default: () => [] },
    drill: { type: Object, default: null }
});
const emit = defineEmits(['point-click', 'rows', 'drill-back']);

const option = ref(null);
const rows = ref([]);
const isMock = ref(false);
const loading = ref(false);
let timer = null;
let reqId = 0;

const relevantFilters = computed(() => {
    const out = [];
    props.globalFilters.forEach((f) => out.push({ field: f.field, values: f.values }));
    props.crossFilters.forEach((f) => out.push({ field: f.field, values: [f.value] }));
    return out.filter((f) => (props.widget.dimensions || []).includes(f.field));
});

function clientFilter(rawRows) {
    if (!Array.isArray(rawRows) || !rawRows.length || typeof rawRows[0] !== 'object') return rawRows;
    let out = rawRows;
    relevantFilters.value.forEach((c) => {
        out = out.filter((r) => c.values.includes(String(r[c.field])));
    });
    if (props.drill && props.drill.next) {
        let drillRows = out;
        if (props.drill.value !== null && props.drill.value !== undefined) {
            drillRows = drillRows.filter((r) => String(r[props.drill.field]) === String(props.drill.value));
        }
        const field = props.drill.next;
        const metric = props.widget.metrics?.[0] || 'Value';
        const map = {};
        drillRows.forEach((r) => {
            const k = String(r[field] ?? '—');
            map[k] = (map[k] || 0) + Number(r[metric] ?? 0);
        });
        out = Object.entries(map).map(([k, v]) => ({ [field]: k, [metric]: v }));
    }
    return out;
}

function renderMock() {
    isMock.value = true;
    rows.value = [];
    option.value = buildChartOption(props.widget.type, props.widget);
    emit('rows', { id: props.widget.id, rows: [], dataSourceId: props.widget.dataSourceId, dims: props.widget.dimensions });
}

async function run() {
    if (!props.widget.chartId) {
        renderMock();
        return;
    }
    loading.value = true;
    isMock.value = false;
    const id = ++reqId;
    try {
        const body = {};
        if (relevantFilters.value.length) body.filters = relevantFilters.value;
        if (props.drill) body.drill = props.drill;
        const res = await getData(props.widget.chartId, Object.keys(body).length ? body : undefined);
        if (id !== reqId) return;
        const data = res?.data;
        if (data && (data.rows || data.series || data.values)) {
            const filtered = clientFilter(data.rows || []);
            if (Array.isArray(filtered) && filtered.length) {
                rows.value = filtered;
                option.value = buildChartOption(props.widget.type, { ...props.widget, data: { rows: filtered } });
                emit('rows', { id: props.widget.id, rows: filtered, dataSourceId: props.widget.dataSourceId, dims: props.widget.dimensions });
                return;
            }
        }
        renderMock();
    } catch (e) {
        if (id !== reqId) return;
        console.error('Failed to fetch chart data', props.widget.label, e);
        renderMock();
    } finally {
        if (id === reqId) loading.value = false;
    }
}

function onChartClick(params) {
    const dims = props.widget.dimensions || [];
    if (!dims.length) return;
    emit('point-click', { widget: props.widget, field: dims[0], value: params?.name ?? params?.value, rows: rows.value, params });
}

function onDrillBack() {
    emit('drill-back', props.widget.id);
}

watch([() => props.globalFilters, () => props.crossFilters, () => props.drill], () => {
    clearTimeout(timer);
    timer = setTimeout(run, 300);
});

onMounted(run);
onBeforeUnmount(() => clearTimeout(timer));

defineExpose({ run, rows });
</script>

<template>
    <div class="flex flex-col h-full min-h-0">
        <div v-if="drill" class="flex items-center gap-2 mb-1">
            <Tag :value="drill.field + ' = ' + drill.value" severity="info" rounded />
            <Button :label="t('dashboardRuntime.drillBack')" icon="pi pi-replay" text size="small" @click="onDrillBack" />
        </div>
        <div class="flex items-center gap-2 mb-1">
            <Tag v-if="isMock" severity="warn" :value="t('explore.mockData')" rounded />
            <i v-if="loading" class="pi pi-spin pi-spinner text-primary text-sm"></i>
        </div>
        <div class="flex-1 min-h-0 surface-ground border-round overflow-hidden">
            <VChart v-if="option" :option="option" autoresize style="height: 100%; width: 100%" @chart-click="onChartClick" />
            <div v-else-if="widget.type === 'KPI'" class="h-full flex flex-col items-center justify-center">
                <span class="text-5xl font-bold" :style="{ color: widget.color }">{{ rows?.[0]?.[widget.metrics?.[0]] ?? widget.metrics?.[0] ?? '—' }}</span>
                <span class="text-xs text-surface-400 mt-1">{{ widget.label }}</span>
            </div>
            <div v-else-if="widget.type === 'Table'" class="h-full p-2 overflow-auto">
                <DataTable v-if="rows.length" :value="rows" size="small" stripedRows scrollable scrollHeight="flex">
                    <Column v-for="col in Object.keys(rows[0])" :key="col" :field="col" :header="col" />
                </DataTable>
                <div v-else class="h-full flex items-center justify-center text-surface-400 text-sm">{{ t('dashboardRuntime.noData') }}</div>
            </div>
            <div v-else class="h-full flex items-center justify-center">
                <i class="pi pi-spin pi-spinner text-surface-400 text-2xl"></i>
            </div>
        </div>
    </div>
</template>
```

- [ ] **Step 2: 构建验证 + 报告**

Run: `npx vite build`
Expected: 构建通过。

Append to `.superpowers/sdd/task-3-report.md`: DashboardChart.vue 完整代码确认、props/events 接口、build 结果。

---

### Task 4: 运行时中枢 DashboardRuntime.vue（加载 + 网格 + 全局过滤器 + URL 同步）

**Files:**
- Create: `src/components/DashboardRuntime.vue`

**Interfaces:**
- Consumes: `dashboards.getById`、`chartsApi.list`、`DashboardChart`（Task 3）、`t('dashboardRuntime.*')` / `t('viz.loadFailed')`
- Produces（供 Task 5 使用）：`onPointClick(widget, field, value, rows)`、`onDrillBack(widgetId)`、`collectRows(payload)` 三个内部 handler 已就位；state `globalFilters`/`crossFilters`/`drillState`/`chartRows` 已声明

- [ ] **Step 1: 创建运行时中枢（取数/状态/过滤器栏部分）**

`src/components/DashboardRuntime.vue`（完整文件，Task 5 追加交互处理，先留空 handler 体）：

```vue
<script setup>
import { ref, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { getById } from '@/api/dashboards';
import * as chartsApi from '@/api/charts';
import { t } from '@/i18n';
import DashboardChart from '@/components/DashboardChart.vue';

const props = defineProps({
    dashboardId: { type: [Number, String], required: true },
    mode: { type: String, default: 'view' }
});

const route = useRoute();
const router = useRouter();
const toast = useToast();

const loading = ref(true);
const loadFailed = ref(false);
const widgets = ref([]);
const globalFilters = ref([]);
const crossFilters = ref([]);
const drillState = ref({});
const chartRows = ref({});
const pendingFilterField = ref(null);

const chartWidgets = computed(() => widgets.value.filter((w) => (w.dimensions || []).length || (w.metrics || []).length));
const nonChartWidgets = computed(() => widgets.value.filter((w) => !((w.dimensions || []).length || (w.metrics || []).length)));
const candidateDims = computed(() => [...new Set(widgets.value.flatMap((w) => w.dimensions || []))]);

const filterValueOptions = computed(() => {
    const out = {};
    globalFilters.value.forEach((f) => {
        const set = new Set();
        widgets.value.forEach((w) => {
            if ((w.dimensions || []).includes(f.field)) {
                (chartRows.value[w.id] || []).forEach((r) => {
                    if (typeof r === 'object') set.add(String(r[f.field]));
                });
            }
        });
        out[f.field] = [...set].sort();
    });
    return out;
});

async function load() {
    loading.value = true;
    loadFailed.value = false;
    try {
        const [dashRes, chartsRes] = await Promise.all([getById(props.dashboardId), chartsApi.list()]);
        const dash = dashRes.data?.dashboard;
        const charts = dashRes.data?.charts || [];
        let layout = [];
        try {
            layout = dash?.layoutJson ? JSON.parse(dash.layoutJson) : [];
        } catch (e) {
            layout = [];
        }
        const chartMap = {};
        charts.forEach((c) => { chartMap[c.id] = c; });
        widgets.value = layout.map((w) => {
            const chart = w.chartId && chartMap[w.chartId];
            return {
                ...w,
                chartType: w.chartType || chart?.chartType,
                chartConfig: w.chartConfig || chart?.chartConfigJson,
                datasetConfig: w.datasetConfig || chart?.datasetConfigJson,
                dataSourceId: w.dataSourceId || chart?.dataSourceId,
                dimensions: w.dimensions || [],
                metrics: w.metrics || [],
                clickAction: w.clickAction || 'None',
                hoverTooltip: w.hoverTooltip !== false,
                crossFiltering: !!w.crossFiltering,
                drillFields: w.drillFields || [],
                navigateUrl: w.navigateUrl || ''
            };
        });
        restoreFromUrl();
        pruneStaleFilters();
    } catch (e) {
        console.error('Failed to load dashboard runtime', e);
        loadFailed.value = true;
        toast.add({ severity: 'error', summary: t('viz.loadFailed'), detail: e.message || t('dashboardRuntime.viewFailed'), life: 4000 });
    } finally {
        loading.value = false;
    }
}

function pruneStaleFilters() {
    const dims = new Set(candidateDims.value);
    globalFilters.value = globalFilters.value.filter((f) => dims.has(f.field));
    crossFilters.value = crossFilters.value.filter((f) => dims.has(f.field));
    Object.keys(drillState.value).forEach((id) => {
        const d = drillState.value[id];
        if (!dims.has(d.field)) delete drillState.value[id];
    });
}

function restoreFromUrl() {
    if (props.mode !== 'view') return;
    try {
        if (route.query.filters) {
            const arr = JSON.parse(route.query.filters);
            if (Array.isArray(arr)) globalFilters.value = arr.filter((f) => f && f.field && Array.isArray(f.values));
        }
    } catch (e) { }
    try {
        if (route.query.cross) {
            const arr = JSON.parse(route.query.cross);
            if (Array.isArray(arr)) crossFilters.value = arr.filter((f) => f && f.field && f.value !== undefined);
        }
    } catch (e) { }
    try {
        if (route.query.drill) {
            const obj = JSON.parse(route.query.drill);
            if (obj && typeof obj === 'object') drillState.value = obj;
        }
    } catch (e) { }
}

function syncUrl() {
    if (props.mode !== 'view') return;
    const q = { ...route.query };
    if (globalFilters.value.length) q.filters = JSON.stringify(globalFilters.value);
    else delete q.filters;
    if (crossFilters.value.length) q.cross = JSON.stringify(crossFilters.value);
    else delete q.cross;
    if (Object.keys(drillState.value).length) q.drill = JSON.stringify(drillState.value);
    else delete q.drill;
    router.replace({ query: q });
}

watch([globalFilters, crossFilters, drillState], syncUrl, { deep: true });

function collectRows(payload) {
    chartRows.value = { ...chartRows.value, [payload.id]: payload.rows };
}

function addFilter() {
    const field = pendingFilterField.value;
    if (!field) return;
    if (!globalFilters.value.some((f) => f.field === field)) globalFilters.value.push({ field, values: [] });
    pendingFilterField.value = null;
}

function removeFilter(field) {
    globalFilters.value = globalFilters.value.filter((f) => f.field !== field);
}

function clearFilters() {
    globalFilters.value = [];
}

function clearCross() {
    crossFilters.value = [];
}

function onPointClick(payload) {
}

function onDrillBack(widgetId) {
}

onMounted(load);
</script>

<template>
    <div class="dashboard-runtime">
        <div v-if="loading" class="py-16 flex flex-col items-center gap-3">
            <i class="pi pi-spin pi-spinner text-2xl text-primary"></i>
        </div>
        <div v-else-if="loadFailed" class="py-16 text-center text-surface-400">{{ t('dashboardRuntime.viewFailed') }}</div>
        <template v-else>
            <Card v-if="candidateDims.length" class="mb-4">
                <template #content>
                    <div class="flex flex-wrap items-center gap-3">
                        <span class="text-sm font-medium">{{ t('dashboardRuntime.filterBar') }}</span>
                        <Select v-model="pendingFilterField" :options="candidateDims" :placeholder="t('dashboardRuntime.selectField')" class="w-44" :showClear="true" />
                        <Button icon="pi pi-plus" size="small" @click="addFilter" />
                        <template v-for="f in globalFilters" :key="f.field">
                            <MultiSelect v-model="f.values" :options="filterValueOptions[f.field] || []" :placeholder="f.field" class="w-56" :disabled="!(filterValueOptions[f.field] || []).length" />
                            <Button icon="pi pi-times" size="small" severity="danger" text @click="removeFilter(f.field)" />
                        </template>
                        <Button v-if="globalFilters.length" :label="t('dashboardRuntime.clearAll')" severity="secondary" text size="small" @click="clearFilters" />
                        <Button v-if="crossFilters.length" :label="t('dashboardRuntime.clearCross') + ' (' + crossFilters.length + ')'" severity="info" text size="small" @click="clearCross" />
                    </div>
                </template>
            </Card>
            <div v-if="!widgets.length" class="py-16 text-center text-surface-400">{{ t('dashboardRuntime.noCharts') }}</div>
            <div class="grid grid-cols-12 gap-4">
                <div v-for="w in chartWidgets" :key="w.id" class="col-span-12 sm:col-span-6 lg:col-span-4" :style="{ order: w.row }">
                    <Card>
                        <template #title>
                            <span class="text-sm">{{ w.label }}</span>
                        </template>
                        <template #content>
                            <div class="h-64">
                                <DashboardChart
                                    :widget="w"
                                    :global-filters="globalFilters"
                                    :cross-filters="crossFilters"
                                    :drill="drillState[w.id] || null"
                                    @point-click="onPointClick"
                                    @rows="collectRows"
                                    @drill-back="onDrillBack"
                                />
                            </div>
                        </template>
                    </Card>
                </div>
                <div v-for="w in nonChartWidgets" :key="w.id" class="col-span-12 sm:col-span-6 lg:col-span-4" :style="{ order: w.row }">
                    <Card>
                        <template #content>
                            <div class="h-40 flex flex-col items-center justify-center gap-2">
                                <i class="pi pi-asterisk text-2xl text-surface-300"></i>
                                <span class="text-sm text-surface-500">{{ w.label }}</span>
                            </div>
                        </template>
                    </Card>
                </div>
            </div>
        </template>
    </div>
</template>

<style scoped lang="scss"></style>
```

- [ ] **Step 2: Viewer 骨架替换为真实运行时**

`src/views/visualize/Viewer.vue` 完整替换为：

```vue
<script setup>
import { useRoute } from 'vue-router';
import DashboardRuntime from '@/components/DashboardRuntime.vue';

const route = useRoute();
</script>

<template>
    <div class="card">
        <DashboardRuntime mode="view" :dashboard-id="route.params.id" />
    </div>
</template>
```

- [ ] **Step 3: 构建验证 + 报告**

Run: `npx vite build`
Expected: 构建通过。

Append to `.superpowers/sdd/task-4-report.md`: DashboardRuntime.vue 结构（加载/过滤器栏/URL 同步/网格）、Viewer 替换、build 结果。

---

### Task 5: 交互接线（联动 / 明细弹窗 / 跳转 / 下钻 + 编辑态配置）

**Files:**
- Modify: `src/components/DashboardRuntime.vue`（填充 `onPointClick`/`onDrillBack` + 明细 Dialog）
- Modify: `src/views/visualize/Editor.vue`（Interaction 页落为每 widget 配置；widget 默认值；预览 Dialog 复用运行时）

**Interfaces:**
- Consumes: `DashboardChart` 的 `point-click`/`drill-back` 事件（Task 3）、`t('dashboardRuntime.*')`（Task 1）
- Produces: widget 交互配置字段 `clickAction`/`hoverTooltip`/`crossFiltering`/`drillFields`/`navigateUrl`（存 layoutJson，Editor 与 Runtime 共同读写）

- [ ] **Step 1: Runtime 填充交互 handler**

在 `src/components/DashboardRuntime.vue` 中，把两个空 handler 替换为：

```js
function onPointClick({ widget, field, value, rows }) {
    const targets = widgets.value.filter((w) => w.chartId !== widget.chartId && w.dataSourceId === widget.dataSourceId && (w.dimensions || []).includes(field));
    if (widget.crossFiltering && targets.length) {
        const existing = crossFilters.value.find((c) => c.field === field && c.value === value);
        if (existing) {
            crossFilters.value = crossFilters.value.filter((c) => !(c.field === field && c.value === value));
        } else {
            crossFilters.value.push({ field, value });
        }
    }
    switch (widget.clickAction) {
        case 'DetailPopup':
            openDetail(widget, field, value, rows);
            break;
        case 'Navigate':
            openNavigate(widget, field, value);
            break;
        case 'DrillDown':
            drill(widget, field, value);
            break;
        default:
            break;
    }
}

function onDrillBack(widgetId) {
    const next = { ...drillState.value };
    delete next[widgetId];
    drillState.value = next;
}

function openDetail(widget, field, value, rows) {
    const matched = (rows || []).filter((r) => typeof r === 'object' && String(r[field]) === String(value));
    detailState.value = { widget, field, value, rows: matched };
}

function openNavigate(widget, field, value) {
    let url = widget.navigateUrl || '';
    url = url.split(`{${field}}`).join(encodeURIComponent(String(value)));
    if (url) window.open(url, '_blank');
}

function drill(widget, field, value) {
    const next = widget.drillFields?.[0] || null;
    drillState.value = { ...drillState.value, [widget.id]: { field, value, next } };
}
```

并在 script 顶部（`const pendingFilterField = ref(null);` 之后）补一个状态声明：

```js
const detailState = ref(null);
```

- [ ] **Step 2: Runtime 追加明细 Dialog**

在 `</template>` 的 `</div>` 根元素内部末尾（网格 `</div>` 之后、根闭合 `</div>` 之前）追加：

```vue
        <Dialog v-model:visible="detailOpen" :header="t('dashboardRuntime.detailTitle')" modal :style="{ width: '60vw' }">
            <div v-if="detailState && detailState.rows.length" class="overflow-auto">
                <DataTable :value="detailState.rows" size="small" stripedRows scrollable scrollHeight="40vh">
                    <Column v-for="col in Object.keys(detailState.rows[0])" :key="col" :field="col" :header="col" />
                </DataTable>
            </div>
            <div v-else class="text-surface-400 py-8 text-center">{{ t('dashboardRuntime.detailEmpty') }}</div>
        </Dialog>
```

script 中补：

```js
import { computed } from 'vue';
```

（若已从 vue 导入 `computed` 则跳过），并在 state 区补：

```js
const detailOpen = computed({
    get: () => !!detailState.value,
    set: (v) => { if (!v) detailState.value = null; }
});
```

（`detailState`/`detailOpen` 均在 `<script setup>` 内声明，顺序：`detailState` 在 `computed` 前。）

- [ ] **Step 3: Editor Interaction 页落为每 widget 配置**

`src/views/visualize/Editor.vue`：

(a) script 中加导入与选项：

```js
import DashboardRuntime from '@/components/DashboardRuntime.vue';
```

```js
const clickActionOptions = computed(() => [
    { label: t('viz.clickNone'), value: 'None' },
    { label: t('viz.clickDrillDown'), value: 'DrillDown' },
    { label: t('viz.clickDetailPopup'), value: 'DetailPopup' },
    { label: t('viz.clickNavigate'), value: 'Navigate' }
]);
```

（`computed` 已从 vue 导入。）

(b) Interaction TabPanel（当前第 766-781 行）整体替换为：

```vue
                        <TabPanel value="interaction">
                            <div v-if="selectedWidget" class="flex flex-col gap-3">
                                <div class="flex items-center justify-between">
                                    <span class="text-sm text-surface-600">{{ t('viz.clickAction') }}</span>
                                    <Select v-model="selectedWidget.clickAction" :options="clickActionOptions" optionLabel="label" optionValue="value" class="w-40" />
                                </div>
                                <div v-if="selectedWidget.clickAction === 'DrillDown'" class="flex flex-col gap-1">
                                    <label class="text-xs text-surface-500 block">{{ t('dashboardRuntime.drillFields') }}</label>
                                    <MultiSelect
                                        v-model="selectedWidget.drillFields"
                                        :options="availableColumns"
                                        optionLabel="label"
                                        optionValue="value"
                                        class="w-full"
                                        :placeholder="t('viz.phSelectDims')"
                                        display="chip"
                                    />
                                </div>
                                <div v-if="selectedWidget.clickAction === 'Navigate'" class="flex flex-col gap-1">
                                    <label class="text-xs text-surface-500 block">{{ t('dashboardRuntime.phNavigateUrl') }}</label>
                                    <InputText v-model="selectedWidget.navigateUrl" class="w-full" size="small" />
                                </div>
                                <div class="flex items-center justify-between">
                                    <span class="text-sm text-surface-600">{{ t('viz.hoverTooltip') }}</span>
                                    <ToggleSwitch v-model="selectedWidget.hoverTooltip" />
                                </div>
                                <div class="flex items-center justify-between">
                                    <span class="text-sm text-surface-600">{{ t('viz.crossFiltering') }}</span>
                                    <ToggleSwitch v-model="selectedWidget.crossFiltering" />
                                </div>
                            </div>
                            <div v-else class="text-surface-400 text-sm p-4 text-center">{{ t('viz.selectWidget') }}</div>
                        </TabPanel>
```

(c) `loadDashboard` 的 widget 默认值循环（第 287-297 行 `w.dimensions = w.dimensions || [];` 之后追加）：

```js
            w.clickAction = w.clickAction || 'None';
            w.hoverTooltip = w.hoverTooltip !== false;
            w.crossFiltering = !!w.crossFiltering;
            w.drillFields = w.drillFields || [];
            w.navigateUrl = w.navigateUrl || '';
```

(d) `handleDrop` 两处 `newWidget` 对象（第 444-458 行与 465-478 行）各追加五个默认字段：

```js
            clickAction: 'None',
            hoverTooltip: true,
            crossFiltering: false,
            drillFields: [],
            navigateUrl: ''
```

- [ ] **Step 4: Editor 预览 Dialog 复用运行时**

(a) `previewDashboard`（第 387-402 行）改为仅守卫+开启弹窗（运行时自行加载）：

```js
async function previewDashboard() {
    if (!dashboardId.value) {
        toast.add({ severity: 'warn', summary: t('viz.preview'), detail: t('viz.saveFirst'), life: 2000 });
        return;
    }
    previewMode.value = true;
}
```

(b) 删除不再使用的 `previewData`/`previewLayout` 两个 ref 声明（第 76-77 行），并删除 `getDashboard` 中仅被旧预览使用的获取逻辑——`previewDashboard` 已不再调 `getDashboard`，`getDashboard` import 仍被 `loadDashboard` 使用，**保留 import**。

(c) 预览 Dialog（第 787-810 行）整体替换为：

```vue
        <Dialog v-model:visible="previewMode" :header="dashboardTitle" modal :style="{ width: '80vw', maxHeight: '80vh' }">
            <DashboardRuntime v-if="dashboardId" mode="preview" :dashboard-id="dashboardId" />
        </Dialog>
```

- [ ] **Step 5: 构建验证 + 报告**

Run: `npx vite build`
Expected: 构建通过（`previewData`/`previewLayout` 删除后无残留引用；`detailState`/`detailOpen` 声明顺序正确）。

Append to `.superpowers/sdd/task-5-report.md`: 四个 handler 实现、明细 Dialog、Editor Interaction 页改写、widget 默认值、预览 Dialog 复用、build 结果。

---

### Task 6: 自动化终验 + 全量评审

**Files:** 无代码改动（验证 + 记录）

- [ ] **Step 1: 构建 + 静态门**

Run: `npx vite build`
Expected: 通过。

```bash
# 无硬编码可见字符串（DashboardRuntime / DashboardChart / Viewer 模板内不得出现中文/英文裸文案）
grep -nE ">\s*[A-Za-z\u4e00-\u9fff]{3,}\s*<" src/components/DashboardRuntime.vue src/components/DashboardChart.vue src/views/visualize/Viewer.vue
```

Expected: 无输出。

```bash
# locale 键集一致 + 数量校验
python3 -c "
import json
ref=None
for f in ['src/locales/zh.json','src/locales/en.json','src/locales/ko.json','src/locales/ja.json','src/locales/zh-TW.json']:
    d=json.load(open(f)); ks=sorted(d['dashboardRuntime'].keys())
    assert len(ks)==14
    if ref is None: ref=ks
    assert ks==ref, f
print('OK 5 langs identical, 14 keys')
"
```

Expected: `OK 5 langs identical, 14 keys`

- [ ] **Step 2: 派发全量评审子代理**

派发一个 general 子代理，任务：以整仓视角评审 P2 剩余功能（DashboardRuntime.vue / DashboardChart.vue / Viewer.vue / Editor.vue 改动 / List.vue / api/charts.js / chartOptions.js / 5 个 locale 文件），对照 spec `docs/superpowers/specs/2026-07-31-dashboard-interactions-design.md` 逐条核对，输出 Critical/Important/Minor + 7 项 triage 裁决（APPLY/NOT APPLY/FIX WITH BATCH/DEFER），并给出修改意见与精确位置。评审人应读最终文件而非改动 diff。

- [ ] **Step 3: 按评审裁决处理 + 更新台账**

按 triage 裁决应用修复（Critical/Important 必改，FIX WITH BATCH 批次处理），每处修复后重跑 `npx vite build`；将结论、修复项、延期项（含浏览器手动清单）追加到 `.superpowers/sdd/progress.md`。

**浏览器手动清单（本环境无浏览器，记录延期，待用户执行 `npm run dev`）**：
1. `/visualize/view/:id` 打开已发布仪表盘，网格渲染
2. 过滤器栏选字段→选值→同源图表刷新（后端无响应时前端过滤 + 模拟徽标）
3. 点击 A 图 → 同源 B/C 过滤、异源 D 不动、A 自身不动；清除联动恢复
4. 四种 clickAction 分别验证；下钻 body 传参 + 面包屑逐级返回
5. URL 带 filters/cross 打开还原；非法参数被丢弃
6. 编辑器预览弹窗与查看页渲染一致
7. 5 语言切换无硬编码字符串

---

## Self-Review（已执行）

- **Spec coverage**: spec 各节 → 任务映射：决策1 运行时表面→Task1/4/5；决策2 过滤器栏→Task4；决策3 混合管线→Task2/3；决策4 同源联动→Task5；决策5 四种点击行为→Task5；决策6 URL 同步→Task4；i18n→Task1；验证→Task6。错误处理：取数回退（Task3）、URL 非法丢弃（Task4）、明细空态（Task5）、加载失败空态（Task4）。全覆盖。
- **Placeholder scan**: 无 TBD/TODO；所有代码块为完整可执行内容。
- **Type consistency**: `DashboardChart` props/events 在 Task3 定义、Task4/5 消费一致；`getData(id, body)` 在 Task2 定义、Task3 调用一致；widget 交互字段（clickAction/hoverTooltip/crossFiltering/drillFields/navigateUrl）在 Task5 中 Editor 与 Runtime 读写同名同型；`drillState[widget.id] = { field, value, next }` 在 Task3（DashboardChart 读 props.drill.field/next）与 Task5（Runtime 写）一致。
