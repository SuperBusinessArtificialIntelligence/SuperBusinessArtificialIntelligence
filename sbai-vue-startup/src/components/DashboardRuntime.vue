<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { getById, recordView } from '@/api/dashboards';
import * as chartsApi from '@/api/charts';
import { t } from '@/i18n';
import DashboardChart from '@/components/DashboardChart.vue';
import { renderMarkdown } from '@/utils/markdown';
import { typeNameMap } from '@/utils/chartOptions';
import { allHaveCoords, widgetGridStyle } from '@/utils/gridLayout';
import * as annotationsApi from '@/api/annotations';
import {
    applyClausesToStates,
    buildFilterClauses,
    buildFilterStates,
    dateToSql,
    distinctValuesFromRows,
    emptyFilterValue,
    filtersForWidget as scopedFiltersFor,
    globalTimeActive,
    isFilterWidget,
    mergeOptions,
    parseTimeOverride,
    timeRangeClauses,
    toDateObject
} from '@/utils/dashboardFilters';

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
const filterStates = ref([]);
const remoteFilterOptions = ref({});
const detailState = ref(null);
const autoRefreshSeconds = ref(0);
const refreshToken = ref(0);
let refreshTimer = null;
/** 看板级全局时间范围（layoutJson 顶层），运行时可被 URL/控件覆盖 */
const globalTimeRange = ref(null);
const timeOverride = ref(null);
/** 注释层：chartId → 注释数组；看板级注释（chartId 空）归入 'board' 键 */
const annotationsByChart = ref({});
const annotationsBoard = ref([]);

const detailOpen = computed({
    get: () => !!detailState.value,
    set: (v) => {
        if (!v) detailState.value = null;
    }
});

const filterWidgets = computed(() => widgets.value.filter(isFilterWidget));
const legacyMode = computed(() => filterWidgets.value.length === 0);
const visualWidgets = computed(() => widgets.value.filter((w) => !isFilterWidget(w)));
function isChartWidget(w) {
    return !!(w.chartId || (w.dimensions || []).length || (w.metrics || []).length);
}
const chartWidgets = computed(() => visualWidgets.value.filter(isChartWidget));
const layoutWidgets = computed(() => visualWidgets.value.filter((w) => !isChartWidget(w)));
const candidateDims = computed(() => [...new Set(widgets.value.flatMap((w) => w.dimensions || []))]);

// ---- 自由栅格：仅当保存的布局本身带 {x,y,w,h} 坐标时启用（旧布局走兜底分支，不做隐式迁移改写） ----
const useFreeGrid = computed(() => allHaveCoords(visualWidgets.value));
const gridWidgets = computed(() => (useFreeGrid.value ? visualWidgets.value : []));
const gridChartWidgets = computed(() => gridWidgets.value.filter(isChartWidget));
const gridLayoutWidgets = computed(() => gridWidgets.value.filter((w) => !isChartWidget(w)));

// ---- 全局时间范围 ----
const globalTimeEnabled = computed(() => globalTimeActive(globalTimeRange.value));

function widgetHasOwnTimeColumn(w) {
    return !!(toObj(w.datasetConfig)?.timeColumn);
}

function timeClausesFor(w) {
    if (!globalTimeEnabled.value || widgetHasOwnTimeColumn(w)) return [];
    return timeRangeClauses(globalTimeRange.value, timeOverride.value);
}

const globalTimeValue = computed({
    get: () => {
        if (timeOverride.value) return timeOverride.value;
        return [toDateObject(globalTimeRange.value?.timeStart), toDateObject(globalTimeRange.value?.timeEnd)];
    },
    set: (v) => {
        timeOverride.value = Array.isArray(v) && (v[0] || v[1]) ? v : null;
    }
});

// ---- 注释层 ----
function annotationsFor(w) {
    return [...(annotationsByChart.value[w.chartId] || []), ...annotationsBoard.value];
}

