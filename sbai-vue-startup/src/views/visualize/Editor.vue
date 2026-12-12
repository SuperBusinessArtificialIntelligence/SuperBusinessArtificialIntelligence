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
import { CHART_TYPES, buildChartOption, typeNameMap, chartTypeNames as registryChartTypes, isKnownChartType } from '@/utils/chartOptions';
import { renderMarkdown } from '@/utils/markdown';
import { defaultFilterText, parseFilterDefaultText, FILTER_TYPES } from '@/utils/dashboardFilters';
import { allHaveCoords, autoPlace, canvasHeightPx, clampToGrid, contentHeightPx, defaultSize, normalizeWidgets, resolveOverlaps, ROW_STEP, widgetGridStyle } from '@/utils/gridLayout';
import { dateToSql, toDateObject } from '@/utils/dashboardFilters';
import * as annotationsApi from '@/api/annotations';
import DashboardRuntime from '@/components/DashboardRuntime.vue';

const route = useRoute();
const router = useRouter();
const toast = useToast();
const loading = ref(false);

const dashboardTitle = ref(t('viz.untitledDashboard'));
const dashboardDescription = ref('');
const dashboardId = ref(null);
const isEditMode = ref(false);
const autoRefreshSeconds = ref(0);

const autoRefreshOptions = computed(() => [
    { label: t('viz.autoRefreshOff'), value: 0 },
    { label: t('viz.everySeconds', { n: 10 }), value: 10 },
    { label: t('viz.everySeconds', { n: 30 }), value: 30 },
    { label: t('viz.everySeconds', { n: 60 }), value: 60 },
    { label: t('viz.everySeconds', { n: 300 }), value: 300 }
]);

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
            { name: 'Markdown', icon: 'pi pi-file-edit' },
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
            { name: 'Date', icon: 'pi pi-calendar', widgetType: 'Filter', filterType: 'dateRange' },
            { name: 'Dropdown', icon: 'pi pi-chevron-down', widgetType: 'Filter', filterType: 'multi' },
            { name: 'Search', icon: 'pi pi-search', widgetType: 'Filter', filterType: 'search' },
            { name: 'Slider', icon: 'pi pi-sliders-h', widgetType: 'Filter', filterType: 'range' },
            { name: 'Tree', icon: 'pi pi-sitemap', widgetType: 'Filter', filterType: 'single' }
        ]
    }
]);

const canvasWidgets = ref([]);
const previewMode = ref(false);

// ---- 全局时间范围（看板级，保存进 layoutJson 包装对象） ----
const globalTimeRange = ref({ enabled: false, timeColumn: '', timeStart: '', timeEnd: '' });
const globalTimeDialog = ref(false);
const globalTimePicker = computed({
    get: () => {
        const gt = globalTimeRange.value;
        return [toDateObject(gt.timeStart), toDateObject(gt.timeEnd)];
    },
    set: (v) => {
        const gt = globalTimeRange.value;
        if (Array.isArray(v) && v[0]) gt.timeStart = dateToSql(v[0], false)?.slice(0, 10) || '';
        if (Array.isArray(v) && v[1]) gt.timeEnd = dateToSql(v[1], true)?.slice(0, 10) || '';
    }
});

// ---- 注释层（图表交互标签页管理，走 /annotations API） ----
const widgetAnnotations = ref([]);
const annotationDraft = ref({ timeValue: '', endValue: '', label: '', color: '#ef4444' });

async function loadAnnotations() {
    if (!dashboardId.value) {
        widgetAnnotations.value = [];
        return;
    }
    try {
        const res = await annotationsApi.list({ dashboardId: dashboardId.value, chartId: selectedWidget.value?.chartId ?? undefined });
        widgetAnnotations.value = res?.data || [];
    } catch (e) {
        console.debug('annotations load skip', e);
        widgetAnnotations.value = [];
    }
}

async function addAnnotation() {
    if (!dashboardId.value || !selectedWidget.value?.chartId) return;
    if (!annotationDraft.value.timeValue) return;
    try {
        await annotationsApi.create({
            dashboardId: dashboardId.value,
            chartId: selectedWidget.value.chartId,
            timeValue: annotationDraft.value.timeValue,
            endValue: annotationDraft.value.endValue || null,
            label: annotationDraft.value.label || null,
            color: annotationDraft.value.color || null
        });
        annotationDraft.value = { timeValue: '', endValue: '', label: '', color: annotationDraft.value.color };
        await loadAnnotations();
    } catch (e) {
        toast.add({ severity: 'error', summary: t('viz.save'), detail: e?.response?.data?.message || e.message, life: 3000 });
    }
}

