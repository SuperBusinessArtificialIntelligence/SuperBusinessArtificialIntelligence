<script setup>
import { ref, computed, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { list as listReports, deleteReport, exportReport, generate, getSchedule, updateSchedule } from '@/api/reports';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();
const activeTab = ref(0);
const searchQuery = ref('');
const loading = ref(false);
const reports = ref([]);

const scheduleDialog = ref(false);
const scheduleForm = ref({ id: null, name: '', cron: '', enabled: false, lastRunAt: null, nextFireHint: '' });

function openSchedule(row) {
    scheduleForm.value = {
        id: row.id,
        name: row.name,
        cron: row.scheduleCron || '',
        enabled: row.scheduleEnabled === 1 || row.scheduleEnabled === true,
        lastRunAt: row.lastRunAt,
        nextFireHint: ''
    };
    scheduleDialog.value = true;
    loadScheduleInfo(row.id);
}

async function loadScheduleInfo(id) {
    try {
        const res = await getSchedule(id);
        if (res.data) {
            scheduleForm.value.cron = res.data.scheduleCron || scheduleForm.value.cron;
            scheduleForm.value.enabled = !!res.data.scheduleEnabled;
            scheduleForm.value.lastRunAt = res.data.lastRunAt;
            scheduleForm.value.nextFireHint = res.data.nextFireHint || '';
        }
    } catch (e) {
        console.error('Failed to load schedule', e);
    }
}

async function saveSchedule() {
    try {
        await updateSchedule(scheduleForm.value.id, scheduleForm.value.cron, scheduleForm.value.enabled);
        toast.add({ severity: 'success', summary: '已保存', detail: '定时生成配置已更新', life: 3000 });
        scheduleDialog.value = false;
        await loadReports();
    } catch (e) {
        toast.add({ severity: 'error', summary: '失败', detail: e?.response?.data?.message || '调度保存失败', life: 3000 });
    }
}

onMounted(() => {
    loadReports();
});

const filteredReports = computed(() => {
    let result = reports.value;
    if (activeTab.value === 0) {
        result = result.filter((r) => r.createdBy === 'me');
    } else if (activeTab.value === 1) {
        result = result.filter((r) => r.shareStatus === 'shared');
    } else if (activeTab.value === 3) {
        result = [...result].sort((a, b) => new Date(b.updatedAt || 0) - new Date(a.updatedAt || 0));
    }
    if (searchQuery.value) {
        const q = searchQuery.value.toLowerCase();
        result = result.filter((r) => (r.name && r.name.toLowerCase().includes(q)) || (r.description && r.description.toLowerCase().includes(q)));
    }
    return result;
});

let searchTimer = null;
watch(searchQuery, () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {}, 300);
});

async function loadReports() {
    loading.value = true;
    try {
        const res = await listReports();
        reports.value = res.data || [];
    } catch (err) {
        console.error('Failed to load reports:', err);
        reports.value = [];
    } finally {
        loading.value = false;
    }
}

async function handleDelete(id) {
    try {
        await deleteReport(id);
        toast.add({ severity: 'success', summary: t('reports.deleted'), detail: t('reports.deletedMsg'), life: 3000 });
        await loadReports();
    } catch (err) {
        console.error('Failed to delete report:', err);
        toast.add({ severity: 'error', summary: t('reports.deleteFailed'), detail: err.message || t('reports.deleteFailedMsg'), life: 3000 });
    }
}

async function handleDownload(id, format) {
    try {
        const blob = await exportReport(id, format);
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute('download', `report.${format.toLowerCase()}`);
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
        toast.add({ severity: 'success', summary: t('reports.downloaded'), detail: t('reports.exportedAs', { format }), life: 3000 });
    } catch (err) {
        console.error('Failed to export report:', err);
        toast.add({ severity: 'error', summary: t('reports.downloadFailed'), detail: err.message || t('reports.exportFailedMsg'), life: 3000 });
    }
}