// 旧版临时筛选条（仅当看板没有保存筛选器控件时兜底展示）
const legacyClauses = computed(() =>
    globalFilters.value
        .filter((f) => f.field && Array.isArray(f.values) && f.values.length)
        .map((f) => ({ field: f.field, operator: 'IN', values: [...f.values] }))
);
const nativeClauses = computed(() => buildFilterClauses(filterStates.value));

function filtersForWidget(w) {
    return legacyMode.value ? legacyClauses.value : scopedFiltersFor(nativeClauses.value, filterStates.value, w);
}

const filterOptions = computed(() => {
    const out = {};
    filterStates.value.forEach((state) => {
        const fromRows = [];
        widgets.value.forEach((w) => {
            if ((w.dimensions || []).includes(state.field)) {
                fromRows.push(...distinctValuesFromRows(chartRows.value[w.id] || [], state.field));
            }
        });
        out[state.id] = mergeOptions(remoteFilterOptions.value[optionKey(state)] || [], fromRows);
    });
    return out;
});

function optionKey(state) {
    return `${state.dataSourceId ?? ''}|${state.tableName || ''}|${state.field}`;
}

const legacyFilterValueOptions = computed(() => {
    const out = {};
    globalFilters.value.forEach((f) => {
        const fromRows = [];
        widgets.value.forEach((w) => {
            if ((w.dimensions || []).includes(f.field)) {
                fromRows.push(...distinctValuesFromRows(chartRows.value[w.id] || [], f.field));
            }
        });
        out[f.field] = mergeOptions([], fromRows);
    });
    return out;
});

function toObj(value) {
    if (value && typeof value === 'object') return value;
    if (typeof value === 'string') {
        try {
            return JSON.parse(value);
        } catch (e) {
            return null;
        }
    }
    return null;
}

async function load() {
    loading.value = true;
    loadFailed.value = false;
    try {
        const [dashRes] = await Promise.all([getById(props.dashboardId), chartsApi.list()]);
        const dash = dashRes.data?.dashboard;
        const charts = dashRes.data?.charts || [];
        autoRefreshSeconds.value = Number(dash?.autoRefreshSeconds) || 0;
        let layout = [];
        let globalTime = null;
        try {
            const parsed = dash?.layoutJson ? JSON.parse(dash.layoutJson) : [];
            if (Array.isArray(parsed)) {
                layout = parsed;
            } else if (parsed && typeof parsed === 'object') {
                // 新版包装：{widgets, globalTimeRange}；兼容未来扩展字段
                layout = Array.isArray(parsed.widgets) ? parsed.widgets : [];
                globalTime = parsed.globalTimeRange || null;
            }
        } catch (e) {
            layout = [];
        }
        globalTimeRange.value = globalTime;
        timeOverride.value = parseTimeOverride(route.query.time);
        const chartMap = {};
        charts.forEach((c) => {
            chartMap[c.id] = c;
        });
        widgets.value = layout.map((w) => {
            const chart = w.chartId && chartMap[w.chartId];
            const rawType = w.type || w.chartType || chart?.chartType;
            const widget = {
                ...w,
                type: typeNameMap[rawType] || rawType || w.type,
                chartType: w.chartType || chart?.chartType,
                chartConfig: w.chartConfig || chart?.chartConfigJson,
                datasetConfig: w.datasetConfig || chart?.datasetConfigJson,
                dataSourceId: w.dataSourceId || chart?.dataSourceId,
                tableName: w.tableName || null,
                dimensions: w.dimensions || [],
                metrics: w.metrics || [],
                clickAction: w.clickAction || 'None',
                hoverTooltip: w.hoverTooltip !== false,
                crossFiltering: !!w.crossFiltering,
                drillFields: w.drillFields || [],
                navigateUrl: w.navigateUrl || ''
            };
            if (isFilterWidget(widget)) {
                widget.filterType = widget.filterType || 'multi';
                widget.filterField = widget.filterField || '';
                widget.targetWidgetIds = Array.isArray(widget.targetWidgetIds) ? [...widget.targetWidgetIds] : [];
                widget.label = widget.label || widget.filterField;
            }
            widget.datasetConfig = toObj(widget.datasetConfig);
            return widget;
        });
        filterStates.value = buildFilterStates(widgets.value);
        restoreFromUrl();
        pruneStaleFilters();
        loadFilterOptions(filterStates.value);
        loadAnnotations();
    } catch (e) {
        console.error('Failed to load dashboard runtime', e);
        loadFailed.value = true;
        toast.add({ severity: 'error', summary: t('viz.loadFailed'), detail: e.message || t('dashboardRuntime.viewFailed'), life: 4000 });
    } finally {
        loading.value = false;
    }
}