async function removeAnnotation(id) {
    try {
        await annotationsApi.remove(id);
        await loadAnnotations();
    } catch (e) {
        toast.add({ severity: 'error', summary: t('viz.save'), detail: e?.response?.data?.message || e.message, life: 3000 });
    }
}

// ---- 自由栅格：拖拽移动 / 边缘缩放（Pointer Events，零依赖） ----
const dragState = ref(null); // { mode: 'move'|'resize', id, startX, startY, colWidth, orig, moved }

function beginGridDrag(mode, w, e) {
    if (e.button !== undefined && e.button !== 0) return;
    // 交互元素（按钮/输入/下拉）不触发拖拽
    if (e.target.closest('button, input, select, textarea, .p-picker-input, .no-drag')) return;
    selectWidget(w);
    const canvas = e.currentTarget.closest('.free-canvas');
    const canvasWidth = canvas ? canvas.clientWidth : 960;
    const colWidth = canvasWidth / 12;
    dragState.value = {
        mode,
        id: w.id,
        startX: e.clientX,
        startY: e.clientY,
        colWidth,
        orig: { x: w.x, y: w.y, w: w.w, h: w.h },
        moved: false
    };
    pushUndo();
    window.addEventListener('pointermove', onGridPointerMove);
    window.addEventListener('pointerup', onGridPointerUp, { once: true });
}

function onGridPointerMove(e) {
    const state = dragState.value;
    if (!state) return;
    state.moved = true;
    const widget = canvasWidgets.value.find((x) => x.id === state.id);
    if (!widget) return;
    const dx = Math.round((e.clientX - state.startX) / state.colWidth);
    const dy = Math.round((e.clientY - state.startY) / ROW_STEP);
    if (state.mode === 'move') {
        widget.x = state.orig.x + dx;
        widget.y = state.orig.y + dy;
        Object.assign(widget, clampToGrid(widget));
    } else {
        widget.w = Math.max(1, state.orig.w + dx);
        widget.h = Math.max(1, state.orig.h + dy);
        Object.assign(widget, clampToGrid(widget));
    }
}

function onGridPointerUp() {
    const state = dragState.value;
    dragState.value = null;
    window.removeEventListener('pointermove', onGridPointerMove);
    if (state) {
        canvasWidgets.value = resolveOverlaps(canvasWidgets.value, state.id);
    }
}

function updateSelectedLayout(field, value) {
    if (!selectedWidget.value) return;
    pushUndo();
    selectedWidget.value[field] = Number(value);
    Object.assign(selectedWidget.value, clampToGrid(selectedWidget.value));
    canvasWidgets.value = resolveOverlaps(canvasWidgets.value, selectedWidget.value.id);
}

const freeGridActive = computed(() => allHaveCoords(canvasWidgets.value));
const canvasHeight = computed(() => canvasHeightPx(canvasWidgets.value));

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
typeIconMap.Markdown = 'pi pi-file-edit';
typeIconMap.Image = 'pi pi-image';
typeIconMap.Divider = 'pi pi-minus';
typeIconMap.Tab = 'pi pi-th-large';
typeIconMap.Container = 'pi pi-square';
typeIconMap.Filter = 'pi pi-filter';
typeIconMap.Date = 'pi pi-calendar';
typeIconMap.Dropdown = 'pi pi-chevron-down';
typeIconMap.Search = 'pi pi-search';
typeIconMap.Slider = 'pi pi-sliders-h';
typeIconMap.Tree = 'pi pi-sitemap';

const chartTypeNames = registryChartTypes;

const selectedWidget = ref(null);

const draggedItem = ref(null);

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

function normalizeChartType(type) {
    return typeNameMap[type] || type || 'Bar';
}

function baseWidgetFields(item, col, row) {
    return {
        id: Date.now(),
        label: item.name,
        col,
        row,
        w: 6,
        h: 3,
        color: widgetColors[canvasWidgets.value.length % widgetColors.length],
        clickAction: 'None',
        hoverTooltip: true,
        crossFiltering: false,
        drillFields: [],
        navigateUrl: ''
    };
}

