<script setup>
import { ref, computed, onMounted, watch } from 'vue';
import { useToast } from 'primevue/usetoast';
import { listCubes, getCube, query, createCube, listAnalyses, createAnalysis, getAnalysis } from '@/api/olap';
import { list as listDatasources, executeQuery } from '@/api/datasources';
import { t } from '@/i18n';

const toast = useToast();

const loading = ref(false);
const cubes = ref([]);
const cubeData = ref([]);
const cubeMap = ref({});
const selectedCube = ref('');
const queryMode = ref('MDX');

const dimensions = ref([]);
const measures = ref([]);
const filterConditions = ref([]);
const drillPath = ref([]);
const sortConfig = ref({ field: '', dir: 'desc' });

const chartData = ref({ labels: [], datasets: [] });

const savedAnalyses = ref([]);
const showSaveAnalysisDialog = ref(false);
const analysisForm = ref({ name: '', description: '' });
const selectedAnalysisId = ref(null);

function onSelectAnalysis() {
    const row = savedAnalyses.value.find((a) => a.id === selectedAnalysisId.value);
    if (row) loadAnalysis(row);
}

async function loadAnalyses() {
    try {
        const res = await listAnalyses();
        savedAnalyses.value = res.data || [];
    } catch (e) {
        console.error('Failed to load analyses', e);
    }
}

function openSaveAnalysis() {
    analysisForm.value = { name: '', description: '' };
    showSaveAnalysisDialog.value = true;
}

async function saveAnalysis() {
    try {
        const cube = cubeData.value.find((c) => c.id === selectedCube.value) || cubeData.value.find((c) => c.name === selectedCube.value);
        const cubeId = cube?.id || selectedCube.value;
        const config = {
            dimensions: dimensions.value.filter((d) => d.checked).map((d) => d.name),
            measures: measures.value.filter((m) => m.checked).map((m) => m.name),
            filters: filterConditions.value,
            drillPath: drillPath.value,
            sort: sortConfig.value
        };
        await createAnalysis({
            name: analysisForm.value.name,
            description: analysisForm.value.description,
            cubeId: Number(cubeId),
            queryConfigJson: JSON.stringify(config)
        });
        showSaveAnalysisDialog.value = false;
        await loadAnalyses();
        toast.add({ severity: 'success', summary: t('olap.saved') || 'Saved', detail: analysisForm.value.name, life: 3000 });
    } catch (e) {
        console.error('Failed to save analysis', e);
        toast.add({ severity: 'error', summary: 'Failed', detail: e?.response?.data?.message || '保存分析失败', life: 3000 });
    }
}

async function loadAnalysis(row) {
    try {
        const res = await getAnalysis(row.id);
        const analysis = res.data;
        const config = JSON.parse(analysis.queryConfigJson || '{}');
        const cubeName = Object.keys(cubeMap.value).find((name) => cubeMap.value[name] === analysis.cubeId);
        if (cubeName) {
            selectedCube.value = cubeName;
            await loadCube(analysis.cubeId);
        }
        (config.dimensions || []).forEach((name) => {
            const dim = dimensions.value.find((d) => d.name === name);
            if (dim) dim.checked = true;
        });
        (config.measures || []).forEach((name) => {
            const m = measures.value.find((x) => x.name === name);
            if (m) m.checked = true;
        });
        filterConditions.value = config.filters || [];
        drillPath.value = config.drillPath || [];
        if (config.sort) sortConfig.value = config.sort;
        toast.add({ severity: 'success', summary: '已加载', detail: analysis.name, life: 3000 });
    } catch (e) {
        console.error('Failed to load analysis', e);
        toast.add({ severity: 'error', summary: 'Failed', detail: '加载分析失败', life: 3000 });
    }
}

const chartOptions = ref({
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { position: 'top' } },
    scales: {
        x: { grid: { display: false } },
        y: { grid: { color: '#e5e7eb' } }
    }
});

const crossTabData = ref([]);
const crossTabColumns = ref([]);

const sqlQuery = ref('');
const queryTime = ref('');
const queryResults = ref([]);
const queryResultColumns = ref([]);

const chartType = ref('bar');

const datasources = ref([]);
const selectedDatasourceId = ref(null);

