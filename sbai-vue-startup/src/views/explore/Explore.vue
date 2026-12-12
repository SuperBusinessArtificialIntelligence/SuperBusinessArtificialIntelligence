<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue';
import { useToast } from 'primevue/usetoast';
import { useConfirm } from 'primevue/useconfirm';
import { list as listDatasources, getSchemas, getTables, getColumns } from '@/api/datasources';
import { listDatasets } from '@/api/datasets';
import * as chartsApi from '@/api/charts';
import { CHART_TYPES, typeGroupLabels, PALETTE, AGGREGATE_OPTIONS, TIME_GRAINS, effectiveMetrics, parseMetrics } from '@/utils/chartOptions';
import { t } from '@/i18n';
import ChartPreview from '@/components/ChartPreview.vue';
import { useRouter } from 'vue-router';

const toast = useToast();
const confirm = useConfirm();
const router = useRouter();
const activeTab = ref(0);

const form = ref({
    name: '',
    chartType: 'Bar',
    dataSourceId: null,
    datasetId: null,
    schema: null,
    tableName: null,
    dimensions: [],
    metrics: [],
    metricAgg: 'sum',
    having: [],
    timeColumn: null,
    timeGrain: null,
    filters: [],
    color: PALETTE[0]
});
const chartId = ref(null);
const isDirty = ref(false);
const previewRef = ref(null);

const dataSources = ref([]);
const datasets = ref([]);
const schemas = ref([]);
const tables = ref([]);
const availableColumns = ref([]);
const columnLoading = ref(false);
const schemasLoading = ref(false);
const tablesLoading = ref(false);
let loadReqId = 0;
let backfilling = false;

const numericColumnTypes = new Set(['int', 'integer', 'bigint', 'decimal', 'float', 'double', 'number', 'numeric']);
const numericColumns = computed(() => availableColumns.value.filter((c) => numericColumnTypes.has(c.type.toLowerCase())));
const filterOperators = ['=', '!=', '>', '<', '>=', '<=', 'LIKE', 'IN'];
const havingOperators = ['>=', '<=', '>', '<', '=', '!='];
const aggregateOptions = AGGREGATE_OPTIONS;
const timeGrainOptions = TIME_GRAINS;
const timeColumnOptions = computed(() => {
    const dateColumns = availableColumns.value.filter((c) => /date|time/i.test(c.type || ''));
    return dateColumns.length ? dateColumns : availableColumns.value;
});
// HAVING 只能作用于聚合指标，字段选项来自有效指标表达式（如 sum(Revenue)）
const havingFieldOptions = computed(() => effectiveMetrics(form.value).map((m) => ({ label: m, value: m })));

function cleanHaving(having) {
    return (having || [])
        .filter((h) => h.field && h.operator && Array.isArray(h.values) && h.values.length && h.values[0] !== '' && h.values[0] !== null && h.values[0] !== undefined)
        .map((h) => ({
            field: h.field,
            operator: h.operator,
            values: h.values.map((v) => (String(v).trim() !== '' && Number.isFinite(Number(v)) ? Number(v) : v))
        }));
}

function backfillHaving(dataset = {}) {
    return (dataset.having || [])
        .map((h) => ({
            field: h.field || null,
            operator: h.operator || '>=',
            values: Array.isArray(h.values) ? [...h.values] : h.value !== null && h.value !== undefined ? [h.value] : []
        }))
        .filter((h) => h.field);
}

const chartGroups = computed(() => {
    const groups = [];
    CHART_TYPES.forEach((c) => {
        let g = groups.find((x) => x.key === c.group);
        if (!g) {
            g = { key: c.group, label: typeGroupLabels[c.group](), items: [] };
            groups.push(g);
        }
        g.items.push(c);
    });
    return groups;
});

onMounted(async () => {
    try {
        const res = await listDatasources();
        dataSources.value = (res.data || []).map((d) => ({ id: d.id, name: d.name || d }));
    } catch (e) {
        console.error('Failed to load datasources', e);
    }
    await loadDatasets();
    loadMyCharts();
});