async function loadAnnotations() {
    try {
        const res = await annotationsApi.list({ dashboardId: props.dashboardId });
        const all = res?.data || [];
        const byChart = {};
        const board = [];
        all.forEach((a) => {
            if (a.chartId) {
                (byChart[a.chartId] = byChart[a.chartId] || []).push(a);
            } else {
                board.push(a);
            }
        });
        annotationsByChart.value = byChart;
        annotationsBoard.value = board;
    } catch (e) {
        console.debug('annotations load skip', e);
    }
}

async function loadFilterOptions(states) {
    await Promise.all(
        states
            .filter((s) => s.field && s.dataSourceId && s.tableName)
            .map(async (state) => {
                const key = optionKey(state);
                if (remoteFilterOptions.value[key]) return;
                try {
                    const res = await chartsApi.getFilterValues({
                        dataSourceId: state.dataSourceId,
                        table: state.tableName,
                        field: state.field,
                        limit: 200
                    });
                    remoteFilterOptions.value = { ...remoteFilterOptions.value, [key]: res?.data?.values || [] };
                } catch (e) {
                    console.debug('filter values fallback to rows', e);
                }
            })
    );
}

function pruneStaleFilters() {
    if (!legacyMode.value) {
        // 保存的筛选器控件不按维度裁剪：字段可能作用于度量或由作用域显式指定
        const dims = candidateDims.value;
        crossFilters.value = crossFilters.value.filter((f) => dims.includes(f.field));
        return;
    }
    const dims = new Set(candidateDims.value);
    globalFilters.value = globalFilters.value.filter((f) => dims.has(f.field));
    crossFilters.value = crossFilters.value.filter((f) => dims.has(f.field));
    Object.keys(drillState.value).forEach((id) => {
        const d = drillState.value[id];
        const ok = Array.isArray(d?.levels) && d.levels.every((l) => dims.has(l.field)) && (!d.next || dims.has(d.next));
        if (!ok) delete drillState.value[id];
    });
}

function restoreFromUrl() {
    if (props.mode !== 'view') return;
    try {
        if (route.query.filters) {
            const arr = JSON.parse(route.query.filters);
            if (Array.isArray(arr)) {
                const clean = arr.filter((c) => c && c.field && Array.isArray(c.values) && c.values.length);
                if (legacyMode.value) {
                    globalFilters.value = clean.map((c) => ({ field: c.field, values: [...c.values] }));
                } else {
                    filterStates.value = applyClausesToStates(filterStates.value, clean);
                }
            }
        }
    } catch (e) {
        console.error('Failed to parse filters from URL', e);
    }
    try {
        if (route.query.cross) {
            const arr = JSON.parse(route.query.cross);
            if (Array.isArray(arr)) crossFilters.value = arr.filter((f) => f && f.field && f.value !== undefined);
        }
    } catch (e) {
        console.error('Failed to parse cross filters from URL', e);
    }
    try {
        if (route.query.drill) {
            const obj = JSON.parse(route.query.drill);
            const clean = {};
            if (obj && typeof obj === 'object') {
                Object.entries(obj).forEach(([id, d]) => {
                    if (d && Array.isArray(d.levels)) clean[id] = d;
                });
            }
            drillState.value = clean;
        }
    } catch (e) {
        console.error('Failed to parse drill state from URL', e);
    }
}