const showCubeDialog = ref(false);
const cubeForm = ref({ name: '', description: '', dimensions: '', measures: '' });

const showFilterDialog = ref(false);
const editingFilter = ref(null);
const editingFilterIndex = ref(-1);

const checkedDimensions = computed(() => dimensions.value.filter((d) => d.checked));
const checkedMeasures = computed(() => measures.value.filter((m) => m.checked));

const chartColors = ['#6366f1', '#f59e0b', '#10b981', '#ef4444', '#8b5cf6', '#ec4899', '#06b6d4', '#84cc16'];

onMounted(async () => {
    loading.value = true;
    try {
        const [cubeRes, dsRes] = await Promise.all([listCubes(), listDatasources()]);
        const cubeList = cubeRes.data || [];
        cubeData.value = cubeList;
        cubeList.forEach((c) => {
            cubes.value.push(c.name);
            cubeMap.value[c.name] = c.id;
        });
        if (cubes.value.length > 0) {
            selectedCube.value = cubes.value[0];
            await loadCube(cubeList[0].id);
        }
        const dsList = dsRes.data || [];
        datasources.value = dsList;
        if (dsList.length > 0) {
            selectedDatasourceId.value = dsList[0].id;
        }
        await loadAnalyses();
    } catch (e) {
        console.error('Failed to initialize', e);
    } finally {
        loading.value = false;
    }
});

async function loadCube(id) {
    try {
        const res = await getCube(id);
        const cube = res.data;
        const dimsList = (() => {
            if (Array.isArray(cube.dimensions)) return cube.dimensions;
            if (typeof cube.dimensionsJson === 'string') return JSON.parse(cube.dimensionsJson);
            return [];
        })();
        dimensions.value = dimsList.map((d, i) => ({
            name: typeof d === 'string' ? d : d.name,
            checked: i < 2
        }));
        const measList = (() => {
            if (Array.isArray(cube.measures)) return cube.measures;
            if (typeof cube.measuresJson === 'string') return JSON.parse(cube.measuresJson);
            return [];
        })();
        measures.value = measList.map((m, i) => ({
            name: typeof m === 'string' ? m : m.name,
            checked: i < 2
        }));
        filterConditions.value = [];
        drillPath.value = [];
        sortConfig.value = { field: '', dir: 'desc' };
        crossTabData.value = [];
        crossTabColumns.value = [];
        chartData.value = { labels: [], datasets: [] };
    } catch (e) {
        console.error('Failed to load cube', e);
    }
}

watch(selectedCube, async (name) => {
    const id = cubeMap.value[name];
    if (id) await loadCube(id);
});

async function executeOlapQuery() {
    const cubeId = cubeMap.value[selectedCube.value];
    if (!cubeId) return;
    const dims = checkedDimensions.value.map((d) => d.name);
    const meas = checkedMeasures.value.map((m) => m.name);
    if (dims.length === 0 || meas.length === 0) {
        toast.add({ severity: 'warn', summary: t('olap.selectFields'), detail: t('olap.selectFieldsDetail'), life: 3000 });
        return;
    }
    loading.value = true;
    try {
        const res = await query({
            cubeId,
            dimensions: dims,
            measures: meas
        });
        const rows = res.data || [];
        crossTabData.value = rows;
        crossTabColumns.value = rows.length > 0 ? Object.keys(rows[0]) : [...dims, ...meas];

        if (rows.length > 0) {
            const firstDim = dims[0];
            const labels = [...new Set(rows.map((r) => r[firstDim]))];
            const datasets = meas.map((m, mi) => {
                const data = labels.map((l) => {
                    const match = rows.filter((r) => r[firstDim] === l);
                    return match.reduce((s, r) => s + (Number(r[m]) || 0), 0);
                });
                return { label: m, data, backgroundColor: chartColors[mi % chartColors.length], borderRadius: 4 };
            });
            chartData.value = { labels, datasets };
        } else {
            chartData.value = { labels: [], datasets: [] };
        }
    } catch (e) {
        console.error('OLAP query failed', e);
        toast.add({ severity: 'error', summary: t('olap.queryFailed'), detail: e.message || t('olap.olapError'), life: 3000 });
    } finally {
        loading.value = false;
    }
}

