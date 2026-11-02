<script setup>
import { ref, computed, watch, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { getById as getDashboard, create as createDashboard, update as updateDashboard, publish } from '@/api/dashboards';
import { list as listDatasources, getSchemas, getTables, getColumns } from '@/api/datasources';
import * as chartsApi from '@/api/charts';
import 'echarts';
import VChart from 'vue-echarts';
import { t } from '@/i18n';
import { CHART_TYPES, buildChartOption, typeNameMap, chartTypeNames as registryChartTypes } from '@/utils/chartOptions';
import DashboardRuntime from '@/components/DashboardRuntime.vue';

const route = useRoute();
const router = useRouter();
const toast = useToast();
const loading = ref(false);

const dashboardTitle = ref(t('viz.untitledDashboard'));
const dashboardDescription = ref('');
const dashboardId = ref(null);
const isEditMode = ref(false);

const savedCharts = ref([]);

const chartItems = computed(() => [...CHART_TYPES.map((c) => ({ name: c.name, icon: c.icon })), { name: 'Rich Text', icon: 'pi pi-file-edit' }]);

const componentCategories = computed(() => [
    {
        name: t('viz.catCharts'),
        icon: 'pi pi-chart-bar',
        items: chartItems.value
    },
    {
        name: t('explore.myCharts'),
        icon: 'pi pi-bookmark',
        items: savedCharts.value.map((c) => ({
            name: c.name || c.chartType,
            icon: 'pi pi-chart-line',
            chartId: c.id,
            chartType: c.chartType,
            dataSourceId: c.dataSourceId,
            dimensions: c.dimensions || [],
            metrics: c.metrics || [],
            chartConfig: c.chartConfig || {}
        }))
    },
    {
        name: t('viz.catLayout'),
        icon: 'pi pi-th-large',
        items: [
            { name: 'Title', icon: 'pi pi-heading' },
            { name: 'Text', icon: 'pi pi-paragraph' },
            { name: 'Image', icon: 'pi pi-image' },
            { name: 'Divider', icon: 'pi pi-minus' },
            { name: 'Tab', icon: 'pi pi-th-large' },
            { name: 'Container', icon: 'pi pi-square' }
        ]
    },
    {
        name: t('viz.catFilters'),
        icon: 'pi pi-filter',
        items: [
            { name: 'Date', icon: 'pi pi-calendar' },
            { name: 'Dropdown', icon: 'pi pi-chevron-down' },
            { name: 'Search', icon: 'pi pi-search' },
            { name: 'Slider', icon: 'pi pi-sliders-h' },
            { name: 'Tree', icon: 'pi pi-sitemap' }
        ]
    }
]);

const canvasWidgets = ref([]);
const previewMode = ref(false);

const dataSources = ref([]);

const chartTypes = ref([]);
const selectedChartType = ref('Bar');

const animationEnabled = ref(true);
const activeTab = ref('data');

const widgetColors = ['#6366f1', '#8b5cf6', '#ec4899', '#ef4444', '#f59e0b', '#10b981', '#06b6d4', '#64748b'];

const dimensionInput = ref('');
const metricInput = ref('');

const availableColumns = ref([]);
const columnLoading = ref(false);

const numericColumnTypes = new Set(['int', 'integer', 'bigint', 'decimal', 'float', 'double', 'number', 'numeric']);
const numericColumns = computed(() => availableColumns.value.filter((c) => numericColumnTypes.has(c.type.toLowerCase())));

const clickActionOptions = computed(() => [
    { label: t('viz.clickNone'), value: 'None' },
    { label: t('viz.clickDrillDown'), value: 'DrillDown' },
    { label: t('viz.clickDetailPopup'), value: 'DetailPopup' },
    { label: t('viz.clickNavigate'), value: 'Navigate' }
]);

const typeIconMap = Object.fromEntries(CHART_TYPES.map((c) => [c.name, c.icon]));
typeIconMap['Rich Text'] = 'pi pi-file-edit';
typeIconMap.Title = 'pi pi-heading';
typeIconMap.Text = 'pi pi-paragraph';
typeIconMap.Image = 'pi pi-image';
typeIconMap.Divider = 'pi pi-minus';
typeIconMap.Tab = 'pi pi-th-large';
typeIconMap.Container = 'pi pi-square';
typeIconMap.Date = 'pi pi-calendar';
typeIconMap.Dropdown = 'pi pi-chevron-down';
typeIconMap.Search = 'pi pi-search';
typeIconMap.Slider = 'pi pi-sliders-h';
typeIconMap.Tree = 'pi pi-sitemap';

const chartTypeNames = registryChartTypes;

const selectedWidget = ref(null);

const draggedItem = ref(null);

const nextRow = computed(() => canvasWidgets.value.length + 1);

const tables = ref([]);
const tablesLoading = ref(false);
let columnReqId = 0;

watch(
    () => selectedWidget.value?.dataSourceId,
    async (newDsId) => {
        const reqId = ++columnReqId;
        tables.value = [];
        availableColumns.value = [];
        if (selectedWidget.value) selectedWidget.value.tableName = null;
        if (!newDsId) return;
        tablesLoading.value = true;
        try {
            const schemasRes = await getSchemas(newDsId);
            if (reqId !== columnReqId) return;
            const schemas = schemasRes.data || [];
            const tablesResList = await Promise.all(schemas.map((s) => getTables(newDsId, s)));
            if (reqId !== columnReqId) return;
            const allTables = [];
            tablesResList.forEach((res, i) => {
                const schema = schemas[i];
                (res.data || []).forEach((t) => {
                    const name = typeof t === 'string' ? t : t.name || t.tableName;
                    allTables.push({ label: schema ? `${schema}.${name}` : name, value: name, schema });
                });
            });
            tables.value = allTables;
        } catch (e) {
            if (reqId !== columnReqId) return;
            console.error('Failed to load tables', e);
            toast.add({ severity: 'warn', summary: t('viz.tables'), detail: t('viz.failedLoadTables'), life: 5000 });
        } finally {
            if (reqId === columnReqId) tablesLoading.value = false;
        }
    }
);

watch(
    () => selectedWidget.value?.tableName,
    async (newTable, oldTable) => {
        availableColumns.value = [];
        if (selectedWidget.value && oldTable && newTable !== oldTable) {
            selectedWidget.value.dimensions = [];
            selectedWidget.value.metrics = [];
        }
        if (!newTable || !selectedWidget.value?.dataSourceId) return;
        const reqId = ++columnReqId;
        columnLoading.value = true;
        try {
            const dsId = selectedWidget.value.dataSourceId;
            const matched = tables.value.filter((t) => t.value === newTable);
            const colsResList = await Promise.all(matched.map((t) => getColumns(dsId, t.schema, t.value)));
            if (reqId !== columnReqId) return;
            const seen = new Set();
            const cols = [];
            colsResList.forEach((res) => {
                (res.data || []).forEach((col) => {
                    const colName = col.columnName || col.name || col;
                    if (!seen.has(colName)) {
                        seen.add(colName);
                        cols.push({ label: colName, value: colName, type: col.dataType || 'string' });
                    }
                });
            });
            availableColumns.value = cols;
        } catch (e) {
            if (reqId !== columnReqId) return;
            console.error('Failed to load columns', e);
            toast.add({ severity: 'warn', summary: t('viz.columns'), detail: t('viz.failedLoadColumns'), life: 5000 });
        } finally {
            if (reqId === columnReqId) columnLoading.value = false;
        }
    }
);

function pushUndo() {
    undoStack.value.push(JSON.parse(JSON.stringify(canvasWidgets.value)));
    redoStack.value = [];
}

const undoStack = ref([]);
const redoStack = ref([]);

function selectWidget(w) {
    selectedWidget.value = w;
    selectedChartType.value = w.type;
}

function handleDrop(e) {
    e.preventDefault();
    e.stopPropagation();
    const col = 1;
    const row = nextRow.value;
    if (!draggedItem.value) return;
    pushUndo();

    if (draggedItem.value.chartId) {
        const src = draggedItem.value;
        const newWidget = {
            id: Date.now(),
            label: src.name,
            type: src.chartType,
            col,
            row,
            w: 6,
            h: 3,
            color: widgetColors[canvasWidgets.value.length % widgetColors.length],
            dimensions: [...(src.dimensions || [])],
            metrics: [...(src.metrics || [])],
            dataSourceId: src.dataSourceId,
            tableName: src.chartConfig?.tableName || null,
            chartId: src.chartId,
            clickAction: 'None',
            hoverTooltip: true,
            crossFiltering: false,
            drillFields: [],
            navigateUrl: ''
        };
        canvasWidgets.value.push(newWidget);
        selectedWidget.value = newWidget;
        draggedItem.value = null;
        toast.add({ severity: 'success', summary: t('viz.added'), detail: t('viz.addedToCanvas', { label: newWidget.label }), life: 2000 });
        return;
    }

    const newWidget = {
        id: Date.now(),
        label: draggedItem.value.name,
        type: draggedItem.value.type || draggedItem.value.name,
        col,
        row,
        w: 6,
        h: 3,
        color: widgetColors[canvasWidgets.value.length % widgetColors.length],
        dimensions: [],
        metrics: [],
        dataSourceId: null,
        tableName: null,
        chartId: null,
        clickAction: 'None',
        hoverTooltip: true,
        crossFiltering: false,
        drillFields: [],
        navigateUrl: ''
    };
    canvasWidgets.value.push(newWidget);
    selectedWidget.value = newWidget;
    draggedItem.value = null;
    toast.add({ severity: 'success', summary: t('viz.added'), detail: t('viz.addedToCanvas', { label: newWidget.label }), life: 2000 });
}

function handleDragOver(e) {
    e.preventDefault();
    if (e.dataTransfer) e.dataTransfer.dropEffect = 'copy';
}

function handleDragStart(item, e) {
    draggedItem.value = item;
    if (e && e.dataTransfer) {
        e.dataTransfer.setData('text/plain', item.name || item.label || '');
        e.dataTransfer.effectAllowed = 'copy';
    }
}

function removeWidget(id) {
    const w = canvasWidgets.value.find((x) => x.id === id);
    if (!w) return;
    pushUndo();
    canvasWidgets.value = canvasWidgets.value.filter((x) => x.id !== id);
    if (selectedWidget.value?.id === id) selectedWidget.value = null;
}

onMounted(async () => {
    loading.value = true;
    try {
        const [typesRes, dsRes] = await Promise.all([chartsApi.getTypes(), listDatasources()]);
        const types = typesRes.data || [];
        chartTypes.value = types.length > 0 ? types.map((t) => typeNameMap[t.type] || t.name || t.type) : CHART_TYPES.map((c) => c.name);
        const dsList = dsRes.data || [];
        dataSources.value = dsList.map((d) => ({ id: d.id, name: d.name || d }));

        if (route.params && route.params.id && route.params.id !== 'new') {
            isEditMode.value = true;
            await loadDashboard(route.params.id);
        }

        try {
            const chartsRes = await chartsApi.list();
            const list = chartsRes.data || [];
            savedCharts.value = list.map((c) => ({
                ...c,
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
                })()
            }));
        } catch (e) {
            console.error('Failed to load saved charts', e);
        }

        if (route.query && route.query.id && !isEditMode.value) {
            try {
                const chartRes = await chartsApi.getById(route.query.id);
                const c = chartRes.data;
                if (c) {
                    let dims = [],
                        metrics = [],
                        cfg = {};
                    try {
                        dims = JSON.parse(c.datasetConfigJson || '{}').dimensions || [];
                    } catch (e) {
                        /* 忽略：剪贴板/快照类非关键失败 */
                    }
                    try {
                        metrics = JSON.parse(c.datasetConfigJson || '{}').metrics || [];
                    } catch (e) {
                        /* 忽略：剪贴板/快照类非关键失败 */
                    }
                    try {
                        cfg = JSON.parse(c.chartConfigJson || '{}');
                    } catch (e) {
                        /* 忽略：剪贴板/快照类非关键失败 */
                    }
                    const widget = {
                        id: Date.now(),
                        label: c.name || c.chartType,
                        type: c.chartType || 'Bar',
                        col: 1,
                        row: 1,
                        w: 6,
                        h: 3,
                        color: widgetColors[0],
                        dimensions: dims,
                        metrics,
                        dataSourceId: c.dataSourceId,
                        tableName: cfg.tableName || null,
                        chartId: c.id,
                        clickAction: 'None',
                        hoverTooltip: true,
                        crossFiltering: false,
                        drillFields: [],
                        navigateUrl: ''
                    };
                    canvasWidgets.value = [widget];
                    selectedWidget.value = widget;
                    toast.add({ severity: 'success', summary: t('explore.addToDashboard'), detail: t('explore.chartSaved'), life: 2500 });
                }
            } catch (e) {
                console.error('Failed to load chart for dashboard', e);
                toast.add({ severity: 'error', summary: t('explore.loadFailed'), detail: e.message, life: 3000 });
            }
        }
    } catch (e) {
        console.error('Failed to initialize editor', e);
        toast.add({ severity: 'error', summary: t('viz.initFailed'), detail: t('viz.initFailedDetail'), life: 5000 });
    } finally {
        loading.value = false;
    }
});