function syncUrl() {
    if (props.mode !== 'view') return;
    const q = { ...route.query };
    const clauses = legacyMode.value ? legacyClauses.value : nativeClauses.value;
    if (clauses.length) q.filters = JSON.stringify(clauses);
    else delete q.filters;
    if (crossFilters.value.length) q.cross = JSON.stringify(crossFilters.value);
    else delete q.cross;
    if (Object.keys(drillState.value).length) q.drill = JSON.stringify(drillState.value);
    else delete q.drill;
    if (globalTimeEnabled.value && timeOverride.value) {
        q.time = JSON.stringify([dateToSql(timeOverride.value[0], false), dateToSql(timeOverride.value[1], true)]);
    } else {
        delete q.time;
    }
    router.replace({ query: q });
}

watch([filterStates, globalFilters, crossFilters, drillState, timeOverride], syncUrl, { deep: true });

function collectRows(payload) {
    chartRows.value = { ...chartRows.value, [payload.id]: payload.rows };
}

function clearFilterState(state) {
    state.value = emptyFilterValue(state);
}

function clearNativeFilters() {
    filterStates.value = filterStates.value.map((s) => ({ ...s, value: emptyFilterValue(s) }));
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

function setupAutoRefresh() {
    if (refreshTimer) {
        clearInterval(refreshTimer);
        refreshTimer = null;
    }
    const seconds = Number(autoRefreshSeconds.value) || 0;
    if (seconds > 0) {
        refreshTimer = setInterval(() => {
            refreshToken.value += 1;
        }, seconds * 1000);
    }
}

watch(autoRefreshSeconds, setupAutoRefresh);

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
    const cur = drillState.value[widgetId];
    if (!cur) return;
    const levels = cur.levels.slice(0, -1);
    const nextState = { ...drillState.value };
    if (levels.length) {
        const w = widgets.value.find((x) => x.id === widgetId);
        nextState[widgetId] = { levels, next: w?.drillFields?.[levels.length] || null };
    } else {
        delete nextState[widgetId];
    }
    drillState.value = nextState;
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
    const cur = drillState.value[widget.id];
    const levels = cur ? [...cur.levels, { field, value }] : [{ field, value }];
    const next = widget.drillFields?.[levels.length] || null;
    drillState.value = { ...drillState.value, [widget.id]: { levels, next } };
}

function layoutSpan(w) {
    if (['Title', 'Text', 'Markdown', 'Rich Text', 'Divider', 'Tab', 'Container'].includes(w.type)) return 12;
    if (w.type === 'Image') return 6;
    return 6;
}

onMounted(async () => {
    await load();
    // autoRefreshSeconds 变化由 watch 触发 setupAutoRefresh
    if (props.mode === 'view') {
        try {
            await recordView(props.dashboardId);
        } catch (e) {
            console.debug('view stats skip', e);
        }
    }
});

onBeforeUnmount(() => {
    if (refreshTimer) {
        clearInterval(refreshTimer);
        refreshTimer = null;
    }
});
</script>

