<script setup>
import { ref, watch, onMounted, computed } from 'vue';
import { useToast } from 'primevue/usetoast';
import TabView from 'primevue/tabview';
import TabPanel from 'primevue/tabpanel';
import IconField from 'primevue/iconfield';
import InputIcon from 'primevue/inputicon';
import InputText from 'primevue/inputtext';
import Tree from 'primevue/tree';
import Panel from 'primevue/panel';
import Tag from 'primevue/tag';
import Button from 'primevue/button';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Card from 'primevue/card';
import Chart from 'primevue/chart';
import Dialog from 'primevue/dialog';
import Select from 'primevue/select';
import InputNumber from 'primevue/inputnumber';
import ConfirmDialog from 'primevue/confirmdialog';
import { useConfirm } from 'primevue/useconfirm';
import { listMetadata, getLineage, getOverviewStats, getGrowthTrend, listFlows, createFlow, deleteFlow, syncMetadata as syncDsMetadata } from '@/api/datamap';
import { t } from '@/i18n';

const toast = useToast();
const confirm = useConfirm();

const activeTab = ref(0);
const assetSearch = ref('');
const loading = ref(false);
const selectedAsset = ref(null);
const assetTree = ref([]);
const metadataList = ref([]);

const flowDialogVisible = ref(false);
const flowForm = ref({ source: '', target: '', type: 'Batch', frequency: 'Daily', volume: 1000 });
const savingFlow = ref(false);

const dataFlows = ref([]);
const growthData = ref(null);
const growthChartData = ref({ labels: [], datasets: [] });
const growthChartOptions = ref({
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { display: false } },
    scales: {
        x: { grid: { display: false } },
        y: { grid: { color: '#f0f0f0' }, beginAtZero: true }
    }
});

const lineageNodes = ref([]);
const lineageEdges = ref([]);

