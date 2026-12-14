<script setup>
import { ref, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { getById, getSchemas, getTables, getColumns, executeQuery, testConnection, deleteDs } from '@/api/datasources';
import { qrows, pickSchema, mapColumn, mapTable, toPreview, metaErrorMessage } from '@/utils/dsMeta';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();
const dsId = route.params.id;

const loading = ref(true);
const activeTab = ref(0);

const connectionInfo = ref({});
const statusSeverity = { connected: 'success', disconnected: 'warn', error: 'danger', pending: 'info' };

function statusText(status) {
    const map = { connected: 'ds.connected', disconnected: 'ds.disconnected', error: 'ds.error', pending: 'ds.pending' };
    return map[status] ? t(map[status]) : status;
}

const tables = ref([]);
const tableColumns = ref({});
const tableIndexes = ref({});

const previewRows = ref([]);
const previewColumns = ref([]);
const syncHistory = ref([]);
const syncStatusSeverity = { success: 'success', failed: 'danger', running: 'info', pending: 'warn' };
const operationLogs = ref([]);

// 元数据加载状态：失败时页面显示原因与重试入口，而不是空白
const metaError = ref('');
const loadingMeta = ref(false);

/** 后端返回 name/typeCode/connConfigJson 等原始字段；此处解析出页面展示所需的连接信息 */
function applyInfo(info) {
    let cfg = {};
    try {
        cfg = JSON.parse(info.connConfigJson || '{}') || {};
    } catch (e) {
        cfg = {};
    }
    connectionInfo.value = {
        ...info,
        type: info.typeCode || '-',
        version: info.version || '-',
        host: cfg.host || cfg.endpoint || cfg.endpointUrl || '-',
        port: cfg.port || '-',
        database: cfg.database || cfg.catalog || cfg.project || cfg.bucket || '-',
        username: cfg.username || '-',
        ssl: String(cfg.ssl ?? cfg.useSsl ?? 'false') === 'true',
        status: info.healthStatus === 1 ? 'connected' : info.healthStatus === 0 ? 'error' : 'pending'
    };
    return cfg;
}

function handleTest() {
    testConnection(dsId)
        .then((r) => {
            const result = r.data || {};
            toast.add({ severity: result.success ? 'success' : 'error', summary: result.success ? t('ds.connSuccess') : t('ds.connFailed'), detail: result.message || (result.success ? t('ds.testPassed') : t('ds.testFailed')), life: 3000 });
            if (result.success) {
                return getById(dsId).then((r) => {
                    applyInfo(r.data || {});
                });
            }
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: t('ds.connFailed'), detail: e.message || t('ds.unableToTest'), life: 3000 });
        });
}

function handleDelete() {
    if (!confirm(t('ds.deleteConfirmDs'))) return;
    deleteDs(dsId)
        .then(() => {
            toast.add({ severity: 'success', summary: t('ds.deleted'), detail: t('ds.deletedDs'), life: 3000 });
            router.push({ name: 'datasource' });
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: t('ds.deleteFailed'), detail: e.message || t('ds.unableToDelete'), life: 3000 });
        });
}

/** 加载表结构 + 首表数据预览（失败可重试，不影响基本信息展示） */
async function loadMeta() {
    metaError.value = '';
    loadingMeta.value = true;
    try {
        const infoRes = await getById(dsId);
        const cfg = applyInfo(infoRes.data || {});

        const schemasRes = await getSchemas(dsId);
        const schemaName = pickSchema(qrows(schemasRes), cfg);

        const tablesRes = await getTables(dsId, schemaName);
        tables.value = qrows(tablesRes).map(mapTable);

        if (tables.value.length) {
            const firstTable = tables.value[0].name;
            const [colsRes, queryRes] = await Promise.all([getColumns(dsId, schemaName, firstTable), executeQuery(dsId, `SELECT * FROM ${firstTable} LIMIT 20`)]);
            tableColumns.value[firstTable] = qrows(colsRes).map(mapColumn);
            const preview = toPreview(queryRes);
            previewColumns.value = preview.columns;
            previewRows.value = preview.rows;
        }
    } catch (e) {
        console.error('Failed to load datasource metadata', e);
        metaError.value = metaErrorMessage(e);
    } finally {
        loadingMeta.value = false;
    }
}