<template>
    <div class="dashboard-runtime">
        <div v-if="loading" class="py-16 flex flex-col items-center gap-3">
            <i class="pi pi-spin pi-spinner text-2xl text-primary"></i>
        </div>
        <div v-else-if="loadFailed" class="py-16 text-center text-surface-400">{{ t('dashboardRuntime.viewFailed') }}</div>
        <template v-else>
            <Card v-if="filterWidgets.length" class="mb-4">
                <template #content>
                    <div class="flex flex-wrap items-end gap-3">
                        <span class="text-sm font-medium">{{ t('dashboardRuntime.filterBar') }}</span>
                        <template v-for="state in filterStates" :key="state.id">
                            <div class="flex flex-col gap-1">
                                <span class="text-xs text-surface-500">{{ state.label }}</span>
                                <div class="flex items-center gap-1">
                                    <MultiSelect
                                        v-if="state.filterType === 'multi'"
                                        v-model="state.value"
                                        :options="filterOptions[state.id] || []"
                                        :placeholder="state.label"
                                        class="w-56"
                                        filter
                                        display="chip"
                                    />
                                    <Select
                                        v-else-if="state.filterType === 'single'"
                                        v-model="state.value"
                                        :options="filterOptions[state.id] || []"
                                        :placeholder="state.label"
                                        class="w-56"
                                        :showClear="true"
                                    />
                                    <InputText v-else-if="state.filterType === 'search'" v-model="state.value" :placeholder="state.label" class="w-56" />
                                    <DatePicker
                                        v-else-if="state.filterType === 'dateRange'"
                                        v-model="state.value"
                                        selectionMode="range"
                                        :manualInput="false"
                                        :showIcon="true"
                                        class="w-56"
                                        :placeholder="state.label"
                                    />
                                    <div v-else-if="state.filterType === 'range'" class="flex items-center gap-1">
                                        <InputText v-model="state.value[0]" type="number" class="w-24" :placeholder="t('viz.filterMin')" />
                                        <span class="text-surface-400">–</span>
                                        <InputText v-model="state.value[1]" type="number" class="w-24" :placeholder="t('viz.filterMax')" />
                                    </div>
                                    <Button icon="pi pi-times" size="small" severity="secondary" text @click="clearFilterState(state)" />
                                </div>
                            </div>
                        </template>
                        <Button :label="t('dashboardRuntime.clearAll')" severity="secondary" text size="small" @click="clearNativeFilters" />
                        <Button v-if="crossFilters.length" :label="t('dashboardRuntime.clearCross') + ' (' + crossFilters.length + ')'" severity="info" text size="small" @click="clearCross" />
                    </div>
                </template>
            </Card>
            <Card v-else-if="legacyMode && candidateDims.length" class="mb-4">
                <template #content>
                    <div class="flex flex-wrap items-center gap-3">
                        <span class="text-sm font-medium">{{ t('dashboardRuntime.filterBar') }}</span>
                        <Select v-model="pendingFilterField" :options="candidateDims" :placeholder="t('dashboardRuntime.selectField')" class="w-44" :showClear="true" />
                        <Button icon="pi pi-plus" size="small" @click="addFilter" />
                        <template v-for="f in globalFilters" :key="f.field">
                            <MultiSelect v-model="f.values" :options="legacyFilterValueOptions[f.field] || []" :placeholder="f.field" class="w-56" :disabled="!(legacyFilterValueOptions[f.field] || []).length" />
                            <Button icon="pi pi-times" size="small" severity="danger" text @click="removeFilter(f.field)" />
                        </template>
                        <Button v-if="globalFilters.length" :label="t('dashboardRuntime.clearAll')" severity="secondary" text size="small" @click="clearFilters" />
                        <Button v-if="crossFilters.length" :label="t('dashboardRuntime.clearCross') + ' (' + crossFilters.length + ')'" severity="info" text size="small" @click="clearCross" />
                    </div>
                </template>
            </Card>
            <div v-if="!widgets.length" class="py-16 text-center text-surface-400">{{ t('dashboardRuntime.noCharts') }}</div>

            <!-- 全局时间范围（看板级配置 + 运行时覆盖；独立于内容分支） -->
            <Card v-if="globalTimeEnabled" class="mb-4">
                <template #content>
                    <div class="flex flex-wrap items-end gap-3">
                        <span class="text-sm font-medium"><i class="pi pi-calendar mr-1"></i>{{ t('dashboardRuntime.globalTime') }}</span>
                        <DatePicker
                            v-model="globalTimeValue"
                            selectionMode="range"
                            :manualInput="false"
                            :showIcon="true"
                            class="w-72"
                            :placeholder="t('dashboardRuntime.globalTimePh')"
                            :showClear="true"
                            @clear="timeOverride = null"
                        />
                        <span class="text-xs text-surface-400">{{ t('dashboardRuntime.globalTimeHint') }}</span>
                    </div>
                </template>
            </Card>

            <!-- 自由栅格：所有控件带 {x,y,w,h} 坐标，12 列 CSS Grid 渲染 -->
            <div
                v-if="useFreeGrid"
                class="grid free-grid"
                :style="{ gridTemplateColumns: 'repeat(12, minmax(0, 1fr))', gridAutoRows: '80px', gap: '16px' }"
            >
                <template v-for="w in gridWidgets" :key="w.id">
                    <div v-if="isChartWidget(w)" class="free-grid-item" :style="widgetGridStyle(w)">
                        <Card class="h-full">
                            <template #title>
                                <span class="text-sm">{{ w.label }}</span>
                            </template>
                            <template #content>
                                <div class="free-grid-body">
                                    <DashboardChart
                                        :widget="w"
                                        :global-filters="filtersForWidget(w)"
                                        :time-clauses="timeClausesFor(w)"
                                        :cross-filters="crossFilters"
                                        :drill="drillState[w.id] || null"
                                        :refresh-token="refreshToken"
                                        :annotations="annotationsFor(w)"
                                        @point-click="onPointClick"
                                        @rows="collectRows"
                                        @drill-back="onDrillBack"
                                    />
                                </div>
                            </template>
                        </Card>
                    </div>
                    <div v-else class="free-grid-item" :style="widgetGridStyle(w)">
                        <Card class="h-full">
                            <template #content>
                                <div class="free-grid-body free-grid-scroll">
                                    <div v-if="w.type === 'Title'" class="min-h-12 flex items-center">
                                        <h3 class="text-xl font-bold m-0">{{ w.content || w.label }}</h3>
                                    </div>
                                    <div v-else-if="w.type === 'Divider'" class="min-h-6 flex items-center">
                                        <Divider class="w-full" />
                                    </div>
                                    <div v-else-if="w.type === 'Markdown' || w.type === 'Rich Text'" class="markdown-body min-h-12 text-sm" v-html="renderMarkdown(w.content || '')"></div>
                                    <div v-else-if="w.type === 'Text'" class="min-h-12 text-sm whitespace-pre-wrap">
                                        <template v-if="w.content">{{ w.content }}</template>
                                        <span v-else class="text-surface-300">{{ w.label }}</span>
                                    </div>
                                    <div v-else-if="w.type === 'Image'" class="min-h-12 h-full flex items-center justify-center">
                                        <img v-if="w.imageUrl" :src="w.imageUrl" :alt="w.alt || w.label" class="max-w-full max-h-full object-contain rounded" />
                                        <div v-else class="flex flex-col items-center gap-2 text-surface-300">
                                            <i class="pi pi-image text-2xl"></i>
                                            <span class="text-xs">{{ w.label }}</span>
                                        </div>
                                    </div>
                                    <div v-else class="min-h-12 flex flex-col items-center justify-center gap-2">
                                        <i class="pi pi-asterisk text-2xl text-surface-300"></i>
                                        <span class="text-sm text-surface-500">{{ w.label }}</span>
                                    </div>
                                </div>
                            </template>
                        </Card>
                    </div>
                </template>
            </div>

            <!-- 旧版布局兜底（无栅格坐标的存量看板） -->
            <div v-else class="grid grid-cols-12 gap-4">
                <div v-for="w in chartWidgets" :key="w.id" class="col-span-12 sm:col-span-6 lg:col-span-4" :style="{ order: w.row }">
                    <Card>
                        <template #title>
                            <span class="text-sm">{{ w.label }}</span>
                        </template>
                        <template #content>
                            <div class="h-64">
                                <DashboardChart
                                    :widget="w"
                                    :global-filters="filtersForWidget(w)"
                                    :cross-filters="crossFilters"
                                    :drill="drillState[w.id] || null"
                                    :refresh-token="refreshToken"
                                    @point-click="onPointClick"
                                    @rows="collectRows"
                                    @drill-back="onDrillBack"
                                />
                            </div>
                        </template>
                    </Card>
                </div>
                <div v-for="w in layoutWidgets" :key="w.id" class="col-span-12 sm:col-span-6" :class="'lg:col-span-' + layoutSpan(w)" :style="{ order: w.row }">
                    <Card>
                        <template #content>
                            <div v-if="w.type === 'Title'" class="min-h-12 flex items-center">
                                <h3 class="text-xl font-bold m-0">{{ w.content || w.label }}</h3>
                            </div>
                            <div v-else-if="w.type === 'Divider'" class="min-h-6 flex items-center">
                                <Divider class="w-full" />
                            </div>
                            <div v-else-if="w.type === 'Markdown' || w.type === 'Rich Text'" class="markdown-body min-h-12 text-sm" v-html="renderMarkdown(w.content || '')"></div>
                            <div v-else-if="w.type === 'Text'" class="min-h-12 text-sm whitespace-pre-wrap">
                                <template v-if="w.content">{{ w.content }}</template>
                                <span v-else class="text-surface-300">{{ w.label }}</span>
                            </div>
                            <div v-else-if="w.type === 'Image'" class="min-h-12 flex items-center justify-center">
                                <img v-if="w.imageUrl" :src="w.imageUrl" :alt="w.alt || w.label" class="max-w-full max-h-64 object-contain rounded" />
                                <div v-else class="flex flex-col items-center gap-2 text-surface-300">
                                    <i class="pi pi-image text-2xl"></i>
                                    <span class="text-xs">{{ w.label }}</span>
                                </div>
                            </div>
                            <div v-else class="min-h-12 flex flex-col items-center justify-center gap-2">
                                <i class="pi pi-asterisk text-2xl text-surface-300"></i>
                                <span class="text-sm text-surface-500">{{ w.label }}</span>
                            </div>
                        </template>
                    </Card>
                </div>
            </div>
        </template>
        <Dialog v-model:visible="detailOpen" :header="t('dashboardRuntime.detailTitle')" modal :style="{ width: '60vw' }">
            <div v-if="detailState && detailState.rows.length" class="overflow-auto">
                <DataTable :value="detailState.rows" size="small" stripedRows scrollable scrollHeight="40vh">
                    <Column v-for="col in Object.keys(detailState.rows[0])" :key="col" :field="col" :header="col" />
                </DataTable>
            </div>
            <div v-else class="text-surface-400 py-8 text-center">{{ t('dashboardRuntime.detailEmpty') }}</div>
        </Dialog>
    </div>