function handleDrop(e) {
    e.preventDefault();
    e.stopPropagation();
    if (!draggedItem.value) return;
    pushUndo();

    const place = (widget, type) => {
        Object.assign(widget, clampToGrid({ ...widget, ...autoPlace(canvasWidgets.value, defaultSize(type)) }));
        canvasWidgets.value.push(widget);
        selectedWidget.value = widget;
        draggedItem.value = null;
        toast.add({ severity: 'success', summary: t('viz.added'), detail: t('viz.addedToCanvas', { label: widget.label }), life: 2000 });
    };

    // 原生筛选器控件：保存进布局，运行时按默认值/作用域生效
    if (draggedItem.value.widgetType === 'Filter') {
        const item = draggedItem.value;
        const newWidget = {
            ...baseWidgetFields(item, 1, 1),
            type: 'Filter',
            filterType: item.filterType || 'multi',
            filterField: '',
            filterDefault: [],
            targetWidgetIds: [],
            dataSourceId: null,
            tableName: null,
            chartId: null
        };
        place(newWidget, 'Filter');
        return;
    }

    if (draggedItem.value.chartId) {
        const src = draggedItem.value;
        const newWidget = {
            ...baseWidgetFields(src, 1, 1),
            label: src.name,
            type: normalizeChartType(src.chartType),
            dimensions: [...(src.dimensions || [])],
            metrics: [...(src.metrics || [])],
            dataSourceId: src.dataSourceId,
            tableName: src.chartConfig?.tableName || null,
            chartId: src.chartId,
            chartConfig: src.chartConfig || {}
        };
        place(newWidget, newWidget.type);
        return;
    }

    const item = draggedItem.value;
    const newWidget = {
        ...baseWidgetFields(item, 1, 1),
        type: item.type || item.name,
        dimensions: [],
        metrics: [],
        dataSourceId: null,
        tableName: null,
        chartId: null,
        content: '',
        level: 2,
        imageUrl: '',
        alt: ''
    };
    place(newWidget, newWidget.type);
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
        autoRefreshSeconds.value = Number(dash?.autoRefreshSeconds) || 0;
        let parsedLayout = [];
        try {
            const parsed = dash?.layoutJson ? JSON.parse(dash.layoutJson) : [];
            if (Array.isArray(parsed)) {
                parsedLayout = parsed;
            } else if (parsed && typeof parsed === 'object') {
                parsedLayout = Array.isArray(parsed.widgets) ? parsed.widgets : [];
                if (parsed.globalTimeRange && typeof parsed.globalTimeRange === 'object') {
                    globalTimeRange.value = { enabled: false, timeColumn: '', timeStart: '', timeEnd: '', ...parsed.globalTimeRange };
                }
            }
        } catch (e) {
            parsedLayout = [];
        }
        // 旧布局自动迁移出 {x,y,w,h}（编辑器保存时即固化迁移结果）
        canvasWidgets.value = normalizeWidgets(parsedLayout);
        const chartMap = {};
        charts.forEach((c) => {
            chartMap[c.id] = c;
        });
        canvasWidgets.value.forEach((w) => {
            const chart = w.chartId && chartMap[w.chartId];
            const rawType = w.type || w.chartType || chart?.chartType;
            w.type = typeNameMap[rawType] || rawType || w.type;
            if (chart) {
                w.chartType = w.chartType || chart.chartType;
                w.chartConfig = w.chartConfig || chart.chartConfigJson;
                w.datasetConfig = w.datasetConfig || chart.datasetConfigJson;
                w.dataSourceId = w.dataSourceId || chart.dataSourceId;
            }
            if (w.type === 'Filter') {
                w.filterType = FILTER_TYPES.includes(w.filterType) ? w.filterType : 'multi';
                w.filterField = w.filterField || '';
                w.filterDefault = w.filterDefault ?? [];
                w.targetWidgetIds = Array.isArray(w.targetWidgetIds) ? w.targetWidgetIds : [];
                w.label = w.label || w.filterField;
            } else if (!isChartWidget(w)) {
                w.content = w.content ?? '';
                w.level = w.level || 2;
                w.imageUrl = w.imageUrl || '';
                w.alt = w.alt || '';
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
        // 只为图表控件保存/创建 Chart；筛选器与布局控件仅存于 layoutJson
        await Promise.all(
            canvasWidgets.value
                .filter((w) => isChartWidget(w))
                .map(async (w) => {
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
            // 新版包装：{widgets, globalTimeRange}；运行时兼容旧数组格式
            layoutJson: JSON.stringify({ widgets: canvasWidgets.value, globalTimeRange: globalTimeRange.value }),
            autoRefreshSeconds: Number(autoRefreshSeconds.value) || 0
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
    return isKnownChartType(w.type);
}

const isFilterWidgetSelected = computed(() => selectedWidget.value?.type === 'Filter');
const isChartWidgetSelected = computed(() => !!selectedWidget.value && isChartWidget(selectedWidget.value) && !isFilterWidgetSelected.value);
const isLayoutWidgetSelected = computed(() => !!selectedWidget.value && !isChartWidgetSelected.value && !isFilterWidgetSelected.value);

const filterTypeOptions = computed(() => [
    { label: t('viz.filterMulti'), value: 'multi' },
    { label: t('viz.filterSingle'), value: 'single' },
    { label: t('viz.filterSearch'), value: 'search' },
    { label: t('viz.filterDateRange'), value: 'dateRange' },
    { label: t('viz.filterRange'), value: 'range' }
]);

const targetWidgetOptions = computed(() =>
    canvasWidgets.value
        .filter((w) => isChartWidget(w))
        .map((w) => ({ label: w.label || w.type, value: w.id }))
);

function onFilterTypeChange(e) {
    if (!selectedWidget.value) return;
    pushUndo();
    selectedWidget.value.filterType = e.value;
    selectedWidget.value.filterDefault = e.value === 'multi' || e.value === 'dateRange' || e.value === 'range' ? [] : '';
}

function onFilterDefaultChange(text) {
    if (!selectedWidget.value) return;
    selectedWidget.value.filterDefault = parseFilterDefaultText(selectedWidget.value, text);
}

// 选中图表切换 / 看板落库后刷新注释列表
watch(
    () => [selectedWidget.value?.chartId, dashboardId.value],
    () => {
        loadAnnotations();
    }
);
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
                <div class="flex flex-wrap gap-2 items-center">
                    <div class="flex items-center gap-2">
                        <span class="text-xs text-surface-500">{{ t('viz.autoRefresh') }}</span>
                        <Select v-model="autoRefreshSeconds" :options="autoRefreshOptions" optionLabel="label" optionValue="value" class="w-28" />
                    </div>
                    <Button
                        :label="t('viz.globalTime')"
                        icon="pi pi-calendar"
                        severity="secondary"
                        text
                        @click="globalTimeDialog = true"
                        :class="{ 'text-primary': globalTimeRange.enabled }"
                    />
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
                    <div class="free-canvas h-full overflow-auto">
                        <div
                            class="grid free-editor-grid"
                            :style="{ gridTemplateColumns: 'repeat(12, minmax(0, 1fr))', gridAutoRows: '80px', gap: '16px', minHeight: canvasHeight + 'px' }"
                        >
                            <div
                                v-for="w in canvasWidgets"
                                :key="w.id"
                                class="canvas-widget free-editor-item"
                                :class="selectedWidget?.id === w.id ? 'canvas-widget-selected' : ''"
                                :style="widgetGridStyle(w)"
                                @pointerdown="beginGridDrag('move', w, $event)"
                                @click.stop="selectWidget(w)"
                            >
                        <template v-if="w.type === 'Filter'">
                            <div class="flex flex-col h-full p-2 gap-1">
                                <div class="flex items-center gap-2 text-xs" :style="{ color: w.color }">
                                    <i class="pi pi-filter"></i>
                                    <span class="truncate">{{ w.label || w.filterField || t('viz.filterUntitled') }}</span>
                                </div>
                                <div class="text-xs text-surface-400 truncate">{{ filterTypeOptions.find((o) => o.value === (w.filterType || 'multi'))?.label || '' }}</div>
                                <div class="text-xs text-surface-500 truncate">字段：{{ w.filterField || '—' }}</div>
                                <div class="text-xs text-surface-500 truncate">默认：{{ defaultFilterText(w) || '—' }}</div>
                                <div class="text-xs text-surface-500 truncate mt-auto">作用：{{ w.targetWidgetIds?.length ? t('viz.filterScopeCustom') : t('viz.filterScopeAll') }}</div>
                            </div>
                        </template>
                        <template v-else-if="isChartWidget(w)">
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
                        <template v-else-if="w.type === 'Title'">
                            <div class="h-full flex items-center px-3">
                                <h3 class="text-xl font-bold m-0 truncate">{{ w.content || w.label }}</h3>
                            </div>
                        </template>
                        <template v-else-if="w.type === 'Markdown' || w.type === 'Rich Text'">
                            <div class="h-full overflow-auto px-3 py-2 markdown-preview text-xs" v-html="renderMarkdown(w.content || '')"></div>
                        </template>
                        <template v-else-if="w.type === 'Text'">
                            <div class="h-full overflow-auto px-3 py-2 text-xs whitespace-pre-wrap">
                                <template v-if="w.content">{{ w.content }}</template>
                                <span v-else class="text-surface-300">{{ w.label }}</span>
                            </div>
                        </template>
                        <template v-else-if="w.type === 'Image'">
                            <div class="h-full flex items-center justify-center p-1">
                                <img v-if="w.imageUrl" :src="w.imageUrl" :alt="w.alt || w.label" class="max-w-full max-h-full object-contain rounded" />
                                <div v-else class="flex flex-col items-center gap-1 text-surface-300">
                                    <i class="pi pi-image text-2xl"></i>
                                    <span class="text-xs">{{ w.label }}</span>
                                </div>
                            </div>
                        </template>
                        <template v-else-if="w.type === 'Divider'">
                            <div class="h-full flex items-center px-2">
                                <Divider class="w-full" />
                            </div>
                        </template>
                        <template v-else>
                            <div class="flex flex-col items-center justify-center h-full w-full">
                                <i :class="[typeIconMap[w.type] || 'pi pi-question', 'text-2xl mb-1']" :style="{ color: w.color }"></i>
                                <span class="text-xs font-medium px-1 truncate max-w-full text-center" :style="{ color: w.color }">{{ w.label }}</span>
                            </div>
                        </template>
                        <div v-if="w.id === selectedWidget?.id" class="absolute -top-2 -right-2 z-20">
                            <Button icon="pi pi-times" severity="danger" rounded text size="small" class="no-drag" @click.stop="removeWidget(w.id)" />
                        </div>
                            <div
                                v-if="w.id === selectedWidget?.id"
                                class="resize-handle"
                                title="拖拽调整大小"
                                @pointerdown.stop="beginGridDrag('resize', w, $event)"
                            ></div>
                        </div>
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
                            <div v-if="selectedWidget && isFilterWidgetSelected" class="flex flex-col gap-3">
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.dataSource') }}</label>
                                    <Select v-model="selectedWidget.dataSourceId" :options="dataSources" optionLabel="name" optionValue="id" class="w-full" :placeholder="t('viz.phSelectDataSource')" :showClear="true" />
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
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.filterType') }}</label>
                                    <Select v-model="selectedWidget.filterType" :options="filterTypeOptions" optionLabel="label" optionValue="value" class="w-full" @change="onFilterTypeChange" />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.filterField') }}</label>
                                    <Select
                                        v-model="selectedWidget.filterField"
                                        :options="availableColumns"
                                        optionLabel="label"
                                        optionValue="value"
                                        class="w-full"
                                        editable
                                        :loading="columnLoading"
                                        :disabled="!selectedWidget.tableName"
                                        :placeholder="t('viz.phSelectDims')"
                                    />
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.filterDefault') }}</label>
                                    <InputText :model-value="defaultFilterText(selectedWidget)" class="w-full" :placeholder="t('viz.filterDefaultPh')" @update:model-value="onFilterDefaultChange" />
                                    <div class="text-xs text-surface-400 mt-1">{{ t('viz.filterDefaultHint') }}</div>
                                </div>
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.filterScope') }}</label>
                                    <MultiSelect v-model="selectedWidget.targetWidgetIds" :options="targetWidgetOptions" optionLabel="label" optionValue="value" class="w-full" display="chip" :placeholder="t('viz.filterScopeAll')" />
                                    <div class="text-xs text-surface-400 mt-1">{{ t('viz.filterScopeHint') }}</div>
                                </div>
                            </div>
                            <div v-else-if="selectedWidget && isLayoutWidgetSelected" class="flex flex-col gap-3">
                                <template v-if="['Text', 'Markdown', 'Rich Text'].includes(selectedWidget.type)">
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.content') }}</label>
                                        <Textarea v-model="selectedWidget.content" rows="8" class="w-full" autoResize />
                                        <div v-if="selectedWidget.type === 'Markdown' || selectedWidget.type === 'Rich Text'" class="text-xs text-surface-400 mt-1">{{ t('viz.markdownHint') }}</div>
                                    </div>
                                </template>
                                <template v-else-if="selectedWidget.type === 'Title'">
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.content') }}</label>
                                        <InputText v-model="selectedWidget.content" class="w-full" :placeholder="selectedWidget.label" />
                                    </div>
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.titleLevel') }}</label>
                                        <Select v-model="selectedWidget.level" :options="[1, 2, 3, 4]" class="w-full" />
                                    </div>
                                </template>
                                <template v-else-if="selectedWidget.type === 'Image'">
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.imageUrl') }}</label>
                                        <InputText v-model="selectedWidget.imageUrl" class="w-full" placeholder="https://..." />
                                    </div>
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.imageAlt') }}</label>
                                        <InputText v-model="selectedWidget.alt" class="w-full" />
                                    </div>
                                </template>
                                <div v-else class="text-xs text-surface-400">{{ t('viz.layoutHint') }}</div>
                            </div>
                            <div v-else-if="selectedWidget" class="flex flex-col gap-3">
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
                                <div v-if="isChartWidgetSelected">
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
                                <Divider />
                                <div class="grid grid-cols-2 gap-2">
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.gridX') }}</label>
                                        <InputNumber
                                            :modelValue="selectedWidget.x"
                                            @update:modelValue="(v) => updateSelectedLayout('x', v)"
                                            class="w-full"
                                            :min="0"
                                            :max="11"
                                            :showButtons="true"
                                            inputClass="w-full"
                                        />
                                    </div>
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.gridY') }}</label>
                                        <InputNumber
                                            :modelValue="selectedWidget.y"
                                            @update:modelValue="(v) => updateSelectedLayout('y', v)"
                                            class="w-full"
                                            :min="0"
                                            :showButtons="true"
                                            inputClass="w-full"
                                        />
                                    </div>
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.gridW') }}</label>
                                        <InputNumber
                                            :modelValue="selectedWidget.w"
                                            @update:modelValue="(v) => updateSelectedLayout('w', v)"
                                            class="w-full"
                                            :min="1"
                                            :max="12"
                                            :showButtons="true"
                                            inputClass="w-full"
                                        />
                                    </div>
                                    <div>
                                        <label class="text-xs text-surface-500 block mb-1">{{ t('viz.gridH') }}</label>
                                        <InputNumber
                                            :modelValue="selectedWidget.h"
                                            @update:modelValue="(v) => updateSelectedLayout('h', v)"
                                            class="w-full"
                                            :min="1"
                                            :showButtons="true"
                                            inputClass="w-full"
                                        />
                                    </div>
                                </div>
                                <div class="text-xs text-surface-400">{{ t('viz.gridHint') }}</div>
                            </div>
                            <div v-else class="text-surface-400 text-sm p-4 text-center">{{ t('viz.selectWidget') }}</div>
                        </TabPanel>
                        <TabPanel value="interaction">
                            <div v-if="selectedWidget && isChartWidgetSelected" class="flex flex-col gap-3">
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
                                <Divider />
                                <div>
                                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.annotations') }}</label>
                                    <template v-if="selectedWidget.chartId">
                                        <div v-if="widgetAnnotations.length" class="flex flex-col gap-1 mb-2">
                                            <div
                                                v-for="a in widgetAnnotations"
                                                :key="a.id"
                                                class="flex items-center gap-2 text-xs p-1 rounded bg-surface-50"
                                            >
                                                <span class="w-3 h-3 rounded-full shrink-0" :style="{ backgroundColor: a.color || '#64748b' }"></span>
                                                <span class="font-medium truncate">{{ a.timeValue }}<template v-if="a.endValue"> ~ {{ a.endValue }}</template></span>
                                                <span class="truncate text-surface-500">{{ a.label }}</span>
                                                <Button icon="pi pi-trash" size="small" severity="danger" text class="ml-auto" @click="removeAnnotation(a.id)" />
                                            </div>
                                        </div>
                                        <div v-else class="text-xs text-surface-400 mb-2">{{ t('viz.annotationsEmpty') }}</div>
                                        <div class="flex flex-col gap-1">
                                            <InputText v-model="annotationDraft.timeValue" size="small" :placeholder="t('viz.annotationTimePh')" />
                                            <InputText v-model="annotationDraft.endValue" size="small" :placeholder="t('viz.annotationEndPh')" />
                                            <InputText v-model="annotationDraft.label" size="small" :placeholder="t('viz.annotationLabelPh')" />
                                            <div class="flex gap-1">
                                                <div
                                                    v-for="c in ['#ef4444', '#f59e0b', '#10b981', '#6366f1', '#64748b']"
                                                    :key="c"
                                                    class="w-5 h-5 rounded-full cursor-pointer border-2"
                                                    :style="{ backgroundColor: c, borderColor: annotationDraft.color === c ? 'var(--p-primary-color)' : 'transparent' }"
                                                    @click="annotationDraft.color = c"
                                                ></div>
                                                <Button icon="pi pi-plus" size="small" class="ml-auto" @click="addAnnotation" :disabled="!annotationDraft.timeValue" />
                                            </div>
                                            <div class="text-xs text-surface-400">{{ t('viz.annotationsHint') }}</div>
                                        </div>
                                    </template>
                                    <div v-else class="text-xs text-surface-400">{{ t('viz.annotationsNeedSave') }}</div>
                                </div>
                            </div>
                            <div v-else class="text-surface-400 text-sm p-4 text-center">{{ t('viz.selectWidget') }}</div>
                        </TabPanel>
                    </TabPanels>
                </Tabs>
            </SplitterPanel>
        </Splitter>

        <Dialog v-model:visible="globalTimeDialog" :header="t('viz.globalTime')" modal :style="{ width: '30rem' }">
            <div class="flex flex-col gap-3">
                <div class="flex items-center justify-between">
                    <span class="text-sm">{{ t('viz.globalTimeEnable') }}</span>
                    <ToggleSwitch v-model="globalTimeRange.enabled" />
                </div>
                <div>
                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.globalTimeColumn') }}</label>
                    <InputText v-model="globalTimeRange.timeColumn" class="w-full" placeholder="created_at" />
                </div>
                <div>
                    <label class="text-xs text-surface-500 block mb-1">{{ t('viz.globalTimeRange') }}</label>
                    <DatePicker v-model="globalTimePicker" selectionMode="range" :manualInput="false" :showIcon="true" class="w-full" />
                </div>
                <div class="text-xs text-surface-400">{{ t('viz.globalTimeHint') }}</div>
            </div>
            <template #footer>
                <Button :label="t('viz.save')" icon="pi pi-check" @click="globalTimeDialog = false" />
            </template>
        </Dialog>

        <Dialog v-model:visible="previewMode" :header="dashboardTitle" modal :style="{ width: '80vw', maxHeight: '80vh' }">
            <DashboardRuntime v-if="dashboardId" mode="preview" :dashboard-id="dashboardId" />
        </Dialog>
    </div>
</template>

<style lang="scss" scoped>
.free-editor-grid {
    position: relative;
    min-width: 100%;
}
.free-editor-item {
    position: relative;
    min-height: 0;
    min-width: 0;
    touch-action: none;
}
.resize-handle {
    position: absolute;
    right: 0;
    bottom: 0;
    width: 14px;
    height: 14px;
    cursor: nwse-resize;
    border-top-left-radius: 6px;
    background: linear-gradient(
        135deg,
        transparent 0 50%,
        color-mix(in srgb, var(--p-primary-color) 60%, transparent) 50%
    );
    touch-action: none;
    z-index: 10;
}
.canvas-grid {
    background-image: linear-gradient(rgba(0, 0, 0, 0.04) 1px, transparent 1px), linear-gradient(90deg, rgba(0, 0, 0, 0.04) 1px, transparent 1px);
    background-size: calc(100% / 12) 96px;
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
.markdown-preview {
    :deep(h1),
    :deep(h2),
    :deep(h3),
    :deep(h4) {
        margin: 0.35rem 0 0.2rem;
        font-weight: 600;
    }
    :deep(h1) {
        font-size: 1.1rem;
    }
    :deep(h2) {
        font-size: 1rem;
    }
    :deep(p) {
        margin: 0.2rem 0;
    }
    :deep(ul) {
        margin: 0.2rem 0;
        padding-left: 1.2rem;
        list-style: disc;
    }
    :deep(code) {
        padding: 0 0.2rem;
        border-radius: 3px;
        background: var(--p-surface-100);
    }
    :deep(pre) {
        margin: 0.2rem 0;
        padding: 0.4rem;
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
