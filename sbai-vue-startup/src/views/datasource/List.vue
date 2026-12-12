<script setup>
import { ref, onMounted, computed } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { list as listDatasources, testConnection, deleteDs, listAcl, addAcl, deleteAcl } from '@/api/datasources';
import { useAuthStore } from '@/stores/auth';
import AclDialog from '@/components/admin/AclDialog.vue';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();
const auth = useAuthStore();
const isAdmin = computed(() => auth.isAdmin);

const typeOptions = ref([
    { label: t('ds.allTypes'), value: 'all' },
    { label: t('ds.rdbms'), value: 'rdbms' },
    { label: t('ds.nosql'), value: 'nosql' },
    { label: t('ds.cache'), value: 'cache' },
    { label: t('ds.search'), value: 'search' },
    { label: t('ds.file'), value: 'file' },
    { label: t('ds.api'), value: 'api' }
]);
const statusOptions = ref([
    { label: t('ds.allStatus'), value: 'all' },
    { label: t('ds.connected'), value: 'connected' },
    { label: t('ds.disconnected'), value: 'disconnected' },
    { label: t('ds.error'), value: 'error' }
]);

const selectedType = ref('all');
const selectedStatus = ref('all');
const searchQuery = ref('');

const typeIconMap = {
    rdbms: { icon: 'pi pi-database', color: 'text-blue-500' },
    nosql: { icon: 'pi pi-sitemap', color: 'text-green-500' },
    cache: { icon: 'pi pi-bolt', color: 'text-orange-500' },
    search: { icon: 'pi pi-search', color: 'text-purple-500' },
    file: { icon: 'pi pi-file', color: 'text-cyan-500' },
    api: { icon: 'pi pi-cloud', color: 'text-indigo-500' },
    mq: { icon: 'pi pi-share-alt', color: 'text-pink-500' },
    olap: { icon: 'pi pi-chart-bar', color: 'text-teal-500' }
};

const sources = ref([]);
const loading = ref(false);
const testingId = ref(null);

function loadSources() {
    loading.value = true;
    listDatasources()
        .then((r) => {
            sources.value = r.data || [];
        })
        .finally(() => {
            loading.value = false;
        });
}

onMounted(loadSources);

const statusSeverity = {
    connected: 'success',
    disconnected: 'warn',
    error: 'danger'
};

const statusDot = {
    connected: 'bg-green-500',
    disconnected: 'bg-yellow-500',
    error: 'bg-red-500'
};

function statusText(status) {
    const map = { connected: 'ds.connected', disconnected: 'ds.disconnected', error: 'ds.error', pending: 'ds.pending' };
    return map[status] ? t(map[status]) : status;
}

function relativeTime(dateStr) {
    if (!dateStr || dateStr === '-') return '-';
    const diff = Date.now() - new Date(dateStr).getTime();
    const mins = Math.floor(diff / 60000);
    if (mins < 1) return t('ds.justNow');
    if (mins < 60) return t('ds.minAgo', { n: mins });
    const hours = Math.floor(mins / 60);
    if (hours < 24) return t('ds.hourAgo', { n: hours });
    const days = Math.floor(hours / 24);
    return t('ds.dayAgo', { n: days });
}

function navigateToDetail(id) {
    router.push({ name: 'datasource-detail', params: { id } });
}

function handleTest(data) {
    testingId.value = data.id;
    testConnection(data.id)
        .then((r) => {
            const result = r.data || {};
            toast.add({ severity: result.success ? 'success' : 'error', summary: result.success ? 'Connection Successful' : 'Connection Failed', detail: result.message || (result.success ? 'Test passed' : 'Test failed'), life: 3000 });
            if (result.success) loadSources();
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: 'Connection Failed', detail: e.message || 'Unable to test connection', life: 3000 });
        })
        .finally(() => {
            testingId.value = null;
        });
}

function handleDelete(data) {
    if (!confirm(t('ds.deleteConfirm', { name: data.name }))) return;
    deleteDs(data.id)
        .then(() => {
            toast.add({ severity: 'success', summary: t('ds.deleted'), detail: t('ds.deletedDetail', { name: data.name }), life: 3000 });
            loadSources();
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: t('ds.deleteFailed'), detail: e.message || t('ds.unableToDelete'), life: 3000 });
        });
}

function handleEdit(data) {
    router.push({ name: 'datasource-new', params: { id: data.id } });
}

function handleBatchImport() {
    toast.add({ severity: 'info', summary: t('ds.batchImport'), detail: t('ds.batchImportInfo'), life: 3000 });
}

async function handleTestAll() {
    for (const source of sources.value) {
        testingId.value = source.id;
        try {
            const r = await testConnection(source.id);
            const result = r.data || {};
            toast.add({ severity: result.success ? 'success' : 'error', summary: result.success ? t('ds.connSuccess') : t('ds.connFailed'), detail: `${source.name}: ${result.message || (result.success ? t('ds.ok') : t('ds.failed'))}`, life: 3000 });
        } catch (e) {
            console.error('Test all connection failed', e);
            toast.add({ severity: 'error', summary: t('ds.connFailed'), detail: `${source.name}: ${e.message}`, life: 3000 });
        } finally {
            testingId.value = null;
        }
    }
}