async function loadDashboard(id) {
    try {
        const res = await getDashboard(id);
        const dash = res.data?.dashboard;
        const charts = res.data?.charts || [];
        dashboardId.value = dash?.id;
        dashboardTitle.value = dash?.name || t('viz.untitledDashboard');
        dashboardDescription.value = dash?.description || '';
        if (dash?.layoutJson) {
            try {
                canvasWidgets.value = JSON.parse(dash.layoutJson);
            } catch (e) {
                canvasWidgets.value = [];
            }
        }
        const chartMap = {};
        charts.forEach((c) => {
            chartMap[c.id] = c;
        });
        canvasWidgets.value.forEach((w) => {
            const chart = w.chartId && chartMap[w.chartId];
            if (chart) {
                w.chartType = w.chartType || chart.chartType;
                w.chartConfig = w.chartConfig || chart.chartConfigJson;
                w.datasetConfig = w.datasetConfig || chart.datasetConfigJson;
                w.dataSourceId = w.dataSourceId || chart.dataSourceId;
            }
            w.dimensions = w.dimensions || [];
            w.metrics = w.metrics || [];
            w.clickAction = w.clickAction || 'None';
            w.hoverTooltip = w.hoverTooltip !== false;
            w.crossFiltering = !!w.crossFiltering;
            w.drillFields = w.drillFields || [];
            w.navigateUrl = w.navigateUrl || '';
        });
    } catch (e) {
        console.error('Failed to load dashboard', e);
        toast.add({ severity: 'error', summary: t('viz.loadFailed'), detail: e.message, life: 3000 });
    }
}