async function executeSqlQuery() {
    if (!selectedDatasourceId.value || !sqlQuery.value.trim()) return;
    loading.value = true;
    queryTime.value = '';
    try {
        const res = await executeQuery(selectedDatasourceId.value, sqlQuery.value);
        const data = res.data;
        const rows = data.rows || data || [];
        queryResults.value = rows;
        queryResultColumns.value = rows.length > 0 ? Object.keys(rows[0]) : [];
        queryTime.value = data.executionTime ? `${data.executionTime}s` : '';
    } catch (e) {
        console.error('SQL query failed', e);
        queryResults.value = [];
        queryResultColumns.value = [];
        toast.add({ severity: 'error', summary: t('olap.sqlFailed'), detail: e.message || t('olap.sqlError'), life: 3000 });
    } finally {
        loading.value = false;
    }
}

function clearSql() {
    sqlQuery.value = '';
    queryResults.value = [];
    queryResultColumns.value = [];
    queryTime.value = '';
}

function addFilter() {
    const dims = checkedDimensions.value;
    if (dims.length > 0) {
        filterConditions.value.push({ dimension: dims[0].name, operator: '=', value: '' });
    } else if (dimensions.value.length > 0) {
        filterConditions.value.push({ dimension: dimensions.value[0].name, operator: '=', value: '' });
    } else {
        toast.add({ severity: 'warn', summary: t('olap.noDimensions'), detail: t('olap.selectDimFirst'), life: 3000 });
    }
}

function removeFilter(index) {
    filterConditions.value.splice(index, 1);
}

function editFilter(f, index) {
    editingFilter.value = { ...f };
    editingFilterIndex.value = index;
    showFilterDialog.value = true;
}

function saveFilter() {
    if (editingFilterIndex.value >= 0 && editingFilter.value) {
        filterConditions.value[editingFilterIndex.value] = { ...editingFilter.value };
    }
    showFilterDialog.value = false;
    editingFilter.value = null;
    editingFilterIndex.value = -1;
}

function handleDrillDown() {
    const dims = checkedDimensions.value;
    if (dims.length === 0) {
        toast.add({ severity: 'warn', summary: t('olap.drillDown'), detail: t('olap.drillSelect'), life: 3000 });
        return;
    }
    const dim = dims[dims.length - 1];
    drillPath.value.push(dim.name);
    executeOlapQuery();
    toast.add({ severity: 'info', summary: t('olap.drillDown'), detail: t('olap.drillDetail', { name: dim.name }), life: 3000 });
}

function handleRollUp() {
    if (drillPath.value.length === 0) {
        toast.add({ severity: 'warn', summary: t('olap.rollUp'), detail: t('olap.rollUpTop'), life: 3000 });
        return;
    }
    drillPath.value.pop();
    executeOlapQuery();
    toast.add({ severity: 'info', summary: t('olap.rollUp'), detail: t('olap.rolledUp'), life: 3000 });
}

function handleSlice() {
    const dims = checkedDimensions.value;
    if (dims.length === 0) {
        toast.add({ severity: 'warn', summary: t('olap.slice'), detail: t('olap.sliceSelect'), life: 3000 });
        return;
    }
    const dim = dims[0];
    const existing = filterConditions.value.find((f) => f.dimension === dim.name);
    if (existing) {
        toast.add({ severity: 'info', summary: t('olap.slice'), detail: t('olap.sliceExisting', { name: dim.name, operator: existing.operator, value: existing.value }), life: 3000 });
        return;
    }
    filterConditions.value.push({ dimension: dim.name, operator: '=', value: '' });
    editingFilter.value = { dimension: dim.name, operator: '=', value: '' };
    editingFilterIndex.value = filterConditions.value.length - 1;
    showFilterDialog.value = true;
    toast.add({ severity: 'success', summary: t('olap.slice'), detail: t('olap.sliceAdded', { name: dim.name }), life: 3000 });
}

function handleDice() {
    const dims = checkedDimensions.value;
    if (dims.length < 2) {
        toast.add({ severity: 'warn', summary: t('olap.dice'), detail: t('olap.diceSelect'), life: 3000 });
        return;
    }
    dims.forEach((d) => {
        if (!filterConditions.value.find((f) => f.dimension === d.name)) {
            filterConditions.value.push({ dimension: d.name, operator: '=', value: '' });
        }
    });
    toast.add({ severity: 'success', summary: t('olap.dice'), detail: t('olap.diceAdded', { n: dims.length }), life: 3000 });
}

