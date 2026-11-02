<script setup>
import { ref, onMounted } from 'vue';
import ProgressSpinner from 'primevue/progressspinner';
import { list } from '@/api/dashboards';
import DashboardRuntime from '@/components/DashboardRuntime.vue';
import { t } from '@/i18n';

const dashboards = ref([]);
const showRuntime = ref(false);
const selectedId = ref(null);
const loading = ref(true);

function open(d) {
    selectedId.value = d.id;
    showRuntime.value = true;
}
function exitFullscreen() {
    if (document.fullscreenElement) {
        document.exitFullscreen();
    }
}

onMounted(async () => {
    try {
        const res = await list();
        dashboards.value = res.data || [];
    } catch (e) {
        console.error(e);
    } finally {
        loading.value = false;
    }
});
</script>

<template>
    <div class="w-full min-h-screen bg-slate-900 p-2 md:p-4">
        <div class="flex items-center justify-between mb-4">
            <h2 class="text-xl font-bold text-white">{{ t('screen.title') }}</h2>
            <Button :label="t('screen.exit')" severity="secondary" size="small" icon="pi pi-external-link" @click="exitFullscreen" />
        </div>
        <div v-if="loading" class="flex flex-col items-center justify-center py-20">
            <ProgressSpinner class="mb-4" />
            <p class="text-white text-sm">{{ t('screen.loading') }}</p>
        </div>
        <div v-else class="grid grid-cols-1 md:grid-cols-3 gap-3">
            <template v-if="dashboards.length > 0">
                <div v-for="d in dashboards" :key="d.id" class="card cursor-pointer hover:border-primary-500 transition" @click="open(d)">
                    <div class="font-semibold">{{ d.title || d.name || '#' + d.id }}</div>
                    <div class="text-sm text-surface-500">{{ t('screen.clickOpen') }}</div>
                </div>
            </template>
            <div v-else class="col-span-full text-center text-white py-12">
                <i class="pi pi-inbox text-4xl mb-3 opacity-50"></i>
                <p>{{ t('screen.noDashboards') }}</p>
            </div>
        </div>
        <Dialog v-model:visible="showRuntime" modal :style="{ width: '92vw', maxWidth: '1600px' }" :closable="false" maximizable>
            <DashboardRuntime v-if="selectedId" :dashboard-id="selectedId" mode="view" />
            <div class="flex justify-end mt-2">
                <Button :label="t('screen.close')" severity="secondary" size="small" @click="showRuntime = false" />
            </div>
        </Dialog>
    </div>
</template>