async function saveDashboard() {
    loading.value = true;
    try {
        await Promise.all(
            canvasWidgets.value.map(async (w) => {
                const chartData = {
                    name: w.label,
                    chartType: w.type,
                    dataSourceId: w.dataSourceId,
                    chartConfigJson: JSON.stringify(w.chartConfig || {}),
                    datasetConfigJson: JSON.stringify({ dimensions: w.dimensions || [], metrics: w.metrics || [] })
                };
                try {
                    if (w.chartId) {
                        await chartsApi.update(w.chartId, chartData);
                    } else {
                        const chartRes = await chartsApi.create(chartData);
                        w.chartId = chartRes.data?.id;
                    }
                } catch (e) {
                    console.error('Failed to save chart', w.label, e);
                }
            })
        );

        const data = {
            name: dashboardTitle.value,
            description: dashboardDescription.value,
            layoutJson: JSON.stringify(canvasWidgets.value)
        };

        if (isEditMode.value && dashboardId.value) {
            await updateDashboard(dashboardId.value, data);
            toast.add({ severity: 'success', summary: t('viz.saved'), detail: t('viz.dashboardUpdated'), life: 2000 });
        } else {
            const res = await createDashboard(data);
            dashboardId.value = res.data?.id;
            if (dashboardId.value) {
                router.replace({ name: 'visualize-edit', params: { id: dashboardId.value } });
            }
            isEditMode.value = true;
            toast.add({ severity: 'success', summary: t('viz.created'), detail: t('viz.dashboardCreated'), life: 2000 });
        }
    } catch (e) {
        console.error('Failed to save dashboard', e);
        toast.add({ severity: 'error', summary: t('viz.saveFailed'), detail: e.message || t('viz.unableToSave'), life: 3000 });
    } finally {
        loading.value = false;
    }
}

