<script setup>
import { ref, watch, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { list as listLogs, exportLogs } from '@/api/audit';
import { t } from '@/i18n';

const toast = useToast();

const expandedRows = ref([]);
const loading = ref(false);
const logs = ref([]);

const filters = ref({
    dateRange: null,
    level: null,
    type: null,
    search: ''
});

const logLevels = ['ALL', 'INFO', 'WARN', 'ERROR'];
const logTypes = ['Login', 'Operation', 'Error'];

let debounceTimer = null;

onMounted(() => {
    loadLogs();
});

watch(
    () => [filters.value.dateRange, filters.value.level, filters.value.type, filters.value.search],
    () => {
        clearTimeout(debounceTimer);
        debounceTimer = setTimeout(() => {
            loadLogs();
        }, 300);
    },
    { deep: true }
);

async function loadLogs() {
    loading.value = true;
    try {
        const params = {};
        if (filters.value.dateRange && filters.value.dateRange[0]) {
            params.startDate = filters.value.dateRange[0].toISOString();
            params.endDate = filters.value.dateRange[1] ? filters.value.dateRange[1].toISOString() : params.startDate;
        }
        if (filters.value.level && filters.value.level !== 'ALL') {
            params.level = filters.value.level;
        }
        if (filters.value.type) {
            params.type = filters.value.type;
        }
        if (filters.value.search) {
            params.search = filters.value.search;
        }
        const res = await listLogs(params);
        logs.value = res.data || [];
    } catch (err) {
        console.error('Failed to load logs:', err);
        logs.value = [];
    } finally {
        loading.value = false;
    }
}

async function handleExport() {
    try {
        const params = {};
        if (filters.value.dateRange && filters.value.dateRange[0]) {
            params.startDate = filters.value.dateRange[0].toISOString();
            params.endDate = filters.value.dateRange[1] ? filters.value.dateRange[1].toISOString() : params.startDate;
        }
        if (filters.value.level && filters.value.level !== 'ALL') params.level = filters.value.level;
        if (filters.value.type) params.type = filters.value.type;
        if (filters.value.search) params.search = filters.value.search;
        const res = await exportLogs(params);
        const url = window.URL.createObjectURL(new Blob([res.data]));
        const a = document.createElement('a');
        a.href = url;
        a.download = `logs-export-${new Date().toISOString().slice(0, 10)}.csv`;
        a.click();
        window.URL.revokeObjectURL(url);
        toast.add({ severity: 'success', summary: t('admin.exported'), detail: t('admin.logsExported'), life: 3000 });
    } catch (err) {
        console.error('Failed to export logs:', err);
        toast.add({ severity: 'error', summary: t('admin.failed'), detail: err?.response?.data?.message || t('admin.exportFailed'), life: 3000 });
    }
}

function onRowExpand(event) {
    const log = event.data;
    if (log && log.detail) {
        toast.add({ severity: 'info', summary: t('admin.logDetail'), detail: t('admin.expandedLog', { action: log.action || log.type }), life: 2000 });
    }
}
</script>

<template>
    <div class="logs-page p-4">
        <div class="flex justify-between items-center mb-3">
            <span class="text-xl font-semibold">{{ t('admin.systemLogs') }}</span>
            <Button :label="t('admin.export')" icon="pi pi-download" severity="secondary" @click="handleExport" />
        </div>

        <div class="flex gap-2 mb-3 flex-wrap items-center">
            <Calendar v-model="filters.dateRange" selectionMode="range" :placeholder="t('admin.dateRange')" class="w-14rem" />
            <Dropdown v-model="filters.level" :options="logLevels" :placeholder="t('admin.level')" class="w-10rem" />
            <Dropdown v-model="filters.type" :options="logTypes" :placeholder="t('admin.type')" class="w-10rem" />
            <InputText v-model="filters.search" :placeholder="t('admin.searchPlaceholder')" class="w-16rem" />
        </div>

        <DataTable :value="logs" stripedRows :paginator="true" :rows="15" :rowsPerPageOptions="[15, 30, 50]" class="p-datatable-sm" expandedRows v-model:expandedRows="expandedRows" @rowExpand="onRowExpand">
            <Column expander style="width: 3rem" />
            <Column field="timestamp" :header="t('admin.timestamp')" />
            <Column field="user" :header="t('admin.user')" />
            <Column :header="t('admin.type')">
                <template #body="{ data }">
                    <Tag :value="data.type" :severity="data.type === 'Login' ? 'info' : data.type === 'Operation' ? 'warn' : 'danger'" />
                </template>
            </Column>
            <Column :header="t('admin.level')">
                <template #body="{ data }">
                    <Tag :value="data.level" :severity="data.level === 'ERROR' ? 'danger' : data.level === 'WARN' ? 'warn' : 'info'" />
                </template>
            </Column>
            <Column field="module" :header="t('admin.module')" />
            <Column field="action" :header="t('admin.action')" />
            <Column field="ip" :header="t('admin.ipAddress')" />
            <template #expansion="{ data }">
                <div class="p-3">
                    <p class="font-medium">{{ t('admin.detail') }}:</p>
                    <p>{{ data.detail }}</p>
                </div>
            </template>
        </DataTable>
    </div>
</template>

<style lang="scss" scoped>
.logs-page {
    min-height: 100%;
}
</style>
