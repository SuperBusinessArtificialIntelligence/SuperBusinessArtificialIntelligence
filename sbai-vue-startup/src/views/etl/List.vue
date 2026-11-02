<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { listPipelines, runPipeline, deletePipeline } from '@/api/etl';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();

const loading = ref(false);
const runningId = ref(null);

const statCards = ref([]);

const tasks = ref([]);

const statusSeverity = {
    Draft: 'secondary',
    Running: 'info',
    Success: 'success',
    Completed: 'success',
    Failed: 'danger',
    Waiting: 'warn',
    Paused: 'warn'
};

const scheduleTypes = ref([t('etl.allTypes'), t('etl.daily'), t('etl.hourly'), t('etl.weekly'), t('etl.monthly'), t('etl.cron'), t('etl.manual')]);
const statusFilters = ref([t('etl.allStatuses'), t('etl.statusRunning_'), t('etl.success'), t('etl.failed'), t('etl.waiting'), t('etl.paused'), t('etl.draft')]);

const selectedSchedule = ref(t('etl.allTypes'));
const selectedStatus = ref(t('etl.allStatuses'));
const searchQuery = ref('');

function loadPipelines() {
    loading.value = true;
    listPipelines()
        .then((r) => {
            const pipeList = r.data?.data || [];
            tasks.value = pipeList.map((p) => ({
                id: p.id,
                name: p.name,
                status: p.status || 'Draft',
                scheduleType: p.scheduleType || p.schedule || '-',
                lastRun: p.lastRun || p.last_run || '-',
                nextRun: p.nextRun || p.next_run || '-',
                duration: p.duration || '-'
            }));
            const running = pipeList.filter((p) => p.status === 'Running').length;
            const waiting = pipeList.filter((p) => p.status === 'Waiting' || p.status === 'Pending' || p.status === 'Draft').length;
            const completed = pipeList.filter((p) => p.status === 'Success' || p.status === 'Completed').length;
            const failed = pipeList.filter((p) => p.status === 'Failed').length;
            statCards.value = [
                { label: t('etl.statusRunning'), count: running, icon: 'pi pi-spin pi-spinner', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10' },
                { label: t('etl.statusWaiting'), count: waiting, icon: 'pi pi-clock', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10' },
                { label: t('etl.statusCompleted'), count: completed, icon: 'pi pi-check-circle', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-500/10' },
                { label: t('etl.statusFailed'), count: failed, icon: 'pi pi-exclamation-circle', color: 'text-red-500', bg: 'bg-red-50 dark:bg-red-500/10' }
            ];
        })
        .finally(() => {
            loading.value = false;
        });
}

onMounted(loadPipelines);

function handleRun(data) {
    runningId.value = data.id;
    runPipeline(data.id)
        .then((r) => {
            const result = r.data?.data || {};
            toast.add({ severity: 'success', summary: t('etl.pipelineStarted'), detail: result.message || t('etl.nowRunning', { name: data.name }), life: 3000 });
            loadPipelines();
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: t('etl.runFailed'), detail: e.message || t('etl.unableToStart'), life: 3000 });
        })
        .finally(() => {
            runningId.value = null;
        });
}

function handleDelete(data) {
    if (!confirm(t('etl.deleteConfirm', { name: data.name }))) return;
    deletePipeline(data.id)
        .then(() => {
            toast.add({ severity: 'success', summary: t('etl.deleted'), detail: t('etl.deletedMsg', { name: data.name }), life: 3000 });
            loadPipelines();
        })
        .catch((e) => {
            toast.add({ severity: 'error', summary: t('etl.deleteFailed'), detail: e.message || t('etl.unableToDelete'), life: 3000 });
        });
}

function handleEdit(data) {
    router.push({ name: 'etl-edit', params: { id: data.id } });
}

function handleShowMore(data, type) {
    if (type === 'schedule') {
        toast.add({ severity: 'info', summary: t('etl.comingSoon'), detail: t('etl.scheduleDialogSoon'), life: 3000 });
    } else if (type === 'history') {
        toast.add({ severity: 'info', summary: t('etl.comingSoon'), detail: t('etl.historyViewSoon'), life: 3000 });
    } else {
        toast.add({ severity: 'info', summary: t('etl.moreActions'), detail: t('etl.optionsFor', { name: data.name }), life: 3000 });
    }
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('etl.title') }}</div>

        <div class="grid grid-cols-12 gap-4 mb-6">
            <div v-for="stat in statCards" :key="stat.label" class="col-span-12 sm:col-span-6 lg:col-span-3">
                <div class="flex items-center p-4 rounded-lg shadow-sm border border-surface-200 dark:border-surface-700" :class="stat.bg">
                    <div class="flex items-center justify-center w-12 h-12 rounded-full mr-4" :class="stat.bg">
                        <i :class="[stat.icon, stat.color, 'text-xl']"></i>
                    </div>
                    <div>
                        <div class="text-surface-600 dark:text-surface-300 text-sm">{{ stat.label }}</div>
                        <div class="text-2xl font-bold" :class="stat.color">{{ stat.count }}</div>
                    </div>
                </div>
            </div>
        </div>

        <div class="flex flex-wrap gap-2 items-center justify-between mb-4">
            <div class="flex flex-wrap gap-2">
                <Button :label="t('etl.newTask')" icon="pi pi-plus" severity="primary" @click="router.push({ name: 'etl-new' })" />
                <Button :label="t('etl.scheduleConfig')" icon="pi pi-calendar-clock" severity="secondary" outlined @click="toast.add({ severity: 'info', summary: t('etl.comingSoon'), detail: t('etl.scheduleDialogSoon'), life: 3000 })" />
                <Button :label="t('etl.executionHistory')" icon="pi pi-history" severity="secondary" outlined @click="toast.add({ severity: 'info', summary: t('etl.comingSoon'), detail: t('etl.historyViewSoon'), life: 3000 })" />
                <Button :label="t('etl.templateLibrary')" icon="pi pi-book" severity="secondary" outlined @click="router.push({ name: 'templates' })" />
            </div>
        </div>

        <div class="flex flex-wrap gap-3 items-center mb-4">
            <IconField class="w-full sm:w-64">
                <InputIcon class="pi pi-search" />
                <InputText v-model="searchQuery" :placeholder="t('etl.searchTasks')" class="w-full" />
            </IconField>
            <Dropdown v-model="selectedStatus" :options="statusFilters" class="w-full sm:w-44" />
            <Dropdown v-model="selectedSchedule" :options="scheduleTypes" class="w-full sm:w-44" />
        </div>

        <DataTable
            :value="tasks"
            :loading="loading"
            paginator
            :rows="10"
            :rowsPerPageOptions="[10, 25, 50]"
            showCurrentPageReport
            :currentPageReportTemplate="t('etl.pageReport', { first: '{first}', last: '{last}', totalRecords: '{totalRecords}' })"
            paginatorTemplate="CurrentPageReport FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
            sortField="id"
            :sortOrder="1"
        >
            <Column field="name" :header="t('etl.taskName')" sortable headerClass="whitespace-nowrap" style="min-width: 200px">
                <template #body="{ data }">
                    <span class="font-medium">{{ data.name }}</span>
                </template>
            </Column>
            <Column field="status" :header="t('etl.status')" sortable headerClass="whitespace-nowrap" style="min-width: 120px">
                <template #body="{ data }">
                    <Tag :value="data.status" :severity="statusSeverity[data.status] || 'secondary'" />
                </template>
            </Column>
            <Column field="scheduleType" :header="t('etl.schedule')" sortable headerClass="whitespace-nowrap" style="min-width: 110px" />
            <Column field="lastRun" :header="t('etl.lastRun')" sortable headerClass="whitespace-nowrap" style="min-width: 160px" />
            <Column field="nextRun" :header="t('etl.nextRun')" sortable headerClass="whitespace-nowrap" style="min-width: 160px" />
            <Column field="duration" :header="t('etl.duration')" sortable headerClass="whitespace-nowrap" style="min-width: 100px" />
            <Column :header="t('etl.actions')" headerClass="whitespace-nowrap" style="min-width: 120px">
                <template #body="{ data }">
                    <div class="flex gap-1">
                        <Button icon="pi pi-play" severity="success" text rounded size="small" v-tooltip.top="t('etl.run')" :loading="runningId === data.id" @click="handleRun(data)" />
                        <Button icon="pi pi-pencil" severity="info" text rounded size="small" v-tooltip.top="t('etl.edit')" @click="handleEdit(data)" />
                        <Button icon="pi pi-trash" severity="danger" text rounded size="small" v-tooltip.top="t('etl.delete')" @click="handleDelete(data)" />
                        <Button icon="pi pi-bars" text rounded size="small" v-tooltip.top="t('etl.more')" @click="handleShowMore(data)" />
                    </div>
                </template>
            </Column>
        </DataTable>
    </div>
</template>

<style lang="scss" scoped></style>