async function publishDashboard() {
    if (!dashboardId.value) {
        await saveDashboard();
    }
    if (dashboardId.value) {
        try {
            await publish(dashboardId.value);
            toast.add({ severity: 'success', summary: t('viz.published'), detail: t('viz.shareToggled'), life: 2000 });
        } catch (e) {
            console.error('Failed to publish dashboard', e);
        }
    }
}

function undoAction() {
    if (undoStack.value.length === 0) {
        toast.add({ severity: 'warn', summary: t('viz.undo'), detail: t('viz.nothingToUndo'), life: 2000 });
        return;
    }
    redoStack.value.push(JSON.parse(JSON.stringify(canvasWidgets.value)));
    canvasWidgets.value = undoStack.value.pop();
}

function redoAction() {
    if (redoStack.value.length === 0) {
        toast.add({ severity: 'warn', summary: t('viz.redo'), detail: t('viz.nothingToRedo'), life: 2000 });
        return;
    }
    undoStack.value.push(JSON.parse(JSON.stringify(canvasWidgets.value)));
    canvasWidgets.value = redoStack.value.pop();
}

async function previewDashboard() {
    if (!dashboardId.value) {
        toast.add({ severity: 'warn', summary: t('viz.preview'), detail: t('viz.saveFirst'), life: 2000 });
        return;
    }
    previewMode.value = true;
}