// ==================== 虚拟数据集模式（对齐 Superset Virtual Dataset） ====================

const datasetMode = computed(() => !!form.value.datasetId);
const datasetOptions = computed(() =>
    (datasets.value || [])
        .filter((d) => !form.value.dataSourceId || d.datasourceId === form.value.dataSourceId)
        .map((d) => ({ label: d.name, value: d.id }))
);

async function loadDatasets() {
    try {
        const res = await listDatasets();
        datasets.value = res.data || [];
    } catch (e) {
        console.error('Failed to load datasets', e);
        datasets.value = [];
    }
}

function datasetColumnOptions(dataset) {
    let config = {};
    try {
        config = JSON.parse(dataset.columnsJson || '{}');
    } catch (e) {
        config = {};
    }
    const cols = [];
    (config.columns || []).forEach((c) => cols.push({ label: c.name, value: c.name, type: c.type || 'string' }));
    (config.computed || []).forEach((c) => cols.push({ label: `${c.name}（计算列）`, value: c.name, type: 'string' }));
    return cols;
}

// 数据集声明列不足时（未维护 columns_json），预览一次以推导列名
async function inferColumnsFromDataset(datasetId, dataSourceId) {
    try {
        const { previewChart } = await import('@/api/datasets');
        const res = await previewChart({
            dataSourceId,
            datasetId,
            datasetConfig: {},
            dataRequest: { limit: 1 }
        });
        const rows = res.data?.rows || [];
        if (rows.length) {
            const seen = new Set();
            Object.keys(rows[0]).forEach((name) => {
                if (!seen.has(name)) {
                    seen.add(name);
                    availableColumns.value.push({ label: name, value: name, type: 'string' });
                }
            });
        }
    } catch (e) {
        console.error('Failed to infer dataset columns', e);
    }
}

watch(
    () => form.value.datasetId,
    async (newId) => {
        if (backfilling) return;
        markDirty();
        if (!newId) return;
        const dataset = datasets.value.find((d) => d.id === newId);
        if (!dataset) return;
        // 数据集自带数据源绑定：与图表数据源对齐；期间抑制 schema/table 联动清空
        backfilling = true;
        if (dataset.datasourceId && form.value.dataSourceId !== dataset.datasourceId) {
            form.value.dataSourceId = dataset.datasourceId;
        }
        form.value.schema = null;
        form.value.tableName = null;
        form.value.dimensions = [];
        form.value.metrics = [];
        form.value.having = [];
        form.value.timeColumn = null;
        form.value.timeGrain = null;
        await nextTick();
        backfilling = false;
        availableColumns.value = [];
        let cols = datasetColumnOptions(dataset);
        if (!cols.length) {
            await inferColumnsFromDataset(newId, dataset.datasourceId);
            cols = availableColumns.value.slice();
        } else {
            availableColumns.value = cols;
        }
        const dateColumns = cols.filter((c) => /date|time/i.test(c.type || ''));
        if (dateColumns.length === 1) form.value.timeColumn = dateColumns[0].value;
    }
);

function clearDataset() {
    form.value.datasetId = null;
}

watch(
    () => form.value.dataSourceId,
    async (newDsId) => {
        if (backfilling) return;
        const reqId = ++loadReqId;
        schemas.value = [];
        tables.value = [];
        availableColumns.value = [];
        form.value.schema = null;
        form.value.tableName = null;
        form.value.dimensions = [];
        form.value.metrics = [];
        form.value.having = [];
        form.value.timeColumn = null;
        form.value.timeGrain = null;
        if (!newDsId) return;
        schemasLoading.value = true;
        try {
            const res = await getSchemas(newDsId);
            if (reqId !== loadReqId) return;
            schemas.value = (res.data || []).map((s) => (typeof s === 'string' ? { label: s, value: s } : { label: s.name || s, value: s.name || s }));
            if (schemas.value.length === 1) form.value.schema = schemas.value[0].value;
        } catch (e) {
            console.error('Failed to load schemas', e);
        } finally {
            if (reqId === loadReqId) schemasLoading.value = false;
        }
    }
);