</template>

<style scoped lang="scss">
.free-grid {
    min-height: 120px;
}
.free-grid-item {
    min-height: 0;
    display: flex;
}
.free-grid-item :deep(.p-card) {
    flex: 1;
    display: flex;
    flex-direction: column;
    min-height: 0;
    min-width: 0;
}
.free-grid-item :deep(.p-card-body) {
    flex: 1;
    display: flex;
    flex-direction: column;
    min-height: 0;
    min-width: 0;
}
.free-grid-item :deep(.p-card-content) {
    flex: 1;
    min-height: 0;
    display: flex;
    flex-direction: column;
}
.free-grid-body {
    flex: 1;
    min-height: 0;
    display: flex;
    flex-direction: column;
}
.free-grid-body :deep(.dashboard-chart-root),
.free-grid-body > * {
    flex: 1;
    min-height: 0;
}
.free-grid-scroll {
    overflow: auto;
}
.markdown-body {
    :deep(h1),
    :deep(h2),
    :deep(h3),
    :deep(h4) {
        margin: 0.5rem 0 0.25rem;
        font-weight: 600;
    }
    :deep(h1) {
        font-size: 1.25rem;
    }
    :deep(h2) {
        font-size: 1.125rem;
    }
    :deep(h3),
    :deep(h4) {
        font-size: 1rem;
    }
    :deep(p) {
        margin: 0.25rem 0;
    }
    :deep(ul) {
        margin: 0.25rem 0;
        padding-left: 1.25rem;
        list-style: disc;
    }
    :deep(blockquote) {
        margin: 0.25rem 0;
        padding: 0.25rem 0.75rem;
        border-left: 3px solid var(--p-surface-300);
        color: var(--p-text-muted-color);
    }
    :deep(code) {
        padding: 0 0.25rem;
        border-radius: 3px;
        background: var(--p-surface-100);
        font-size: 0.85em;
    }
    :deep(pre) {
        margin: 0.25rem 0;
        padding: 0.5rem;
        border-radius: 4px;
        background: var(--p-surface-100);
        overflow: auto;
    }
    :deep(a) {
        color: var(--p-primary-color);
    }
    :deep(hr) {
        border: none;
        border-top: 1px solid var(--p-surface-300);
    }
}
</style>