async function exportDashboard() {
    if (!dashboardId.value) {
        toast.add({ severity: 'warn', summary: t('viz.export'), detail: t('viz.saveFirst'), life: 2000 });
        return;
    }
    try {
        toast.add({ severity: 'info', summary: t('viz.export'), detail: t('viz.exporting'), life: 2000 });
        const res = await getDashboard(dashboardId.value);
        const blob = new Blob([JSON.stringify(res.data, null, 2)], { type: 'application/json' });
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute('download', `${dashboardTitle.value || 'dashboard'}.json`);
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
        toast.add({ severity: 'success', summary: t('viz.exported'), detail: t('viz.exportedOk'), life: 3000 });
    } catch (e) {
        console.error('Export failed', e);
        toast.add({ severity: 'error', summary: t('viz.exportFailed'), detail: e.message || t('viz.unableToExport'), life: 3000 });
    }
}

function addDimension() {
    if (dimensionInput.value && selectedWidget.value) {
        pushUndo();
        if (!selectedWidget.value.dimensions) selectedWidget.value.dimensions = [];
        selectedWidget.value.dimensions.push(dimensionInput.value);
        dimensionInput.value = '';
    }
}

function addMetric() {
    if (metricInput.value && selectedWidget.value) {
        pushUndo();
        if (!selectedWidget.value.metrics) selectedWidget.value.metrics = [];
        selectedWidget.value.metrics.push(metricInput.value);
        metricInput.value = '';
    }
}

