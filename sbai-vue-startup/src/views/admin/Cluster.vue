<script setup>
import { ref, onMounted } from 'vue';
import { getClusterNodes } from '@/api/monitor';
import { t } from '@/i18n';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Tag from 'primevue/tag';
import Button from 'primevue/button';

const nodes = ref([]);
const loading = ref(true);

async function loadNodes() {
    loading.value = true;
    try {
        const res = await getClusterNodes();
        nodes.value = res.data || [];
    } catch (e) {
        console.error('Failed to load cluster nodes', e);
    }
    loading.value = false;
}

function statusSeverity(status) {
    return status === 'UP' ? 'success' : 'danger';
}

function formatUptime(ms) {
    if (!ms || ms === 0) return '-';
    const hours = Math.floor(ms / 3600000);
    const minutes = Math.floor((ms % 3600000) / 60000);
    if (hours >= 24) {
        const days = Math.floor(hours / 24);
        return `${days}d ${hours % 24}h`;
    }
    return `${hours}h ${minutes}m`;
}

onMounted(loadNodes);
</script>

<template>
    <div class="card p-6">
        <div class="flex items-center justify-between mb-4">
            <h2 class="text-2xl font-bold">{{ t('cluster.title') }}</h2>
            <Button icon="pi pi-refresh" :label="t('cluster.refresh')" severity="secondary" text @click="loadNodes" :loading="loading" />
        </div>
        <DataTable :value="nodes" :loading="loading" stripedRows>
            <Column field="nodeId" :header="t('cluster.nodeId')" />
            <Column field="hostname" :header="t('cluster.hostname')" />
            <Column field="ip" :header="t('cluster.ip')" />
            <Column field="port" :header="t('cluster.port')" />
            <Column field="role" :header="t('cluster.role')" />
            <Column field="status" :header="t('cluster.status')">
                <template #body="slotProps">
                    <Tag :value="slotProps.data.status" :severity="statusSeverity(slotProps.data.status)" />
                </template>
            </Column>
            <Column field="cpuUsage" :header="t('cluster.cpuUsage')">
                <template #body="slotProps"> {{ slotProps.data.cpuUsage.toFixed(1) }}% </template>
            </Column>
            <Column field="memoryUsage" :header="t('cluster.memoryUsage')">
                <template #body="slotProps"> {{ slotProps.data.memoryUsage.toFixed(1) }}% </template>
            </Column>
            <Column field="uptime" :header="t('cluster.uptime')">
                <template #body="slotProps">
                    {{ formatUptime(slotProps.data.uptime) }}
                </template>
            </Column>
            <Column field="lastHeartbeat" :header="t('cluster.lastHeartbeat')" />
        </DataTable>
    </div>
</template>