// ==================== 数据源访问规则（ACL，仅管理员） ====================

const aclVisible = ref(false);
const aclTarget = ref(null);

function openAcl(source) {
    aclTarget.value = source.id;
    aclVisible.value = true;
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('ds.title') }}</div>

        <Toolbar class="mb-4">
            <template #start>
                <div class="flex flex-wrap gap-2">
                    <Button :label="t('ds.newDataSource')" icon="pi pi-plus" severity="primary" @click="router.push({ name: 'datasource-new' })" />
                    <Button :label="t('ds.batchImport')" icon="pi pi-upload" severity="secondary" outlined @click="handleBatchImport" />
                    <Button :label="t('ds.testConnection')" icon="pi pi-plug" severity="secondary" outlined @click="handleTestAll" />
                </div>
            </template>
            <template #end>
                <Button icon="pi pi-refresh" severity="secondary" text rounded @click="loadSources" />
            </template>
        </Toolbar>

        <div class="flex flex-wrap gap-3 items-center mb-4">
            <IconField class="w-full sm:w-64">
                <InputIcon class="pi pi-search" />
                <InputText v-model="searchQuery" :placeholder="t('ds.searchPlaceholder')" class="w-full" />
            </IconField>
            <Dropdown v-model="selectedType" :options="typeOptions" optionLabel="label" optionValue="value" class="w-full sm:w-44" />
            <Dropdown v-model="selectedStatus" :options="statusOptions" optionLabel="label" optionValue="value" class="w-full sm:w-44" />
        </div>

        <DataTable
            :value="sources"
            :loading="loading"
            paginator
            :rows="10"
            :rowsPerPageOptions="[10, 25, 50]"
            showCurrentPageReport
            :currentPageReportTemplate="t('ds.pageReport', { first: '{first}', last: '{last}', totalRecords: '{totalRecords}' })"
            paginatorTemplate="CurrentPageReport FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
            sortField="id"
            :sortOrder="1"
            @row-click="navigateToDetail($event.data.id)"
        >
            <Column field="status" :header="t('ds.colStatus')" sortable headerClass="whitespace-nowrap" style="min-width: 80px">
                <template #body="{ data }">
                    <div class="flex items-center gap-2">
                        <span class="w-2 h-2 rounded-full inline-block" :class="statusDot[data.status]"></span>
                        <Tag :value="statusText(data.status)" :severity="statusSeverity[data.status]" rounded />
                    </div>
                </template>
            </Column>
            <Column field="name" :header="t('ds.colName')" sortable headerClass="whitespace-nowrap" style="min-width: 200px">
                <template #body="{ data }">
                    <span class="font-medium cursor-pointer text-blue-600 dark:text-blue-400 hover:underline">{{ data.name }}</span>
                </template>
            </Column>
            <Column field="type" :header="t('ds.colType')" sortable headerClass="whitespace-nowrap" style="min-width: 140px">
                <template #body="{ data }">
                    <div class="flex items-center gap-2">
                        <i :class="[typeIconMap[data.type]?.icon || 'pi pi-database', typeIconMap[data.type]?.color || 'text-surface-500']"></i>
                        <span>{{ data.typeLabel }}</span>
                    </div>
                </template>
            </Column>
            <Column field="tables" :header="t('ds.colTables')" sortable headerClass="whitespace-nowrap" style="min-width: 80px" />
            <Column field="lastSync" :header="t('ds.colLastSync')" sortable headerClass="whitespace-nowrap" style="min-width: 120px">
                <template #body="{ data }">
                    <span class="text-surface-500 dark:text-surface-400 text-sm">{{ relativeTime(data.lastSync) }}</span>
                </template>
            </Column>
            <Column field="latency" :header="t('ds.colLatency')" sortable headerClass="whitespace-nowrap" style="min-width: 90px" />
            <Column :header="t('ds.colActions')" headerClass="whitespace-nowrap" style="min-width: 100px">
                <template #body="{ data }">
                    <div class="flex gap-1">
                        <Button icon="pi pi-plug" severity="success" text rounded size="small" v-tooltip.top="t('ds.test')" :loading="testingId === data.id" @click.stop="handleTest(data)" />
                        <Button icon="pi pi-pencil" severity="info" text rounded size="small" v-tooltip.top="t('ds.edit')" @click.stop="handleEdit(data)" />
                        <Button v-if="isAdmin" icon="pi pi-lock" severity="warning" text rounded size="small" v-tooltip.top="'访问规则（ACL）'" @click.stop="openAcl(data)" />
                        <Button icon="pi pi-trash" severity="danger" text rounded size="small" v-tooltip.top="t('ds.delete')" @click.stop="handleDelete(data)" />
                    </div>
                </template>
            </Column>
        </DataTable>

        <AclDialog
            v-model="aclVisible"
            title="数据源访问规则（ACL）"
            :targetId="aclTarget"
            :loadFn="listAcl"
            :addFn="addAcl"
            :deleteFn="deleteAcl"
        />
    </div>
</template>

<style lang="scss" scoped></style>
