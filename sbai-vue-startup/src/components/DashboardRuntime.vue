<script setup>
import { ref, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { getById, recordView } from '@/api/dashboards';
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
const detailState = ref(null);
const detailOpen = computed({
    get: () => !!detailState.value,
    set: (v) => {
        if (!v) detailState.value = null;
    }
});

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
        const [dashRes] = await Promise.all([getById(props.dashboardId), chartsApi.list()]);
        const dash = dashRes.data?.dashboard;
        const charts = dashRes.data?.charts || [];
        let layout = [];
        try {
            layout = dash?.layoutJson ? JSON.parse(dash.layoutJson) : [];
        } catch (e) {
            layout = [];
        }
        const chartMap = {};
        charts.forEach((c) => {
            chartMap[c.id] = c;
        });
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
        const ok = Array.isArray(d?.levels) && d.levels.every((l) => dims.has(l.field)) && (!d.next || dims.has(d.next));
        if (!ok) delete drillState.value[id];
    });
}

function restoreFromUrl() {
    if (props.mode !== 'view') return;
    try {
        if (route.query.filters) {
            const arr = JSON.parse(route.query.filters);
            if (Array.isArray(arr)) globalFilters.value = arr.filter((f) => f && f.field && Array.isArray(f.values));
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

onMounted(async () => {
    await load();
    if (props.mode === 'view') {
        try {
            await recordView(props.dashboardId);
        } catch (e) {
            console.debug('view stats skip', e);
        }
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
                                <DashboardChart :widget="w" :global-filters="globalFilters" :cross-filters="crossFilters" :drill="drillState[w.id] || null" @point-click="onPointClick" @rows="collectRows" @drill-back="onDrillBack" />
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

<style scoped lang="scss"></style>