watch(
    () => form.value.schema,
    async (newSchema) => {
        if (backfilling) return;
        if (!newSchema || !form.value.dataSourceId) {
            tables.value = [];
            availableColumns.value = [];
            form.value.tableName = null;
            form.value.dimensions = [];
            form.value.metrics = [];
        form.value.having = [];
            return;
        }
        const reqId = ++loadReqId;
        tables.value = [];
        availableColumns.value = [];
        form.value.tableName = null;
        form.value.dimensions = [];
        form.value.metrics = [];
        form.value.having = [];
        form.value.timeColumn = null;
        form.value.timeGrain = null;
        tablesLoading.value = true;
        try {
            const res = await getTables(form.value.dataSourceId, newSchema);
            if (reqId !== loadReqId) return;
            tables.value = (res.data || []).map((t) => {
                const name = typeof t === 'string' ? t : t.name || t.tableName;
                return { label: name, value: name };
            });
            if (tables.value.length === 1) form.value.tableName = tables.value[0].value;
        } catch (e) {
            console.error('Failed to load tables', e);
        } finally {
            if (reqId === loadReqId) tablesLoading.value = false;
        }
    }
);

watch(
    () => form.value.tableName,
    async (newTable) => {
        if (backfilling) return;
        if (!newTable || !form.value.dataSourceId || !form.value.schema) {
            availableColumns.value = [];
            form.value.dimensions = [];
            form.value.metrics = [];
        form.value.having = [];
            return;
        }
        const reqId = ++loadReqId;
        availableColumns.value = [];
        form.value.dimensions = [];
        form.value.metrics = [];
        form.value.having = [];
        form.value.timeColumn = null;
        form.value.timeGrain = null;
        columnLoading.value = true;
        try {
            const res = await getColumns(form.value.dataSourceId, form.value.schema, newTable);
            if (reqId !== loadReqId) return;
            const seen = new Set();
            availableColumns.value = [];
            (res.data || []).forEach((col) => {
                const colName = col.columnName || col.name || col;
                if (!seen.has(colName)) {
                    seen.add(colName);
                    availableColumns.value.push({ label: colName, value: colName, type: col.dataType || 'string' });
                }
            });
        } catch (e) {
            console.error('Failed to load columns', e);
        } finally {
            if (reqId === loadReqId) columnLoading.value = false;
        }
    }
);

function markDirty() {
    isDirty.value = true;
}

watch(
    () => [form.value.name, form.value.chartType, form.value.dimensions, form.value.metrics, form.value.metricAgg, form.value.having, form.value.timeColumn, form.value.timeGrain, form.value.filters],
    () => {
        if (backfilling) return;
        markDirty();
    },
    { deep: true }
);

function onTabChange(e) {
    if (e.index === 1 && isDirty.value) {
        activeTab.value = 0;
        confirm.require({
            message: t('explore.unsavedConfirm'),
            header: t('common.confirm'),
            icon: 'pi pi-exclamation-triangle',
            acceptLabel: t('common.yes'),
            rejectLabel: t('common.no'),
            accept: () => {
                activeTab.value = 1;
            }
        });
    }
}