const statCards = ref([
    { label: t('dm.totalAssets'), value: '0', change: '', icon: 'pi pi-database', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10' },
    { label: t('dm.dataSources'), value: '0', change: '', icon: 'pi pi-chart-line', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-500/10' },
    { label: t('dm.schemas'), value: '0', change: '', icon: 'pi pi-chart-bar', color: 'text-purple-500', bg: 'bg-purple-50 dark:bg-purple-500/10' },
    { label: t('dm.tables'), value: '0', change: '', icon: 'pi pi-hdd', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10' }
]);

const distributionChartData = ref({
    labels: [],
    datasets: [{ data: [], backgroundColor: ['#3b82f6', '#22c55e', '#a855f7', '#f59e0b', '#ef4444', '#06b6d4'], borderWidth: 0 }]
});

const distributionChartOptions = ref({
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { position: 'right', labels: { usePointStyle: true } } }
});

const flowTypeSeverity = { Batch: 'info', Stream: 'success' };
const selectedTableLineage = ref(null);
const syncing = ref(false);
const treeLoading = ref(false);

const filteredTree = computed(() => {
    if (!assetSearch.value) return assetTree.value;
    const q = assetSearch.value.toLowerCase();
    function filterNode(node) {
        const match = node.label?.toLowerCase().includes(q);
        const children = (node.children || []).map(filterNode).filter(Boolean);
        if (match || children.length) {
            return { ...node, children: children.length ? children : node.children };
        }
        return null;
    }
    return assetTree.value.map(filterNode).filter(Boolean);
});

onMounted(async () => {
    await Promise.all([loadMetadata(), loadFlows(), loadGrowthTrend()]);
    loadOverviewStats();
});

watch(selectedAsset, (node) => {
    if (node && node.data && node.data.tableId) {
        loadLineage(node.data.tableId);
    }
});

async function loadMetadata() {
    loading.value = true;
    treeLoading.value = true;
    try {
        const res = await listMetadata();
        const items = res.data || [];
        metadataList.value = items;
        buildTree(items);
        computeStats(items);
        computeChart(items);
    } catch (err) {
        console.error('Failed to load metadata:', err);
        assetTree.value = [];
    } finally {
        loading.value = false;
        treeLoading.value = false;
    }
}

function buildTree(items) {
    const root = {
        key: '0',
        label: t('dm.dataSources'),
        icon: 'pi pi-folder',
        children: (items || []).map((ds, di) => ({
            key: `0-${di}`,
            label: ds.name || ds.datasourceName || ds.datasource || t('dm.unknown'),
            icon: 'pi pi-folder-open',
            data: { type: 'datasource', id: ds.id },
            children: (ds.schemas || ds.children || []).map((schema, si) => ({
                key: `0-${di}-${si}`,
                label: schema.name || schema.schemaName || schema.schema || t('dm.unknown'),
                icon: 'pi pi-folder-open',
                data: { type: 'schema', id: schema.id },
                children: (schema.tables || schema.children || []).map((table, ti) => ({
                    key: `0-${di}-${si}-${ti}`,
                    label: table.name || table.tableName || t('dm.unknown'),
                    icon: 'pi pi-database',
                    data: { tableId: table.id || table.tableId, type: 'table', table }
                }))
            }))
        }))
    };
    assetTree.value = [root];
}

function computeStats(items) {
    let dataSources = 0,
        schemas = 0,
        tables = 0;
    (items || []).forEach((ds) => {
        dataSources++;
        (ds.schemas || ds.children || []).forEach((schema) => {
            schemas++;
            tables += (schema.tables || schema.children || []).length;
        });
    });
    statCards.value = [
        { label: t('dm.totalAssets'), value: String(dataSources + schemas + tables), change: '', icon: 'pi pi-database', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10' },
        { label: t('dm.dataSources'), value: String(dataSources), change: '', icon: 'pi pi-chart-line', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-500/10' },
        { label: t('dm.schemas'), value: String(schemas), change: '', icon: 'pi pi-chart-bar', color: 'text-purple-500', bg: 'bg-purple-50 dark:bg-purple-500/10' },
        { label: t('dm.tables'), value: String(tables), change: '', icon: 'pi pi-hdd', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10' }
    ];
}

function computeChart(items) {
    const labels = [];
    const data = [];
    (items || []).forEach((ds) => {
        const name = ds.name || ds.datasourceName || ds.datasource || t('dm.unknown');
        labels.push(name);
        const schemaList = ds.schemas || ds.children || [];
        let count = 0;
        schemaList.forEach((schema) => {
            count += (schema.tables || schema.children || []).length;
        });
        data.push(count || 1);
    });
    if (labels.length) {
        distributionChartData.value = {
            labels,
            datasets: [{ data, backgroundColor: ['#3b82f6', '#22c55e', '#a855f7', '#f59e0b', '#ef4444', '#06b6d4'], borderWidth: 0 }]
        };
    }
}

async function loadOverviewStats() {
    try {
        const res = await getOverviewStats();
        if (res.data) {
            const s = res.data;
            statCards.value = [
                { label: t('dm.totalAssets'), value: String(s.totalAssets || s.total || 0), change: s.assetChange || '', icon: 'pi pi-database', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10' },
                { label: t('dm.dataSources'), value: String(s.dataSources || s.sourceCount || 0), change: s.sourceChange || '', icon: 'pi pi-chart-line', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-500/10' },
                { label: t('dm.schemas'), value: String(s.schemas || s.schemaCount || 0), change: s.schemaChange || '', icon: 'pi pi-chart-bar', color: 'text-purple-500', bg: 'bg-purple-50 dark:bg-purple-500/10' },
                { label: t('dm.tables'), value: String(s.tables || s.tableCount || 0), change: s.tableChange || '', icon: 'pi pi-hdd', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10' }
            ];
        }
    } catch (_) {
        /* 忽略：地图预取失败不影响列表 */
    }
}

const growthMonths = () => [t('dm.jan'), t('dm.feb'), t('dm.mar'), t('dm.apr'), t('dm.may'), t('dm.jun')];

async function loadGrowthTrend() {
    try {
        const res = await getGrowthTrend();
        const d = res.data;
        if (d) {
            growthData.value = d;
            growthChartData.value = {
                labels: d.labels || growthMonths(),
                datasets: [
                    {
                        label: t('dm.dataVolume'),
                        data: d.data || [120, 145, 132, 168, 155, 190],
                        fill: true,
                        borderColor: '#3b82f6',
                        backgroundColor: 'rgba(59, 130, 246, 0.1)',
                        tension: 0.4,
                        pointBackgroundColor: '#3b82f6'
                    }
                ]
            };
        }
    } catch (_) {
        growthChartData.value = {
            labels: growthMonths(),
            datasets: [
                {
                    label: t('dm.dataVolume'),
                    data: [120, 145, 132, 168, 155, 190],
                    fill: true,
                    borderColor: '#3b82f6',
                    backgroundColor: 'rgba(59, 130, 246, 0.1)',
                    tension: 0.4,
                    pointBackgroundColor: '#3b82f6'
                }
            ]
        };
    }
}

async function loadLineage(tableId) {
    selectedTableLineage.value = null;
    lineageNodes.value = [];
    lineageEdges.value = [];
    try {
        const res = await getLineage(tableId);
        const data = res.data;
        if (!data) return;
        const flows = data.flows || (Array.isArray(data) ? data : []);
        if (flows.length) {
            selectedTableLineage.value = flows;
            buildLineageGraph(flows);
        }
    } catch (err) {
        console.error('Failed to load lineage:', err);
    }
}

function buildLineageGraph(flows) {
    const nodeMap = new Map();
    const edges = [];
    flows.forEach((f) => {
        if (f.source && !nodeMap.has(f.source)) nodeMap.set(f.source, { name: f.source, stage: detectStage(f.source) });
        if (f.target && !nodeMap.has(f.target)) nodeMap.set(f.target, { name: f.target, stage: detectStage(f.target) });
        if (f.source && f.target) edges.push({ from: f.source, to: f.target });
    });
    lineageNodes.value = Array.from(nodeMap.values());
    lineageEdges.value = edges;
}

function detectStage(name) {
    const n = (name || '').toUpperCase();
    if (n.startsWith('ODS') || n.includes('ODS')) return 'ODS';
    if (n.startsWith('DWD') || n.includes('DWD')) return 'DWD';
    if (n.startsWith('DWS') || n.includes('DWS')) return 'DWS';
    if (n.startsWith('ADS') || n.includes('ADS')) return 'ADS';
    if (n.startsWith('APP') || name === 'App' || n.includes('APP')) return 'App';
    return 'Other';
}

const stageColorMap = {
    ODS: 'text-blue-500 border-blue-500 bg-blue-50 dark:bg-blue-500/10',
    DWD: 'text-green-500 border-green-500 bg-green-50 dark:bg-green-500/10',
    DWS: 'text-purple-500 border-purple-500 bg-purple-50 dark:bg-purple-500/10',
    ADS: 'text-orange-500 border-orange-500 bg-orange-50 dark:bg-orange-500/10',
    App: 'text-cyan-500 border-cyan-500 bg-cyan-50 dark:bg-cyan-500/10',
    Other: 'text-surface-500 border-surface-400 bg-surface-50 dark:bg-surface-700/10'
};
const stageIconMap = { ODS: 'pi pi-database', DWD: 'pi pi-filter', DWS: 'pi pi-sitemap', ADS: 'pi pi-chart-bar', App: 'pi pi-window-maximize', Other: 'pi pi-question' };

const stageOrder = ['ODS', 'DWD', 'DWS', 'ADS', 'App', 'Other'];

const groupedLineageNodes = computed(() => {
    const groups = {};
    lineageNodes.value.forEach((n) => {
        if (!groups[n.stage]) groups[n.stage] = [];
        groups[n.stage].push(n);
    });
    return stageOrder.filter((s) => groups[s]).map((s) => ({ stage: s, nodes: groups[s], color: stageColorMap[s], icon: stageIconMap[s] }));
});

async function loadFlows() {
    try {
        const res = await listFlows();
        dataFlows.value = res.data || [];
    } catch (_) {
        dataFlows.value = [];
    }
}

function openAddFlow() {
    flowForm.value = { source: '', target: '', type: 'Batch', frequency: 'Daily', volume: 1000 };
    flowDialogVisible.value = true;
}

async function saveFlow() {
    savingFlow.value = true;
    try {
        const res = await createFlow(flowForm.value);
        dataFlows.value.push(res.data || flowForm.value);
        toast.add({ severity: 'success', summary: t('dm.flowCreated'), detail: t('dm.flowAdded'), life: 3000 });
        flowDialogVisible.value = false;
    } catch (err) {
        toast.add({ severity: 'error', summary: t('dm.error'), detail: t('dm.createFlowFailed'), life: 3000 });
    } finally {
        savingFlow.value = false;
    }
}

const assetDetailOwner = ref(t('dm.dataEngineering'));
const assetDetailUpdated = ref(new Date().toISOString().slice(0, 10));
const assetDetailColumns = ref([]);

async function syncMetadata() {
    syncing.value = true;
    try {
        await syncDsMetadata();
        toast.add({ severity: 'success', summary: t('dm.synced'), detail: t('dm.syncTriggered'), life: 3000 });
        await loadMetadata();
    } catch (err) {
        toast.add({ severity: 'error', summary: t('dm.syncFailed'), detail: t('dm.syncMetadataFailed'), life: 3000 });
    } finally {
        syncing.value = false;
    }
}

function onNodeSelect(ev) {
    const node = ev.node || ev;
    selectedAsset.value = node;
    if (node.data?.type === 'table' && node.data.table) {
        const cols = node.data.table.columns || [];
        assetDetailColumns.value = cols.map((c) => ({
            name: c.name || c.columnName || c.col || '—',
            type: c.type || c.dataType || c.data_type || '—',
            nullable: c.nullable !== undefined ? c.nullable : '—',
            comment: c.comment || c.description || '—'
        }));
        assetDetailOwner.value = node.data.table.owner || t('dm.dataEngineering');
        assetDetailUpdated.value = node.data.table.updatedAt ? node.data.table.updatedAt.slice(0, 10) : new Date().toISOString().slice(0, 10);
    } else {
        assetDetailColumns.value = [];
    }
}

function confirmDeleteFlow(flow) {
    confirm.require({
        message: t('dm.deleteFlowConfirm', { source: flow.source, target: flow.target }),
        header: t('dm.deleteFlowHeader'),
        icon: 'pi pi-exclamation-triangle',
        rejectLabel: t('common.cancel'),
        acceptLabel: t('common.delete'),
        rejectProps: { severity: 'secondary', text: true },
        acceptProps: { severity: 'danger' },
        accept: async () => {
            try {
                if (flow.id) await deleteFlow(flow.id);
                dataFlows.value = dataFlows.value.filter((f) => f !== flow);
                toast.add({ severity: 'success', summary: t('dm.deleted'), detail: t('dm.flowRemoved'), life: 3000 });
            } catch (_) {
                toast.add({ severity: 'error', summary: t('dm.error'), detail: t('dm.deleteFlowFailed'), life: 3000 });
            }
        }
    });
}
</script>

<template>
    <div>
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('dm.title') }}</div>
        <div class="card">
            <TabView v-model:activeIndex="activeTab">
                <TabPanel :header="t('dm.tabAssets')">
                    <div class="grid grid-cols-12 gap-6">
                        <div class="col-span-12 lg:col-span-4">
                            <div class="mb-4 flex gap-2">
                                <IconField class="flex-1">
                                    <InputIcon class="pi pi-search" />
                                    <InputText v-model="assetSearch" :placeholder="t('dm.searchAssets')" class="w-full" />
                                </IconField>
                                <Button icon="pi pi-refresh" severity="secondary" text rounded :loading="syncing" @click="syncMetadata" v-tooltip.left="t('dm.syncTooltip')" />
                            </div>
                            <Tree :value="filteredTree" selectionMode="single" @nodeSelect="onNodeSelect" class="w-full" :loading="treeLoading" />
                        </div>
                        <div class="col-span-12 lg:col-span-8">
                            <Panel :header="t('dm.assetDetail')" :toggleable="true">
                                <div v-if="selectedAsset" class="grid grid-cols-12 gap-4">
                                    <div class="col-span-6">
                                        <div class="mb-3">
                                            <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('dm.name') }}</div>
                                            <div class="text-surface-900 dark:text-surface-0 font-medium">{{ selectedAsset.label }}</div>
                                        </div>
                                        <div class="mb-3">
                                            <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('dm.type') }}</div>
                                            <Tag
                                                :value="selectedAsset.data?.type === 'table' ? t('dm.table') : selectedAsset.data?.type === 'schema' ? t('dm.schema') : t('dm.database')"
                                                :severity="selectedAsset.data?.type === 'table' ? 'info' : 'warn'"
                                            />
                                        </div>
                                        <div class="mb-3">
                                            <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('dm.owner') }}</div>
                                            <div class="text-surface-900 dark:text-surface-0 font-medium">{{ assetDetailOwner }}</div>
                                        </div>
                                    </div>
                                    <div class="col-span-6">
                                        <div class="mb-3">
                                            <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('dm.lastUpdated') }}</div>
                                            <div class="text-surface-900 dark:text-surface-0 font-medium">{{ assetDetailUpdated }}</div>
                                        </div>
                                    </div>
                                    <div v-if="assetDetailColumns.length" class="col-span-12 mt-2">
                                        <div class="text-surface-500 dark:text-surface-400 text-sm mb-2">{{ t('dm.columns') }}</div>
                                        <DataTable :value="assetDetailColumns" size="small" class="text-xs">
                                            <Column field="name" :header="t('dm.name')" />
                                            <Column field="type" :header="t('dm.type')" />
                                            <Column field="nullable" :header="t('dm.nullable')">
                                                <template #body="{ data }">
                                                    <Tag
                                                        :value="data.nullable === true || data.nullable === 'YES' ? t('common.yes') : t('common.no')"
                                                        :severity="data.nullable === true || data.nullable === 'YES' ? 'warn' : 'success'"
                                                        class="text-xs"
                                                    />
                                                </template>
                                            </Column>
                                            <Column field="comment" :header="t('dm.comment')" />
                                        </DataTable>
                                    </div>
                                </div>
                                <div v-else class="text-surface-400 text-center py-8">{{ t('dm.selectAsset') }}</div>
                            </Panel>
                        </div>
                    </div>
                </TabPanel>
                <TabPanel :header="t('dm.tabLineage')">
                    <div v-if="lineageNodes.length" class="flex flex-col items-center py-4">
                        <div class="flex items-center justify-center gap-4 md:gap-8 flex-wrap mb-4">
                            <template v-for="group in groupedLineageNodes" :key="group.stage">
                                <div class="flex flex-col gap-2">
                                    <div v-for="node in group.nodes" :key="node.name" class="flex flex-col items-center p-3 border rounded-lg min-w-[100px]" :class="group.color">
                                        <i :class="[group.icon, 'text-lg mb-1']"></i>
                                        <span class="text-sm font-medium text-center">{{ node.name }}</span>
                                    </div>
                                </div>
                                <i v-if="group.stage !== groupedLineageNodes[groupedLineageNodes.length - 1].stage" class="pi pi-arrow-right text-surface-400 text-xl self-center"></i>
                            </template>
                        </div>
                    </div>
                    <div v-else-if="selectedAsset?.data?.type === 'table' && lineageNodes.length === 0" class="flex flex-col items-center py-12 text-surface-400">
                        <i class="pi pi-sitemap text-4xl mb-3"></i>
                        <span>{{ t('dm.noLineage') }}</span>
                    </div>
                    <div v-else class="flex flex-col items-center py-12 text-surface-400">
                        <i class="pi pi-arrow-right text-4xl mb-3"></i>
                        <span>{{ t('dm.selectTableLineage') }}</span>
                    </div>
                </TabPanel>
                <TabPanel :header="t('dm.tabFlow')">
                    <div class="mb-4">
                        <Button :label="t('dm.addFlow')" icon="pi pi-plus" severity="primary" size="small" @click="openAddFlow" />
                    </div>
                    <DataTable :value="dataFlows" paginator :rows="5" :rowsPerPageOptions="[5, 10, 20]" sortField="source" :sortOrder="1">
                        <template #empty>
                            <div class="text-surface-400 text-center py-8">
                                <i class="pi pi-sitemap text-3xl mb-2 block"></i>
                                <span>{{ t('dm.noFlows') }}</span>
                            </div>
                        </template>
                        <Column field="source" :header="t('dm.source')" headerClass="whitespace-nowrap" style="min-width: 200px" sortable>
                            <template #body="{ data }">
                                <span class="font-medium">{{ data.source }}</span>
                            </template>
                        </Column>
                        <Column field="target" :header="t('dm.target')" headerClass="whitespace-nowrap" style="min-width: 200px" sortable>
                            <template #body="{ data }">
                                <span class="font-medium">{{ data.target }}</span>
                            </template>
                        </Column>
                        <Column field="type" :header="t('dm.type')" headerClass="whitespace-nowrap" style="min-width: 80px" sortable>
                            <template #body="{ data }">
                                <Tag :value="data.type" :severity="flowTypeSeverity[data.type] || 'info'" />
                            </template>
                        </Column>
                        <Column field="frequency" :header="t('dm.frequency')" headerClass="whitespace-nowrap" style="min-width: 100px" sortable />
                        <Column field="volume" :header="t('dm.volume')" headerClass="whitespace-nowrap" style="min-width: 100px" sortable />
                        <Column field="status" :header="t('dm.status')" headerClass="whitespace-nowrap" style="min-width: 90px" sortable>
                            <template #body="{ data }">
                                <Tag :value="data.status || t('dm.active')" :severity="(data.status || 'Active') === 'Active' ? 'success' : 'secondary'" />
                            </template>
                        </Column>
                        <Column header="" headerClass="whitespace-nowrap" style="width: 50px">
                            <template #body="slotProps">
                                <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="confirmDeleteFlow(slotProps.data)" />
                            </template>
                        </Column>
                    </DataTable>
                </TabPanel>
                <TabPanel :header="t('dm.tabOverview')">
                    <div class="grid grid-cols-12 gap-4 mb-6">
                        <div v-for="stat in statCards" :key="stat.label" class="col-span-12 sm:col-span-6 lg:col-span-3">
                            <div class="flex items-center p-4 rounded-lg shadow-sm border border-surface-200 dark:border-surface-700" :class="stat.bg">
                                <div class="flex items-center justify-center w-12 h-12 rounded-full mr-4" :class="stat.bg">
                                    <i :class="[stat.icon, stat.color, 'text-xl']"></i>
                                </div>
                                <div>
                                    <div class="text-surface-600 dark:text-surface-300 text-sm">{{ stat.label }}</div>
                                    <div class="flex items-baseline gap-2">
                                        <span class="text-xl font-bold" :class="stat.color">{{ stat.value }}</span>
                                        <span class="text-xs text-surface-500">{{ stat.change }}</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                    <div class="grid grid-cols-12 gap-6">
                        <div class="col-span-12 lg:col-span-6">
                            <Card>
                                <template #title>{{ t('dm.distributionTitle') }}</template>
                                <template #content>
                                    <Chart type="doughnut" :data="distributionChartData" :options="distributionChartOptions" class="h-64" />
                                </template>
                            </Card>
                        </div>
                        <div class="col-span-12 lg:col-span-6">
                            <Card>
                                <template #title>{{ t('dm.growthTitle') }}</template>
                                <template #content>
                                    <Chart type="line" :data="growthChartData" :options="growthChartOptions" class="h-64" />
                                </template>
                            </Card>
                        </div>
                    </div>
                </TabPanel>
            </TabView>
        </div>

        <Dialog v-model:visible="flowDialogVisible" :header="t('dm.addFlowDialog')" :modal="true" class="w-full max-w-md">
            <div class="flex flex-col gap-4">
                <div>
                    <label class="text-xs text-surface-500 block mb-1">{{ t('dm.sourceTable') }}</label>
                    <InputText v-model="flowForm.source" class="w-full" :placeholder="t('dm.phSource')" />
                </div>
                <div>
                    <label class="text-xs text-surface-500 block mb-1">{{ t('dm.targetTable') }}</label>
                    <InputText v-model="flowForm.target" class="w-full" :placeholder="t('dm.phTarget')" />
                </div>
                <div>
                    <label class="text-xs text-surface-500 block mb-1">{{ t('dm.type') }}</label>
                    <Select v-model="flowForm.type" :options="['Batch', 'Stream']" class="w-full" />
                </div>
                <div>
                    <label class="text-xs text-surface-500 block mb-1">{{ t('dm.frequency') }}</label>
                    <Select v-model="flowForm.frequency" :options="['Hourly', 'Daily', 'Weekly', 'Monthly']" class="w-full" />
                </div>
                <div>
                    <label class="text-xs text-surface-500 block mb-1">{{ t('dm.volumeRows') }}</label>
                    <InputNumber v-model="flowForm.volume" class="w-full" :min="0" />
                </div>
            </div>
            <template #footer>
                <Button :label="t('common.cancel')" severity="secondary" text @click="flowDialogVisible = false" />
                <Button :label="t('common.save')" severity="primary" @click="saveFlow" :loading="savingFlow" />
            </template>
        </Dialog>

        <ConfirmDialog />
    </div>
</template>

<style lang="scss" scoped></style>