function onChartTypeChange(e) {
    if (selectedWidget.value) {
        pushUndo();
        selectedWidget.value.type = e.value;
        selectedWidget.value.label = e.value;
    }
}

function setWidgetColor(color) {
    if (selectedWidget.value) {
        pushUndo();
        selectedWidget.value.color = color;
    }
}

function isChartWidget(w) {
    return chartTypeNames.has(w.type);
}
</script>

<template>
    <div class="card">
        <Toolbar class="mb-4">
            <template #start>
                <div class="flex items-center gap-3">
                    <i class="pi pi-chart-bar text-primary text-xl"></i>
                    <InputText v-model="dashboardTitle" class="w-64" />
                </div>
            </template>
            <template #end>
                <div class="flex flex-wrap gap-2">
                    <Button icon="pi pi-undo" severity="secondary" text rounded @click="undoAction" />
                    <Button icon="pi pi-redo" severity="secondary" text rounded @click="redoAction" />
                    <Button :label="t('viz.save')" icon="pi pi-check" severity="primary" @click="saveDashboard" :loading="loading" />
                    <Button :label="t('viz.preview')" icon="pi pi-eye" severity="secondary" outlined @click="previewDashboard" />
                    <Button :label="t('viz.publish')" icon="pi pi-send" severity="success" outlined @click="publishDashboard" />
                    <Button :label="t('viz.export')" icon="pi pi-download" severity="contrast" outlined @click="exportDashboard" />
                </div>
            </template>
        </Toolbar>

        <Splitter style="height: 600px">
            <SplitterPanel :size="20" :minSize="15">
                <Accordion :value="[0, 1, 2]">
                    <AccordionPanel v-for="(cat, ci) in componentCategories" :key="ci" :value="ci">
                        <AccordionHeader>
                            <div class="flex items-center gap-2 text-sm">
                                <i :class="[cat.icon, 'text-primary text-sm']"></i>
                                <span>{{ cat.name }}</span>
                            </div>
                        </AccordionHeader>
                        <AccordionContent>
                            <div class="grid grid-cols-2 gap-2">
                                <div
                                    v-for="item in cat.items"
                                    :key="item.chartId || item.name"
                                    class="flex flex-col items-center gap-1 p-2 rounded cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-700 transition-colors text-xs"
                                    draggable="true"
                                    @dragstart="handleDragStart(item, $event)"
                                >
                                    <i :class="[item.icon, 'text-lg text-primary']"></i>
                                    <span>{{ item.name }}</span>
                                </div>
                            </div>
                        </AccordionContent>
                    </AccordionPanel>
                </Accordion>
            </SplitterPanel>

            <SplitterPanel :size="55" :minSize="40">
                <div class="relative h-full overflow-hidden" :class="selectedWidget ? 'canvas-active' : ''" @drop="handleDrop" @dragover="handleDragOver">
                    <div class="canvas-grid absolute inset-0"></div>
                    <div
                        v-for="w in canvasWidgets"
                        :key="w.id"
                        class="absolute canvas-widget"
                        :class="selectedWidget?.id === w.id ? 'canvas-widget-selected' : ''"
                        :style="{ top: ((w.row || 1) - 1) * 200 + 'px', left: 0, width: '50%', height: '200px' }"
                        @click.stop="selectWidget(w)"
                    >
                        <template v-if="isChartWidget(w)">
                            <div class="flex flex-col h-full">
                                <div class="flex-1 min-h-0 p-1">
                                    <VChart v-if="buildChartOption(w.type, w)" :option="buildChartOption(w.type, w)" autoresize style="height: 100%; width: 100%" />
                                    <div v-else-if="w.type === 'Table'" class="h-full flex flex-col p-1 overflow-auto">
                                        <table class="w-full text-xs border-collapse">
                                            <thead>
                                                <tr>
                                                    <th v-for="d in w.dimensions?.length ? w.dimensions : [t('viz.dimension')]" :key="d" class="border border-surface-300 px-2 py-1 bg-surface-100 text-left font-medium">{{ d }}</th>
                                                    <th v-for="m in w.metrics?.length ? w.metrics : [t('viz.value')]" :key="m" class="border border-surface-300 px-2 py-1 bg-surface-100 text-left font-medium">{{ m }}</th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                <tr v-for="i in 5" :key="i">
                                                    <td v-for="d in w.dimensions?.length ? w.dimensions : [t('viz.dimension')]" :key="d" class="border border-surface-300 px-2 py-1">{{ d }} {{ i }}</td>
                                                    <td v-for="m in w.metrics?.length ? w.metrics : [t('viz.value')]" :key="m" class="border border-surface-300 px-2 py-1">{{ i * 13 + i * 7 }}</td>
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
                        <div v-if="w.id === selectedWidget?.id" class="absolute -top-2 -right-2 z-20">
                            <Button icon="pi pi-times" severity="danger" rounded text size="small" @click.stop="removeWidget(w.id)" />
                        </div>
                    </div>
                    <div v-if="!canvasWidgets.length" class="absolute inset-0 flex items-center justify-center pointer-events-none">
                        <div class="flex flex-col items-center gap-2 text-surface-400">
                            <i class="pi pi-th-large text-3xl"></i>
                            <span class="text-sm">{{ t('viz.dragHint') }}</span>
                        </div>
                    </div>
                </div>
            </SplitterPanel>

            <SplitterPanel :size="25" :minSize="15">
                <Tabs v-model:value="activeTab">
                    <TabList>
                        <TabPanel value="data">{{ t('viz.tabData') }}</TabPanel>
                        <TabPanel value="style">{{ t('viz.tabStyle') }}</TabPanel>
                        <TabPanel value="interaction">{{ t('viz.tabInteraction') }}</TabPanel>
                    </TabList>
                    <TabPanels>
                        <TabPanel value="data">
                            <div v-if="selectedWidget" class="flex flex-col gap-3">
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.dataSource') }}</label>
                                    <Select v-model="selectedWidget.dataSourceId" :options="dataSources" optionLabel="name" optionValue="id" class="w-full" :placeholder="t('viz.phSelectDataSource')" :showClear="true" />
                                    <div v-if="dataSources.length === 0" class="text-xs text-orange-500 mt-1">{{ t('viz.noDsConfigured') }}</div>
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.table') }}</label>
                                    <Select
                                        v-model="selectedWidget.tableName"
                                        :options="tables"
                                        optionLabel="label"
                                        optionValue="value"
                                        class="w-full"
                                        :placeholder="t('viz.phSelectTable')"
                                        :loading="tablesLoading"
                                        :disabled="!selectedWidget.dataSourceId"
                                        :showClear="true"
                                    />
                                    <div v-if="!selectedWidget.dataSourceId" class="text-xs text-surface-400 mt-1">{{ t('viz.selectDsFirst') }}</div>
                                </div>
                                <Divider />
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.dimensions') }}</label>
                                    <MultiSelect
                                        v-model="selectedWidget.dimensions"
                                        :options="availableColumns"
                                        optionLabel="label"
                                        optionValue="value"
                                        class="w-full"
                                        :loading="columnLoading"
                                        :disabled="!selectedWidget.tableName"
                                        :placeholder="t('viz.phSelectDims')"
                                        display="chip"
                                    />
                                    <div v-if="!selectedWidget.tableName" class="text-xs text-surface-400 mt-1">{{ t('viz.selectTableFirst') }}</div>
                                    <div class="flex gap-1 mt-1">
                                        <InputText v-model="dimensionInput" :placeholder="t('viz.phCustom')" size="small" class="flex-1" @keydown.enter="addDimension" />
                                        <Button icon="pi pi-plus" size="small" severity="secondary" @click="addDimension" />
                                    </div>
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.metrics') }}</label>
                                    <MultiSelect
                                        v-model="selectedWidget.metrics"
                                        :options="numericColumns"
                                        optionLabel="label"
                                        optionValue="value"
                                        class="w-full"
                                        :loading="columnLoading"
                                        :disabled="!selectedWidget.tableName"
                                        :placeholder="t('viz.phSelectMetrics')"
                                        display="chip"
                                    />
                                    <div v-if="!selectedWidget.tableName" class="text-xs text-surface-400 mt-1">{{ t('viz.selectTableFirst') }}</div>
                                    <div class="flex gap-1 mt-1">
                                        <InputText v-model="metricInput" :placeholder="t('viz.phCustom')" size="small" class="flex-1" @keydown.enter="addMetric" />
                                        <Button icon="pi pi-plus" size="small" severity="secondary" @click="addMetric" />
                                    </div>
                                </div>
                            </div>
                            <div v-else class="text-surface-400 text-sm p-4 text-center">{{ t('viz.selectWidget') }}</div>
                        </TabPanel>
                        <TabPanel value="style">
                            <div v-if="selectedWidget" class="flex flex-col gap-3">
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.chartType') }}</label>
                                    <SelectButton v-model="selectedChartType" :options="chartTypes" @change="onChartTypeChange" />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.colorPalette') }}</label>
                                    <div class="flex gap-1 flex-wrap">
                                        <div
                                            v-for="c in widgetColors"
                                            :key="c"
                                            class="w-6 h-6 rounded-full cursor-pointer border-2"
                                            :style="{ backgroundColor: c, borderColor: selectedWidget?.color === c ? 'var(--p-primary-color)' : 'var(--p-surface-300)' }"
                                            @click="setWidgetColor(c)"
                                        ></div>
                                    </div>
                                </div>
                                <div class="flex items-center justify-between">
                                    <span class="text-sm text-surface-600">{{ t('viz.animation') }}</span>
                                    <ToggleSwitch v-model="animationEnabled" />
                                </div>
                            </div>
                            <div v-else class="text-surface-400 text-sm p-4 text-center">{{ t('viz.selectWidget') }}</div>
                        </TabPanel>
                        <TabPanel value="interaction">
                            <div v-if="selectedWidget" class="flex flex-col gap-3">
                                <div class="flex items-center justify-between">
                                    <span class="text-sm text-surface-600">{{ t('viz.clickAction') }}</span>
                                    <Select v-model="selectedWidget.clickAction" :options="clickActionOptions" optionLabel="label" optionValue="value" class="w-40" />
                                </div>
                                <div v-if="selectedWidget.clickAction === 'DrillDown'" class="flex flex-col gap-1">
                                    <label class="text-xs text-surface-500 block">{{ t('dashboardRuntime.drillFields') }}</label>
                                    <MultiSelect v-model="selectedWidget.drillFields" :options="availableColumns" optionLabel="label" optionValue="value" class="w-full" :placeholder="t('viz.phSelectDims')" display="chip" />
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
                    </TabPanels>
                </Tabs>
            </SplitterPanel>
        </Splitter>

        <Dialog v-model:visible="previewMode" :header="dashboardTitle" modal :style="{ width: '80vw', maxHeight: '80vh' }">
            <DashboardRuntime v-if="dashboardId" mode="preview" :dashboard-id="dashboardId" />
        </Dialog>
    </div>
</template>

<style lang="scss" scoped>
.canvas-grid {
    background-image: linear-gradient(rgba(0, 0, 0, 0.04) 1px, transparent 1px), linear-gradient(90deg, rgba(0, 0, 0, 0.04) 1px, transparent 1px);
    background-size: 50% 66.67px;
    pointer-events: none;
}
.canvas-widget {
    border: 1px solid var(--p-surface-300);
    border-radius: 0.5rem;
    overflow: hidden;
    background: var(--p-surface-0);
    box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
    transition:
        border-color 0.15s,
        box-shadow 0.15s;
}
.canvas-widget-selected {
    border-color: var(--p-primary-color);
    box-shadow: 0 0 0 2px color-mix(in srgb, var(--p-primary-color) 30%, transparent);
}
</style>