async function saveChart(publish = false) {
    if (!form.value.dataSourceId || (!form.value.tableName && !form.value.datasetId)) {
        toast.add({ severity: 'warn', summary: t('explore.save'), detail: t('explore.runFirst'), life: 2500 });
        return;
    }
    if (form.value.timeGrain && !form.value.timeColumn) {
        toast.add({ severity: 'warn', summary: t('explore.save'), detail: t('explore.timeColumnRequired'), life: 2500 });
        return;
    }
    const payload = {
        name: form.value.name || form.value.chartType,
        chartType: form.value.chartType,
        dataSourceId: form.value.dataSourceId,
        chartConfigJson: JSON.stringify({
            filters: form.value.filters,
            schema: form.value.schema,
            tableName: form.value.tableName,
            datasetId: form.value.datasetId || null,
            timeColumn: form.value.timeColumn || null,
            timeGrain: form.value.timeGrain || null
        }),
        datasetConfigJson: JSON.stringify({
            dimensions: form.value.dimensions,
            metrics: effectiveMetrics(form.value),
            having: cleanHaving(form.value.having),
            datasetId: form.value.datasetId || null,
            tableName: form.value.tableName || null,
            timeColumn: form.value.timeColumn || null,
            timeGrain: form.value.timeGrain || null
        })
    };
    try {
        let id = chartId.value;
        if (id) {
            await chartsApi.update(id, payload);
        } else {
            const res = await chartsApi.create(payload);
            id = res.data?.id;
            chartId.value = id;
        }
        if (publish) {
            await chartsApi.update(id, { shareStatus: 1 });
            toast.add({ severity: 'success', summary: t('explore.published'), detail: t('explore.chartSaved'), life: 2500 });
        } else {
            toast.add({ severity: 'success', summary: t('explore.saved'), detail: t('explore.chartSaved'), life: 2500 });
        }
        isDirty.value = false;
    } catch (e) {
        console.error('Failed to save chart', e);
        toast.add({ severity: 'error', summary: t('explore.saveFailed'), detail: e?.response?.data?.message || t('explore.saveFailedMsg'), life: 3000 });
    }
}

function handleSaved(id) {
    chartId.value = id;
    isDirty.value = false;
}

function goToDashboard() {
    if (!chartId.value) {
        toast.add({ severity: 'warn', summary: t('explore.addToDashboard'), detail: t('explore.runFirst'), life: 2500 });
        return;
    }
    router.push({ name: 'visualize-edit', params: { id: 'new' }, query: { id: chartId.value } });
}

const myCharts = ref([]);
const chartsLoading = ref(false);
const chartSearch = ref('');

async function loadMyCharts() {
    chartsLoading.value = true;
    try {
        const res = await chartsApi.list();
        myCharts.value = (res.data || []).map((c) => ({
            ...c,
            published: c.shareStatus === 1,
            dimensions: (() => {
                try {
                    return JSON.parse(c.datasetConfigJson || '{}').dimensions || [];
                } catch (e) {
                    return [];
                }
            })(),
            metrics: (() => {
                try {
                    return JSON.parse(c.datasetConfigJson || '{}').metrics || [];
                } catch (e) {
                    return [];
                }
            })(),
            chartConfig: (() => {
                try {
                    return JSON.parse(c.chartConfigJson || '{}');
                } catch (e) {
                    return {};
                }
            })(),
            datasetConfig: (() => {
                try {
                    return JSON.parse(c.datasetConfigJson || '{}');
                } catch (e) {
                    return {};
                }
            })()
        }));
    } catch (e) {
        console.error('Failed to load charts', e);
        toast.add({ severity: 'error', summary: t('explore.loadFailed'), detail: t('explore.loadChartsFailed'), life: 3000 });
    } finally {
        chartsLoading.value = false;
    }
}

const filteredCharts = computed(() => {
    const q = chartSearch.value.trim().toLowerCase();
    return q ? myCharts.value.filter((c) => (c.name || '').toLowerCase().includes(q)) : myCharts.value;
});