function handlePivot() {
    const dims = checkedDimensions.value;
    if (dims.length < 2) {
        toast.add({ severity: 'warn', summary: t('olap.pivot'), detail: t('olap.pivotSelect'), life: 3000 });
        return;
    }
    const names = dims.map((d) => d.name);
    names.reverse();
    dims.forEach((d) => {
        d.checked = false;
    });
    names.forEach((n) => {
        const dim = dimensions.value.find((d) => d.name === n);
        if (dim) dim.checked = true;
    });
    executeOlapQuery();
    toast.add({ severity: 'success', summary: t('olap.pivot'), detail: t('olap.pivotReordered', { names: names.join(' > ') }), life: 3000 });
}

function handleSort() {
    const meas = checkedMeasures.value;
    if (meas.length === 0) {
        toast.add({ severity: 'warn', summary: t('olap.sort'), detail: t('olap.sortSelect'), life: 3000 });
        return;
    }
    const m = meas[0];
    if (sortConfig.value.field === m.name) {
        sortConfig.value.dir = sortConfig.value.dir === 'desc' ? 'asc' : 'desc';
    } else {
        sortConfig.value.field = m.name;
        sortConfig.value.dir = 'desc';
    }
    if (crossTabData.value.length > 0) {
        const sorted = [...crossTabData.value].sort((a, b) => {
            const va = a[m.name] || 0;
            const vb = b[m.name] || 0;
            return sortConfig.value.dir === 'desc' ? vb - va : va - vb;
        });
        crossTabData.value = sorted;
    }
    toast.add({ severity: 'success', summary: t('olap.sort'), detail: t('olap.sortMsg', { name: m.name, dir: sortConfig.value.dir === 'desc' ? '▼' : '▲' }), life: 2000 });
}

function handleBreadcrumbClick(index) {
    drillPath.value = drillPath.value.slice(0, index + 1);
    executeOlapQuery();
}

function handleFormatSql() {
    if (!sqlQuery.value.trim()) return;
    const formatted = sqlQuery.value
        .replace(/\s+/g, ' ')
        .replace(/\b(SELECT|FROM|WHERE|AND|OR|ORDER BY|GROUP BY|HAVING|LIMIT|JOIN|LEFT|RIGHT|INNER|OUTER|ON|AS|INSERT|UPDATE|DELETE|SET|INTO|VALUES)\b/gi, (m) => '\n' + m.toUpperCase())
        .trim();
    sqlQuery.value = formatted;
    toast.add({ severity: 'success', summary: t('olap.formatted'), detail: t('olap.sqlFormatted'), life: 3000 });
}

async function handleCreateCube() {
    if (!cubeForm.value.name) {
        toast.add({ severity: 'warn', summary: t('olap.nameRequired'), detail: t('olap.enterCubeName'), life: 3000 });
        return;
    }
    try {
        const dims = cubeForm.value.dimensions
            .split(',')
            .map((s) => s.trim())
            .filter(Boolean);
        const meas = cubeForm.value.measures
            .split(',')
            .map((s) => s.trim())
            .filter(Boolean);
        await createCube({
            name: cubeForm.value.name,
            description: cubeForm.value.description,
            dimensionsJson: JSON.stringify(dims),
            measuresJson: JSON.stringify(meas)
        });
        toast.add({ severity: 'success', summary: t('olap.cubeCreated'), detail: t('olap.cubeCreatedMsg', { name: cubeForm.value.name }), life: 3000 });
        showCubeDialog.value = false;
        cubeForm.value = { name: '', description: '', dimensions: '', measures: '' };
        const cubeRes = await listCubes();
        const cubeList = cubeRes.data || [];
        cubes.value = cubeList.map((c) => c.name);
        cubeData.value = cubeList;
        cubeList.forEach((c) => {
            cubeMap.value[c.name] = c.id;
        });
        if (cubeList.length > 0) {
            selectedCube.value = cubeList[cubeList.length - 1].name;
            await loadCube(cubeList[cubeList.length - 1].id);
        }
    } catch (e) {
        toast.add({ severity: 'error', summary: t('olap.createFailed'), detail: e.message || t('olap.unableToCreateCube'), life: 3000 });
    }
}
</script>