async function handleRefreshPreview() {
    try {
        await loadMeta();
        if (!metaError.value) {
            toast.add({ severity: 'success', summary: t('ds.refreshed'), detail: t('ds.previewReloaded'), life: 3000 });
        } else {
            toast.add({ severity: 'error', summary: t('ds.refreshFailed'), detail: metaError.value, life: 3000 });
        }
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ds.refreshFailed'), detail: e.message || t('ds.unableRefreshPreview'), life: 3000 });
    }
}

onMounted(async () => {
    try {
        const infoRes = await getById(dsId);
        applyInfo(infoRes.data || {});
    } catch (e) {
        console.error('Failed to load datasource detail', e);
    } finally {
        loading.value = false;
    }
    loadMeta();
});

function formatRows(v) {
    const n = Number(v);
    return Number.isFinite(n) ? n.toLocaleString() : v;
}

function formatPreviewCell(v) {
    if (v === null || v === undefined) return '-';
    if (typeof v === 'object') return JSON.stringify(v);
    return String(v);
}
</script>

<template>
    <div class="card">
        <div class="flex flex-wrap items-start justify-between mb-6">
            <div>
                <div class="flex items-center gap-3">
                    <span class="text-surface-900 dark:text-surface-0 font-medium text-2xl">{{ connectionInfo.name }}</span>
                    <Tag :value="statusText(connectionInfo.status)" :severity="statusSeverity[connectionInfo.status]" rounded />
                </div>
                <div class="text-surface-500 dark:text-surface-400 text-sm mt-1">{{ connectionInfo.type }} &middot; {{ t('ds.createdByOn', { user: connectionInfo.createdBy, date: connectionInfo.createdAt }) }}</div>
            </div>
            <div class="flex gap-2 mt-3 sm:mt-0">
                <Button :label="t('ds.testConnection')" icon="pi pi-plug" severity="secondary" outlined size="small" @click="handleTest" />
                <Button :label="t('ds.edit')" icon="pi pi-pencil" severity="secondary" outlined size="small" @click="router.push({ name: 'datasource-new', params: { id: dsId } })" />
                <Button :label="t('ds.delete')" icon="pi pi-trash" severity="danger" outlined size="small" @click="handleDelete" />
            </div>
        </div>

        <TabView v-model:activeIndex="activeTab">
            <TabPanel :header="t('ds.tabBasicInfo')">
                <div class="grid grid-cols-12 gap-4 max-w-3xl">
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.connName') }}</div>
                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ connectionInfo.name }}</div>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.databaseType') }}</div>
                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ connectionInfo.type }}</div>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.host') }}</div>
                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ connectionInfo.host }}</div>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.port') }}</div>
                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ connectionInfo.port }}</div>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.database') }}</div>
                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ connectionInfo.database }}</div>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.username') }}</div>
                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ connectionInfo.username }}</div>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.version') }}</div>
                        <Tag :value="connectionInfo.version" severity="info" rounded />
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.ssl') }}</div>
                        <Tag :value="connectionInfo.ssl ? t('ds.enabled') : t('ds.disabled')" :severity="connectionInfo.ssl ? 'success' : 'warn'" rounded />
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.status') }}</div>
                        <Tag :value="statusText(connectionInfo.status)" :severity="statusSeverity[connectionInfo.status]" rounded />
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.createdAt') }}</div>
                        <div class="text-surface-900 dark:text-surface-0 font-medium">{{ connectionInfo.createdAt }}</div>
                    </div>
                    <div v-if="connectionInfo.description" class="col-span-12">
                        <div class="text-surface-500 dark:text-surface-400 text-xs uppercase tracking-wider font-medium mb-1">{{ t('ds.description') }}</div>
                        <div class="text-surface-700 dark:text-surface-200">{{ connectionInfo.description }}</div>
                    </div>
                </div>
            </TabPanel>

            <TabPanel :header="t('ds.tabTableStructure')">
                <Message v-if="metaError" severity="warn" :closable="false" class="mb-3">
                    <div class="flex items-center gap-3 flex-wrap">
                        <span>{{ t('ds.metaLoadFailed') }}：{{ metaError }}</span>
                        <Button :label="t('ds.retry')" size="small" severity="warn" outlined :loading="loadingMeta" @click="loadMeta" />
                    </div>
                </Message>
                <DataTable :value="tables" :loading="loadingMeta">
                    <template #empty>
                        <div class="text-surface-500 dark:text-surface-400 text-sm py-3">{{ metaError ? t('ds.metaLoadFailed') : t('ds.noTables') }}</div>
                    </template>
                    <Column field="name" :header="t('ds.tableName')" sortable style="min-width: 160px">
                        <template #body="{ data }">
                            <span class="font-medium">{{ data.name }}</span>
                        </template>
                    </Column>
                    <Column field="rows" :header="t('ds.rows')" sortable style="min-width: 100px">
                        <template #body="{ data }">
                            {{ formatRows(data.rows) }}
                        </template>
                    </Column>
                    <Column field="size" :header="t('ds.size')" sortable style="min-width: 100px" />
                    <Column field="engine" :header="t('ds.engine')" sortable style="min-width: 100px" />
                    <Column field="columns" :header="t('ds.columns')" sortable style="min-width: 80px" />
                    <Column field="indexes" :header="t('ds.indexes')" sortable style="min-width: 80px" />
                    <Column :expander="true" headerClass="w-10" style="min-width: 2rem" />
                    <template #expansion="{ data }">
                        <div class="p-3 space-y-4">
                            <div>
                                <div class="text-sm font-medium text-surface-700 dark:text-surface-200 mb-2">{{ t('ds.columns') }}</div>
                                <DataTable :value="tableColumns[data.name] || []">
                                    <Column field="name" :header="t('ds.column')" style="min-width: 120px" />
                                    <Column field="type" :header="t('ds.type')" style="min-width: 120px" />
                                    <Column field="nullable" :header="t('ds.nullable')" style="min-width: 80px" />
                                    <Column field="key" :header="t('ds.key')" style="min-width: 60px" />
                                    <Column field="default" :header="t('ds.default')" style="min-width: 120px" />
                                    <Column field="comment" :header="t('ds.comment')" style="min-width: 160px" />
                                </DataTable>
                            </div>
                            <div>
                                <div class="text-sm font-medium text-surface-700 dark:text-surface-200 mb-2">{{ t('ds.indexes') }}</div>
                                <DataTable :value="tableIndexes[data.name] || []">
                                    <Column field="name" :header="t('ds.indexName')" style="min-width: 140px" />
                                    <Column field="columns" :header="t('ds.columns')" style="min-width: 160px" />
                                    <Column field="type" :header="t('ds.type')" style="min-width: 80px" />
                                    <Column field="unique" :header="t('ds.unique')" style="min-width: 80px">
                                        <template #body="{ data: idx }">
                                            <i :class="idx.unique ? 'pi pi-check text-green-500' : 'pi pi-times text-red-400'"></i>
                                        </template>
                                    </Column>
                                    <Column field="method" :header="t('ds.method')" style="min-width: 80px" />
                                </DataTable>
                            </div>
                        </div>
                    </template>
                </DataTable>
            </TabPanel>

            <TabPanel :header="t('ds.tabDataPreview')">
                <div class="flex items-center justify-between mb-3">
                    <span class="text-surface-500 dark:text-surface-400 text-sm">{{ t('ds.showingRows', { n: previewRows.length }) }}</span>
                    <Button icon="pi pi-refresh" text rounded size="small" v-tooltip.top="t('ds.refresh')" @click="handleRefreshPreview" />
                </div>
                <Message v-if="metaError" severity="warn" :closable="false" class="mb-3">
                    <div class="flex items-center gap-3 flex-wrap">
                        <span>{{ t('ds.metaLoadFailed') }}：{{ metaError }}</span>
                        <Button :label="t('ds.retry')" size="small" severity="warn" outlined :loading="loadingMeta" @click="loadMeta" />
                    </div>
                </Message>
                <DataTable :value="previewRows" :loading="loadingMeta">
                    <template #empty>
                        <div class="text-surface-500 dark:text-surface-400 text-sm py-3">{{ metaError ? t('ds.metaLoadFailed') : t('ds.noPreviewData') }}</div>
                    </template>
                    <Column v-for="col in previewColumns" :key="col.field" :field="col.field" :header="col.header" sortable style="min-width: 120px">
                        <template #body="{ data }">
                            <template v-if="col.field === 'is_active'">
                                <i :class="data.is_active ? 'pi pi-check-circle text-green-500' : 'pi pi-times-circle text-red-400'"></i>
                            </template>
                            <template v-else>
                                {{ formatPreviewCell(data[col.field]) }}
                            </template>
                        </template>
                    </Column>
                </DataTable>
            </TabPanel>

            <TabPanel :header="t('ds.tabSyncHistory')">
                <div class="flex flex-col gap-3">
                    <div v-for="sync in syncHistory" :key="sync.id" class="flex items-start gap-3 p-3 rounded-lg border border-surface-200 dark:border-surface-600">
                        <div class="flex-shrink-0 mt-1">
                            <i v-if="sync.status === 'success'" class="pi pi-check-circle text-green-500 text-lg"></i>
                            <i v-else-if="sync.status === 'failed'" class="pi pi-exclamation-circle text-red-500 text-lg"></i>
                            <i v-else class="pi pi-spinner text-blue-500 text-lg"></i>
                        </div>
                        <div class="flex-1">
                            <div class="flex flex-wrap items-center gap-2">
                                <span class="font-medium text-surface-700 dark:text-surface-200 text-sm">{{ sync.date }}</span>
                                <Tag :value="sync.status" :severity="syncStatusSeverity[sync.status]" rounded />
                                <Tag :value="sync.type" severity="info" rounded />
                            </div>
                            <div class="flex flex-wrap gap-4 mt-1 text-sm text-surface-500 dark:text-surface-400">
                                <span>{{ t('ds.duration') }} {{ sync.duration }}</span>
                                <span>{{ t('ds.rows') }}: {{ sync.rowsSynced.toLocaleString() }}</span>
                                <span v-if="sync.rowsFailed > 0" class="text-red-500">{{ t('ds.failed') }} {{ sync.rowsFailed }}</span>
                            </div>
                            <div v-if="sync.error" class="mt-1 text-sm text-red-500 bg-red-50 dark:bg-red-500/10 px-2 py-1 rounded">{{ sync.error }}</div>
                        </div>
                    </div>
                </div>
            </TabPanel>

            <TabPanel :header="t('ds.tabOperationLogs')">
                <DataTable :value="operationLogs">
                    <Column field="time" :header="t('ds.colTime')" sortable style="min-width: 160px" />
                    <Column field="user" :header="t('ds.colUser')" sortable style="min-width: 100px">
                        <template #body="{ data }">
                            <div class="flex items-center gap-2">
                                <Avatar :label="data.user[0]" size="small" shape="circle" />
                                <span>{{ data.user }}</span>
                            </div>
                        </template>
                    </Column>
                    <Column field="action" :header="t('ds.colAction')" sortable style="min-width: 100px">
                        <template #body="{ data }">
                            <Tag :value="data.action" :severity="data.action === 'Error' ? 'danger' : data.action === 'Create' ? 'success' : 'info'" rounded />
                        </template>
                    </Column>
                    <Column field="detail" :header="t('ds.colDetail')" style="min-width: 250px" />
                    <Column field="ip" :header="t('ds.colIp')" style="min-width: 120px" />
                </DataTable>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped></style>