function editChart(chart) {
    backfilling = true;
    const dataset = chart.datasetConfig || {};
    const savedMetrics = Array.isArray(dataset.metrics) && dataset.metrics.length ? dataset.metrics : chart.metrics || [];
    const parsedMetrics = parseMetrics(savedMetrics);
    form.value.name = chart.name || '';
    form.value.chartType = chart.chartType || 'Bar';
    form.value.dataSourceId = chart.dataSourceId || null;
    form.value.datasetId = dataset.datasetId || chart.chartConfig.datasetId || null;
    form.value.schema = chart.chartConfig.schema || null;
    form.value.tableName = chart.chartConfig.tableName || null;
    form.value.dimensions = [...(chart.dimensions || [])];
    form.value.metrics = parsedMetrics.aggregate ? parsedMetrics.columns : [...savedMetrics];
    form.value.metricAgg = parsedMetrics.aggregate || null;
    form.value.having = backfillHaving(dataset);
    form.value.timeColumn = dataset.timeColumn || chart.chartConfig.timeColumn || null;
    form.value.timeGrain = dataset.timeGrain || chart.chartConfig.timeGrain || null;
    form.value.filters = [...(chart.chartConfig.filters || [])];
    form.value.color = PALETTE[0];
    // 数据集模式：列选项来自数据集声明列（columnsJson），无声明则预览推导
    if (form.value.datasetId) {
        const datasetRecord = datasets.value.find((d) => d.id === form.value.datasetId);
        if (datasetRecord) {
            const cols = datasetColumnOptions(datasetRecord);
            if (cols.length) {
                availableColumns.value = cols;
            } else {
                availableColumns.value = [];
                inferColumnsFromDataset(form.value.datasetId, chart.dataSourceId);
            }
        }
    }
    chartId.value = chart.id;
    isDirty.value = false;
    activeTab.value = 0;
    nextTick(() => {
        backfilling = false;
    });
}

async function togglePublish(chart) {
    const target = chart.shareStatus === 1 ? 0 : 1;
    try {
        await chartsApi.update(chart.id, { shareStatus: target });
        chart.shareStatus = target;
        chart.published = target === 1;
        toast.add({ severity: 'success', summary: target === 1 ? t('explore.published') : t('explore.saved'), detail: t('explore.chartSaved'), life: 2500 });
    } catch (e) {
        chart.published = chart.shareStatus === 1;
        console.error('Failed to toggle publish', e);
        toast.add({ severity: 'error', summary: t('explore.publishFailed'), detail: e?.response?.data?.message || t('explore.saveFailedMsg'), life: 3000 });
    }
}

function confirmDelete(chart) {
    confirm.require({
        message: t('explore.deleteConfirm'),
        header: t('common.confirm'),
        icon: 'pi pi-exclamation-triangle',
        acceptLabel: t('common.delete'),
        rejectLabel: t('common.cancel'),
        accept: async () => {
            try {
                await chartsApi.deleteChart(chart.id);
                await loadMyCharts();
                toast.add({ severity: 'success', summary: t('explore.deleted'), detail: t('explore.chartDeleted'), life: 2500 });
            } catch (e) {
                console.error('Failed to delete chart', e);
                toast.add({ severity: 'error', summary: t('explore.deleteFailed'), detail: e?.response?.data?.message || t('explore.deleteFailedMsg'), life: 3000 });
            }
        }
    });
}
</script>