<template>
    <div class="card">
        <div class="flex flex-wrap gap-3 items-center justify-between mb-4">
            <div class="flex flex-wrap gap-3 items-center">
                <span class="text-surface-900 dark:text-surface-0 font-medium text-xl">{{ t('olap.title') }}</span>
                <Dropdown v-model="selectedCube" :options="cubes" class="w-48" />
                <SelectButton v-model="queryMode" :options="['MDX', 'SQL']" />
            </div>
            <Button :label="t('olap.newCube')" icon="pi pi-plus" severity="secondary" size="small" @click="showCubeDialog = true" />
            <Button label="保存分析" icon="pi pi-save" severity="primary" size="small" outlined @click="openSaveAnalysis" />
            <Dropdown v-model="selectedAnalysisId" :options="savedAnalyses" optionLabel="name" optionValue="id" placeholder="加载已保存分析" class="w-56" size="small" @change="onSelectAnalysis" />
        </div>

        <div class="grid grid-cols-12 gap-4">
            <div class="col-span-12 lg:col-span-2 border border-surface-200 dark:border-surface-700 rounded-lg p-3 overflow-y-auto" style="max-height: 520px">
                <Accordion :activeIndex="[0, 1, 2]">
                    <AccordionPanel value="0">
                        <AccordionHeader class="text-sm">{{ t('olap.dimensions') }}</AccordionHeader>
                        <AccordionContent>
                            <div v-for="dim in dimensions" :key="dim.name" class="flex items-center gap-2 mb-2">
                                <Checkbox v-model="dim.checked" :binary="true" :inputId="'dim-' + dim.name" />
                                <label :for="'dim-' + dim.name" class="text-sm cursor-pointer">{{ dim.name }}</label>
                            </div>
                        </AccordionContent>
                    </AccordionPanel>
                    <AccordionPanel value="1">
                        <AccordionHeader class="text-sm">{{ t('olap.measures') }}</AccordionHeader>
                        <AccordionContent>
                            <div v-for="m in measures" :key="m.name" class="flex items-center gap-2 mb-2">
                                <Checkbox v-model="m.checked" :binary="true" :inputId="'meas-' + m.name" />
                                <label :for="'meas-' + m.name" class="text-sm cursor-pointer">{{ m.name }}</label>
                            </div>
                        </AccordionContent>
                    </AccordionPanel>
                    <AccordionPanel value="2">
                        <AccordionHeader class="text-sm">{{ t('olap.filters') }}</AccordionHeader>
                        <AccordionContent>
                            <div v-for="(f, fi) in filterConditions" :key="fi" class="flex items-center gap-1 mb-2 text-sm">
                                <Chip :label="f.dimension + ' ' + f.operator + ' ' + (f.value || '?')" removable class="text-xs" :class="f.value ? '' : 'opacity-60'" @click="editFilter(f, fi)" @remove="removeFilter(fi)" />
                            </div>
                            <Button :label="t('olap.addFilter')" icon="pi pi-plus" severity="secondary" text size="small" class="mt-1" @click="addFilter" />
                        </AccordionContent>
                    </AccordionPanel>
                </Accordion>
            </div>

            <div class="col-span-12 lg:col-span-7 flex flex-col gap-4">
                <div class="border border-surface-200 dark:border-surface-700 rounded-lg p-4" style="height: 280px">
                    <div class="flex items-center justify-between mb-3">
                        <span class="text-sm font-medium">{{ t('olap.chartView') }}</span>
                        <div class="flex gap-1">
                            <Button icon="pi pi-chart-bar" :severity="chartType === 'bar' ? 'primary' : 'secondary'" text rounded size="small" @click="chartType = 'bar'" />
                            <Button icon="pi pi-chart-line" :severity="chartType === 'line' ? 'primary' : 'secondary'" text rounded size="small" @click="chartType = 'line'" />
                            <Button icon="pi pi-chart-pie" :severity="chartType === 'pie' ? 'primary' : 'secondary'" text rounded size="small" @click="chartType = 'pie'" />
                            <Button icon="pi pi-play" severity="primary" text rounded size="small" v-tooltip.top="t('olap.runQuery')" :loading="loading" @click="executeOlapQuery" />
                        </div>
                    </div>
                    <Chart :type="chartType" :data="chartData" :options="chartOptions" style="height: 220px" />
                    <div v-if="!chartData.labels?.length" class="flex items-center justify-center text-surface-400 text-sm" style="margin-top: -180px">{{ t('olap.chartEmpty') }}</div>
                </div>

                <div class="border border-surface-200 dark:border-surface-700 rounded-lg">
                    <DataTable :value="crossTabData" size="small" :rows="5" :sortField="sortConfig.field" :sortOrder="sortConfig.dir === 'desc' ? -1 : 1" class="text-sm">
                        <Column v-for="col in crossTabColumns" :key="col" :field="col" :header="col" sortable headerClass="whitespace-nowrap" />
                    </DataTable>
                    <div v-if="!crossTabData.length" class="flex items-center justify-center p-4 text-surface-400 text-sm">{{ t('olap.crosstabEmpty') }}</div>
                </div>
            </div>

            <div class="col-span-12 lg:col-span-3 flex flex-col gap-3">
                <div class="border border-surface-200 dark:border-surface-700 rounded-lg p-3">
                    <span class="text-sm font-medium block mb-2">{{ t('olap.operations') }}</span>
                    <div class="grid grid-cols-2 gap-2">
                        <Button :label="t('olap.drillDown')" icon="pi pi-chevron-down" outlined size="small" @click="handleDrillDown" />
                        <Button :label="t('olap.rollUp')" icon="pi pi-chevron-up" outlined size="small" @click="handleRollUp" />
                        <Button :label="t('olap.slice')" icon="pi pi-scissors" outlined size="small" @click="handleSlice" />
                        <Button :label="t('olap.dice')" icon="pi pi-th-large" outlined size="small" @click="handleDice" />
                        <Button :label="t('olap.pivot')" icon="pi pi-refresh" outlined size="small" class="col-span-2" @click="handlePivot" />
                        <Button :label="t('olap.sort')" icon="pi pi-sort" outlined size="small" class="col-span-2" @click="handleSort" />
                    </div>
                </div>

                <div class="border border-surface-200 dark:border-surface-700 rounded-lg p-3">
                    <span class="text-sm font-medium block mb-2">{{ t('olap.drillPath') }}</span>
                    <Breadcrumb
                        :home="{
                            icon: 'pi pi-home',
                            command: () => {
                                drillPath.value = [];
                                executeOlapQuery();
                            }
                        }"
                        :model="drillPath.map((p, i) => ({ label: p, command: () => handleBreadcrumbClick(i) }))"
                        class="text-xs"
                    />
                </div>

                <div class="border border-surface-200 dark:border-surface-700 rounded-lg p-3 flex-1">
                    <span class="text-sm font-medium block mb-2">{{ t('olap.selected') }}</span>
                    <div class="flex flex-wrap gap-1">
                        <Chip v-for="dim in checkedDimensions" :key="dim.name" :label="dim.name" class="text-xs" />
                        <Chip v-for="m in checkedMeasures" :key="m.name" :label="m.name" class="text-xs" severity="info" />
                    </div>
                    <div v-if="sortConfig.field" class="mt-2 text-xs text-surface-500">{{ t('olap.sortedBy', { field: sortConfig.field, dir: sortConfig.dir === 'desc' ? '▼' : '▲' }) }}</div>
                </div>
            </div>
        </div>

        <div class="mt-4 border border-surface-200 dark:border-surface-700 rounded-lg">
            <Accordion :value="queryMode === 'SQL' ? '0' : undefined">
                <AccordionPanel value="0">
                    <AccordionHeader>
                        <div class="flex items-center gap-2">
                            <span>{{ t('olap.sqlEditor') }}</span>
                            <Tag :value="queryTime" severity="info" class="text-xs" v-if="queryTime" />
                        </div>
                    </AccordionHeader>
                    <AccordionContent>
                        <div class="flex items-center gap-3 mb-3">
                            <span class="text-xs text-surface-500">{{ t('olap.datasource') }}</span>
                            <Dropdown v-model="selectedDatasourceId" :options="datasources" optionLabel="name" optionValue="id" class="w-48" />
                        </div>
                        <div class="flex gap-3">
                            <div class="flex-1">
                                <Textarea v-model="sqlQuery" class="w-full font-mono text-sm" rows="6" spellcheck="false" style="background: #1e1e2e; color: #cdd6f4; border: none; border-radius: 6px; padding: 12px; resize: vertical" />
                            </div>
                            <div class="flex flex-col gap-2">
                                <Button :label="t('olap.execute')" icon="pi pi-play" severity="primary" :loading="loading" @click="executeSqlQuery" />
                                <Button :label="t('olap.format')" icon="pi pi-code" severity="secondary" outlined @click="handleFormatSql" />
                                <Button :label="t('olap.clear')" icon="pi pi-trash" severity="secondary" outlined @click="clearSql" />
                            </div>
                        </div>
                        <div class="mt-3">
                            <DataTable :value="queryResults" size="small" :rows="5" class="text-sm">
                                <Column v-for="col in queryResultColumns" :key="col" :field="col" :header="col" sortable headerClass="whitespace-nowrap" />
                            </DataTable>
                            <div v-if="!queryResults.length && sqlQuery" class="flex items-center justify-center p-4 text-surface-400 text-sm">{{ t('olap.noResults') }}</div>
                        </div>
                    </AccordionContent>
                </AccordionPanel>
            </Accordion>
        </div>
    </div>

    <Dialog v-model:visible="showFilterDialog" :header="t('olap.editFilter')" :modal="true" :style="{ width: '400px' }">
        <div class="flex flex-col gap-3" v-if="editingFilter">
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('olap.dimension') }}</label>
                <InputText v-model="editingFilter.dimension" class="w-full" disabled />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('olap.operator') }}</label>
                <SelectButton v-model="editingFilter.operator" :options="['=', '!=', '>', '<', '>=', '<=', 'LIKE', 'IN']" class="w-full" />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('olap.value') }}</label>
                <InputText v-model="editingFilter.value" class="w-full" :placeholder="t('olap.phFilterValue')" />
            </div>
        </div>
        <template #footer>
            <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" @click="showFilterDialog = false" />
            <Button :label="t('common.save')" icon="pi pi-check" @click="saveFilter" />
        </template>
    </Dialog>

    <Dialog v-model:visible="showCubeDialog" :header="t('olap.newCube')" :modal="true" :style="{ width: '450px' }">
        <div class="flex flex-col gap-3">
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('olap.cubeName') }}</label>
                <InputText v-model="cubeForm.name" class="w-full" :placeholder="t('olap.phSalesCube')" />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('olap.description') }}</label>
                <InputText v-model="cubeForm.description" class="w-full" :placeholder="t('olap.phDescription')" />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('olap.dimsComma') }}</label>
                <InputText v-model="cubeForm.dimensions" class="w-full" :placeholder="t('olap.phRegion')" />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('olap.measComma') }}</label>
                <InputText v-model="cubeForm.measures" class="w-full" :placeholder="t('olap.phRevenue')" />
            </div>
        </div>
        <template #footer>
            <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" @click="showCubeDialog = false" />
            <Button :label="t('olap.create')" icon="pi pi-check" @click="handleCreateCube" />
        </template>
    </Dialog>

    <Dialog v-model:visible="showSaveAnalysisDialog" header="保存分析" :modal="true" :style="{ width: '420px' }">
        <div class="flex flex-col gap-3">
            <div>
                <label class="text-xs text-surface-500 block mb-1">分析名称</label>
                <InputText v-model="analysisForm.name" class="w-full" placeholder="华东销售下钻分析" />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">说明</label>
                <InputText v-model="analysisForm.description" class="w-full" />
            </div>
        </div>
        <template #footer>
            <Button label="取消" icon="pi pi-times" severity="secondary" @click="showSaveAnalysisDialog = false" />
            <Button label="保存" icon="pi pi-check" :disabled="!analysisForm.name" @click="saveAnalysis" />
        </template>
    </Dialog>
</template>

<style lang="scss" scoped></style>