async function handleGenerate(id) {
    try {
        toast.add({ severity: 'info', summary: t('reports.generating'), detail: t('reports.generatingMsg'), life: 3000 });
        await generate(id);
        toast.add({ severity: 'success', summary: t('reports.generated'), detail: t('reports.generatedMsg'), life: 3000 });
        await loadReports();
    } catch (err) {
        console.error('Failed to generate report:', err);
        toast.add({ severity: 'error', summary: t('reports.generationFailed'), detail: err.message || t('reports.generationFailedMsg'), life: 3000 });
    }
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('reports.title') }}</div>

        <TabView v-model:activeIndex="activeTab">
            <TabPanel :header="t('reports.tabMine')" />
            <TabPanel :header="t('reports.tabShared')" />
            <TabPanel :header="t('reports.tabTemplates')" />
            <TabPanel :header="t('reports.tabRecent')" />
        </TabView>

        <div class="flex flex-wrap gap-2 items-center justify-between mb-4">
            <div class="flex flex-wrap gap-2">
                <Button :label="t('reports.newReport')" icon="pi pi-plus" severity="primary" @click="router.push('/reports/edit/new')" />
                <Button :label="t('reports.generateAi')" icon="pi pi-sparkles" severity="help" outlined @click="toast.add({ severity: 'info', summary: t('reports.aiGenerate'), detail: t('reports.selectReportToGenerate'), life: 3000 })" />
            </div>
            <IconField>
                <InputIcon class="pi pi-search" />
                <InputText v-model="searchQuery" :placeholder="t('reports.searchPlaceholder')" />
            </IconField>
        </div>

        <DataTable
            :value="filteredReports"
            paginator
            :rows="10"
            :rowsPerPageOptions="[10, 25, 50]"
            showCurrentPageReport
            :currentPageReportTemplate="t('reports.pageReport', { first: '{first}', last: '{last}', totalRecords: '{totalRecords}' })"
            paginatorTemplate="CurrentPageReport FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
            sortField="id"
            :sortOrder="1"
        >
            <Column field="name" :header="t('reports.name')" sortable headerClass="whitespace-nowrap" style="min-width: 200px">
                <template #body="{ data }">
                    <span class="font-medium">{{ data.name }}</span>
                </template>
            </Column>
            <Column field="reportType" :header="t('reports.type')" sortable headerClass="whitespace-nowrap" style="min-width: 100px">
                <template #body="{ data }">
                    <Tag :value="data.reportType" :severity="data.reportType === 'PDF' ? 'danger' : data.reportType === 'PPT' ? 'warn' : 'info'" />
                </template>
            </Column>
            <Column field="status" :header="t('reports.status')" sortable headerClass="whitespace-nowrap" style="min-width: 110px">
                <template #body="{ data }">
                    <Tag :value="data.status === 1 ? t('reports.published') : t('reports.draft')" :severity="data.status === 1 ? 'success' : 'warn'" />
                </template>
            </Column>
            <Column field="createdBy" :header="t('reports.owner')" sortable headerClass="whitespace-nowrap" style="min-width: 130px" />
            <Column field="updatedAt" :header="t('reports.lastModified')" sortable headerClass="whitespace-nowrap" style="min-width: 140px" />
            <Column :header="t('reports.actions')" headerClass="whitespace-nowrap" style="min-width: 120px">
                <template #body="{ data }">
                    <div class="flex gap-1">
                        <Button icon="pi pi-eye" severity="info" text rounded size="small" v-tooltip.top="t('reports.view')" @click="router.push({ name: 'report-edit', params: { id: data.id } })" />
                        <Button icon="pi pi-pencil" severity="contrast" text rounded size="small" v-tooltip.top="t('common.edit')" @click="router.push({ name: 'report-edit', params: { id: data.id } })" />
                        <Button icon="pi pi-download" severity="secondary" text rounded size="small" v-tooltip.top="t('reports.download')" @click="handleDownload(data.id, 'PDF')" />
                        <Button icon="pi pi-sparkles" severity="help" text rounded size="small" v-tooltip.top="t('reports.generate')" @click="handleGenerate(data.id)" />
                        <Button icon="pi pi-calendar" severity="warn" text rounded size="small" v-tooltip.top="定时生成" @click="openSchedule(data)" />
                        <Button icon="pi pi-trash" severity="danger" text rounded size="small" v-tooltip.top="t('common.delete')" @click="handleDelete(data.id)" />
                    </div>
                </template>
            </Column>
        </DataTable>
    </div>

    <Dialog v-model:visible="scheduleDialog" :header="'定时生成 - ' + scheduleForm.name" modal style="width: 480px">
        <div class="flex flex-col gap-4">
            <div class="flex items-center gap-2">
                <label class="font-medium">启用定时</label>
                <InputSwitch v-model="scheduleForm.enabled" />
            </div>
            <div>
                <label class="block font-medium mb-1">Cron 表达式</label>
                <InputText v-model="scheduleForm.cron" class="w-full" placeholder="0 0 8 * * ?" />
                <small class="text-color-secondary">示例：每天 8 点 → 0 0 8 * * ?；每周一 9 点 → 0 0 9 ? * MON</small>
            </div>
            <div v-if="scheduleForm.lastRunAt" class="text-sm text-color-secondary">上次执行：{{ scheduleForm.lastRunAt }}</div>
            <div v-if="scheduleForm.nextFireHint" class="text-sm text-color-secondary">
                {{ scheduleForm.nextFireHint }}
            </div>
        </div>
        <template #footer>
            <Button label="取消" severity="secondary" @click="scheduleDialog = false" />
            <Button label="保存" icon="pi pi-save" @click="saveSchedule" />
        </template>
    </Dialog>
</template>

<style lang="scss" scoped></style>