<template>
    <div class="explore-page p-4">
        <ConfirmDialog />
        <TabView v-model:activeIndex="activeTab" @tab-change="onTabChange">
            <TabPanel :header="t('explore.newChart')">
                <Splitter style="height: 640px">
                    <SplitterPanel :size="20" :minSize="15" class="p-3 overflow-auto">
                        <div class="font-medium mb-2">{{ t('explore.dataPanel') }}</div>
                        <div class="flex flex-col gap-3">
                            <div class="field">
                                <label>{{ t('explore.dataSource') }}</label>
                                <Dropdown v-model="form.dataSourceId" :options="dataSources" optionLabel="name" optionValue="id" :placeholder="t('explore.selectDataSource')" class="w-full" @change="clearDataset" />
                            </div>
                            <div class="field">
                                <label>虚拟数据集 <span class="text-xs text-surface-400">（可选：以 SQL 数据集聚合建图）</span></label>
                                <Dropdown
                                    v-model="form.datasetId"
                                    :options="datasetOptions"
                                    optionLabel="label"
                                    optionValue="value"
                                    placeholder="选择数据集（留空用物理表）"
                                    class="w-full"
                                    :showClear="true"
                                    @clear="clearDataset"
                                />
                                <div class="text-xs text-surface-400 mt-1">数据集可在左侧导航"虚拟数据集"页维护（SQL/计算列）。</div>
                            </div>
                            <div v-if="!datasetMode" class="field">
                                <label>{{ t('explore.schema') }}</label>
                                <Dropdown v-model="form.schema" :options="schemas" optionLabel="label" optionValue="value" :placeholder="t('explore.selectSchema')" :loading="schemasLoading" class="w-full" />
                            </div>
                            <div v-if="!datasetMode" class="field">
                                <label>{{ t('explore.table') }}</label>
                                <Dropdown v-model="form.tableName" :options="tables" optionLabel="label" optionValue="value" :placeholder="t('explore.selectTable')" :loading="tablesLoading" class="w-full" />
                            </div>
                            <div v-if="datasetMode" class="text-xs text-green-600 dark:text-green-400">
                                <i class="pi pi-check-circle mr-1"></i>数据集模式：取数走 SQL 子查询，聚合/时间粒度/筛选同样生效。
                            </div>
                            <div class="field">
                                <label>{{ t('explore.dimensions') }}</label>
                                <MultiSelect v-model="form.dimensions" :options="availableColumns" optionLabel="label" optionValue="value" :placeholder="t('explore.dimensions')" class="w-full" />
                            </div>
                            <div class="field">
                                <label>{{ t('explore.metrics') }}</label>
                                <MultiSelect v-model="form.metrics" :options="numericColumns" optionLabel="label" optionValue="value" :placeholder="t('explore.metrics')" class="w-full" />
                            </div>
                            <div class="field">
                                <label>{{ t('explore.metricAggregate') }}</label>
                                <Dropdown v-model="form.metricAgg" :options="aggregateOptions" optionLabel="label" optionValue="value" class="w-full" />
                            </div>
                            <div class="field">
                                <label>{{ t('explore.having') }}</label>
                                <div v-for="(h, i) in form.having" :key="i" class="flex items-center gap-2">
                                    <Dropdown v-model="h.field" :options="havingFieldOptions" optionLabel="label" optionValue="value" :placeholder="t('explore.metrics')" class="w-full" />
                                    <Dropdown v-model="h.operator" :options="havingOperators" class="w-24" />
                                    <InputText v-model="h.values[0]" :placeholder="t('explore.filterValue')" class="w-full" />
                                    <Button icon="pi pi-times" text rounded severity="danger" @click="form.having.splice(i, 1)" />
                                </div>
                                <Button
                                    :label="t('explore.addHaving')"
                                    icon="pi pi-plus"
                                    text
                                    size="small"
                                    :disabled="!havingFieldOptions.length"
                                    @click="form.having.push({ field: null, operator: '>=', values: [''] })"
                                />
                                <div v-if="!havingFieldOptions.length" class="text-xs text-surface-400">{{ t('explore.havingNeedMetric') }}</div>
                            </div>
                            <div class="field">
                                <label>{{ t('explore.timeColumn') }}</label>
                                <Dropdown v-model="form.timeColumn" :options="timeColumnOptions" optionLabel="label" optionValue="value" :showClear="true" :placeholder="t('explore.timeColumn')" class="w-full" />
                            </div>
                            <div class="field">
                                <label>{{ t('explore.timeGrain') }}</label>
                                <Dropdown v-model="form.timeGrain" :options="timeGrainOptions" optionLabel="label" optionValue="value" :placeholder="t('explore.timeGrain')" class="w-full" />
                            </div>
                            <Divider />
                            <div class="font-medium">{{ t('explore.filters') }}</div>
                            <div v-for="(f, i) in form.filters" :key="i" class="flex items-center gap-2">
                                <InputText v-model="f.field" :placeholder="t('explore.filterField')" class="w-full" />
                                <Dropdown v-model="f.operator" :options="filterOperators" class="w-20" />
                                <InputText v-model="f.value" :placeholder="t('explore.filterValue')" class="w-full" />
                                <Button icon="pi pi-times" text rounded severity="danger" @click="form.filters.splice(i, 1)" />
                            </div>
                            <Button :label="t('explore.addFilter')" icon="pi pi-plus" text size="small" @click="form.filters.push({ field: '', operator: '=', value: '' })" />
                        </div>
                    </SplitterPanel>
                    <SplitterPanel :size="80" class="p-3">
                        <div class="flex flex-col h-full">
                            <div class="flex justify-between items-center mb-2 flex-wrap gap-2">
                                <InputText v-model="form.name" :placeholder="t('explore.chartNamePlaceholder')" class="w-80" />
                                <div class="flex gap-2">
                                    <Button :label="t('explore.run')" icon="pi pi-play" severity="primary" @click="previewRef?.run()" />
                                    <Button :label="t('explore.save')" icon="pi pi-check" severity="secondary" outlined @click="saveChart(false)" />
                                    <Button :label="t('explore.saveAndPublish')" icon="pi pi-send" severity="success" outlined @click="saveChart(true)" />
                                    <Button :label="t('explore.addToDashboard')" icon="pi pi-th-large" outlined @click="goToDashboard" />
                                </div>
                            </div>
                            <ChartPreview ref="previewRef" :type="form.chartType" :config="form" :data-source-id="form.dataSourceId" :chart-name="form.name" :chart-id="chartId" height="480px" @saved="handleSaved" />
                            <Accordion class="w-full mt-3">
                                <AccordionPanel v-for="g in chartGroups" :key="g.key" :value="g.key">
                                    <AccordionHeader>{{ g.label }}</AccordionHeader>
                                    <AccordionContent>
                                        <div class="flex gap-2 flex-wrap">
                                            <Button
                                                v-for="c in g.items"
                                                :key="c.name"
                                                :label="c.name"
                                                :icon="c.icon"
                                                :severity="form.chartType === c.name ? 'primary' : 'secondary'"
                                                :outlined="form.chartType !== c.name"
                                                size="small"
                                                @click="
                                                    form.chartType = c.name;
                                                    isDirty = true;
                                                "
                                            />
                                        </div>
                                    </AccordionContent>
                                </AccordionPanel>
                            </Accordion>
                        </div>
                    </SplitterPanel>
                </Splitter>
            </TabPanel>
            <TabPanel :header="t('explore.myCharts')">
                <Toolbar class="mb-3">
                    <template #start>
                        <InputText v-model="chartSearch" :placeholder="t('explore.searchCharts')" class="w-80" />
                    </template>
                    <template #end>
                        <Button :label="t('explore.newChart')" icon="pi pi-plus" size="small" @click="activeTab = 0" />
                    </template>
                </Toolbar>
                <DataTable :value="filteredCharts" :loading="chartsLoading" stripedRows :paginator="true" :rows="10" :rowsPerPageOptions="[10, 20, 50]" class="p-datatable-sm">
                    <Column field="name" :header="t('explore.chartName')" sortable />
                    <Column field="chartType" :header="t('explore.chartType')" sortable />
                    <Column field="updatedAt" :header="t('dashboard.updatedAt')" v-if="false" />
                    <Column :header="t('explore.preview')">
                        <template #body="{ data }">
                            <Tag :value="data.chartType" severity="info" />
                        </template>
                    </Column>
                    <Column :header="t('explore.published')">
                        <template #body="{ data }">
                            <ToggleSwitch v-model="data.published" @change="togglePublish(data)" />
                        </template>
                    </Column>
                    <Column :header="t('common.edit')" style="width: 8rem">
                        <template #body="{ data }">
                            <Button icon="pi pi-pencil" text rounded @click="editChart(data)" />
                        </template>
                    </Column>
                    <Column :header="t('common.delete')" style="width: 8rem">
                        <template #body="{ data }">
                            <Button icon="pi pi-trash" text rounded severity="danger" @click="confirmDelete(data)" />
                        </template>
                    </Column>
                    <template #empty>
                        <div class="p-4 text-center">
                            <i class="pi pi-chart-bar text-3xl text-color-secondary mb-2"></i>
                            <div>{{ t('explore.noCharts') }}</div>
                            <div class="text-sm text-color-secondary mt-1">{{ t('explore.myChartsHint') }}</div>
                        </div>
                    </template>
                </DataTable>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped>
.explore-page {
    min-height: 100%;
}
</style>
