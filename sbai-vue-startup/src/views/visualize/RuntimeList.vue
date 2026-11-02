<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { list as listDashboards } from '@/api/dashboards';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();
const loading = ref(false);
const dashboards = ref([]);

onMounted(async () => {
    loading.value = true;
    try {
        const res = await listDashboards();
        dashboards.value = res.data || [];
    } catch (e) {
        console.error('Failed to load dashboards', e);
        toast.add({ severity: 'error', summary: t('runtimeList.loadFailed'), life: 3000 });
    } finally {
        loading.value = false;
    }
});

function viewDashboard(id) {
    router.push({ name: 'visualize-view', params: { id } });
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('menu.dashboardRuntime') }}</div>

        <div v-if="loading" class="py-16 flex justify-center">
            <i class="pi pi-spin pi-spinner text-surface-400 text-2xl"></i>
        </div>
        <div v-else-if="!dashboards.length" class="py-16 text-center text-surface-400">{{ t('runtimeList.empty') }}</div>
        <div v-else class="grid grid-cols-12 gap-4">
            <div v-for="dash in dashboards" :key="dash.id" class="col-span-12 sm:col-span-6 lg:col-span-4 xl:col-span-3">
                <Card class="relative overflow-hidden">
                    <template #title>
                        <div class="text-sm font-medium truncate">{{ dash.name }}</div>
                    </template>
                    <template #content>
                        <div class="flex items-center justify-between mt-1">
                            <span class="text-xs text-surface-400">{{ dash.createdBy || '' }}</span>
                            <Button :label="t('runtimeList.view')" icon="pi pi-eye" severity="primary" size="small" @click="viewDashboard(dash.id)" />
                        </div>
                    </template>
                </Card>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
