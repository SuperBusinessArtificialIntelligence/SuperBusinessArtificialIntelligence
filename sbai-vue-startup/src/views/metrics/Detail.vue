<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import TabView from 'primevue/tabview';
import TabPanel from 'primevue/tabpanel';
import Fieldset from 'primevue/fieldset';
import Tag from 'primevue/tag';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Chart from 'primevue/chart';
import Button from 'primevue/button';
import { getById, getValues } from '@/api/metrics';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const id = computed(() => route.params.id);

const metric = ref({});
const loading = ref(false);

const alertRules = ref([
    { id: 1, metric: '', condition: '< 1,000,000', severity: 'High', status: 'Enabled' },
    { id: 2, metric: '', condition: 'Drop > 20% MoM', severity: 'Critical', status: 'Enabled' },
    { id: 3, metric: '', condition: 'Null > 5%', severity: 'Medium', status: 'Disabled' }
]);

const alertSeverity = {
    High: 'warn',
    Critical: 'danger',
    Medium: 'info'
};

const chartData = ref({
    labels: [],
    datasets: [{ label: t('metrics.value'), data: [], fill: false, borderColor: '#22c55e', tension: 0.4 }]
});

const chartOptions = ref({
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
        legend: { position: 'bottom' }
    },
    scales: {
        y: { beginAtZero: true }
    }
});

onMounted(async () => {
    loading.value = true;
    try {
        const res = await getById(id.value);
        metric.value = res.data || {};

        alertRules.value = alertRules.value.map((r) => ({ ...r, metric: metric.value.name }));

        const end = new Date().toISOString().split('T')[0];
        const startDate = new Date();
        startDate.setDate(startDate.getDate() - 56);
        const start = startDate.toISOString().split('T')[0];
        const valuesRes = await getValues(id.value, 'weekly', start, end);
        const values = valuesRes.data || [];
        if (values.length > 0) {
            chartData.value = {
                labels: values.map((v) => v.period || v.label || ''),
                datasets: [{ label: t('metrics.value'), data: values.map((v) => v.value), fill: false, borderColor: '#22c55e', tension: 0.4 }]
            };
        }
    } catch (e) {
        console.error('Failed to load metric detail:', e);
    } finally {
        loading.value = false;
    }
});
</script>

<template>
    <div class="card">
        <div class="flex items-center justify-between mb-6">
            <div class="flex items-center gap-3">
                <Button icon="pi pi-arrow-left" severity="secondary" text rounded @click="router.push({ name: 'metrics' })" v-tooltip.top="t('metrics.backToList')" />
                <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl">{{ metric.name }}</div>
            </div>
        </div>

        <TabView>
            <TabPanel :header="t('metrics.tabBasicInfo')">
                <div class="grid grid-cols-12 gap-6">
                    <div class="col-span-12 md:col-span-6">
                        <Fieldset :legend="t('metrics.legendGeneral')">
                            <div class="grid grid-cols-12 gap-4">
                                <div class="col-span-6 mb-1">
                                    <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.name') }}</div>
                                    <div class="text-surface-900 dark:text-surface-0 font-medium">{{ metric.name }}</div>
                                </div>
                                <div class="col-span-6 mb-1">
                                    <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.code') }}</div>
                                    <div class="text-surface-900 dark:text-surface-0 font-medium">{{ metric.code }}</div>
                                </div>
                                <div class="col-span-6 mb-1">
                                    <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.category') }}</div>
                                    <Tag :value="metric.category" severity="info" />
                                </div>
                                <div class="col-span-6 mb-1">
                                    <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.aggregation') }}</div>
                                    <div class="text-surface-900 dark:text-surface-0 font-medium">{{ metric.aggregationType }}</div>
                                </div>
                                <div class="col-span-12 mb-1">
                                    <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.description') }}</div>
                                    <div class="text-surface-900 dark:text-surface-0">{{ metric.description }}</div>
                                </div>
                                <div class="col-span-12">
                                    <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.createdBy') }}</div>
                                    <div class="text-surface-900 dark:text-surface-0 font-medium">{{ metric.createdBy }}</div>
                                </div>
                            </div>
                        </Fieldset>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <Fieldset :legend="t('metrics.legendStatus')">
                            <div class="mb-4">
                                <div class="flex justify-between mb-1">
                                    <span class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.status') }}</span>
                                    <Tag :value="metric.status === 1 ? t('metrics.active') : t('metrics.inactive')" :severity="metric.status === 1 ? 'success' : 'secondary'" />
                                </div>
                            </div>
                            <div class="mb-4">
                                <div class="flex justify-between mb-1">
                                    <span class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.dataSourceId') }}</span>
                                    <span class="text-surface-900 dark:text-surface-0 text-sm font-medium">{{ metric.dataSourceId }}</span>
                                </div>
                            </div>
                            <div>
                                <div class="flex justify-between mb-1">
                                    <span class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.refreshInterval') }}</span>
                                    <span class="text-surface-900 dark:text-surface-0 text-sm font-medium">{{ metric.refreshInterval }}h</span>
                                </div>
                            </div>
                        </Fieldset>
                    </div>
                </div>
            </TabPanel>
            <TabPanel :header="t('metrics.tabCalcRules')">
                <div class="grid grid-cols-12 gap-6">
                    <div class="col-span-12 md:col-span-4">
                        <Fieldset :legend="t('metrics.legendExpression')">
                            <div class="text-surface-900 dark:text-surface-0 font-mono text-sm bg-surface-100 dark:bg-surface-800 p-3 rounded break-all">{{ metric.expression }}</div>
                        </Fieldset>
                    </div>
                    <div class="col-span-12 md:col-span-4">
                        <Fieldset :legend="t('metrics.dataSourceId')">
                            <div class="text-surface-900 dark:text-surface-0 font-medium">{{ metric.dataSourceId }}</div>
                        </Fieldset>
                    </div>
                    <div class="col-span-12 md:col-span-4">
                        <Fieldset :legend="t('metrics.legendAggregation')">
                            <div class="text-surface-900 dark:text-surface-0 font-medium">{{ metric.aggregationType }}</div>
                        </Fieldset>
                    </div>
                </div>
            </TabPanel>
            <TabPanel :header="t('metrics.tabLineage')">
                <div class="grid grid-cols-12 gap-6">
                    <div class="col-span-12 md:col-span-6">
                        <Fieldset :legend="t('metrics.legendUpstream')">
                            <DataTable :value="metric.upstreamTables">
                                <Column field="name" :header="t('metrics.table')" headerClass="whitespace-nowrap" style="min-width: 160px">
                                    <template #body="{ data }">
                                        <span class="font-medium">{{ data.name }}</span>
                                    </template>
                                </Column>
                                <Column field="fields" :header="t('metrics.fields')" headerClass="whitespace-nowrap" style="min-width: 200px" />
                            </DataTable>
                        </Fieldset>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <Fieldset :legend="t('metrics.legendDownstream')">
                            <DataTable :value="metric.downstreamApplications">
                                <Column field="name" :header="t('metrics.application')" headerClass="whitespace-nowrap" style="min-width: 160px">
                                    <template #body="{ data }">
                                        <span class="font-medium">{{ data.name }}</span>
                                    </template>
                                </Column>
                                <Column field="type" :header="t('metrics.type')" headerClass="whitespace-nowrap" style="min-width: 100px" />
                                <Column field="owner" :header="t('metrics.owner')" headerClass="whitespace-nowrap" style="min-width: 120px" />
                            </DataTable>
                        </Fieldset>
                    </div>
                </div>
            </TabPanel>
            <TabPanel :header="t('metrics.tabQuality')">
                <div class="grid grid-cols-12 gap-6">
                    <div class="col-span-12 md:col-span-6">
                        <Fieldset :legend="t('metrics.legendQualityTrend')">
                            <Chart type="line" :data="chartData" :options="chartOptions" class="h-64" />
                        </Fieldset>
                    </div>
                    <div class="col-span-12 md:col-span-6">
                        <Fieldset :legend="t('metrics.legendAlertRules')">
                            <DataTable :value="alertRules">
                                <Column field="metric" :header="t('metrics.metric')" headerClass="whitespace-nowrap" style="min-width: 120px" />
                                <Column field="condition" :header="t('metrics.condition')" headerClass="whitespace-nowrap" style="min-width: 150px" />
                                <Column field="severity" :header="t('metrics.severity')" headerClass="whitespace-nowrap" style="min-width: 100px">
                                    <template #body="{ data }">
                                        <Tag :value="data.severity" :severity="alertSeverity[data.severity]" />
                                    </template>
                                </Column>
                                <Column field="status" :header="t('metrics.status')" headerClass="whitespace-nowrap" style="min-width: 90px">
                                    <template #body="{ data }">
                                        <Tag :value="data.status === 'Enabled' ? t('metrics.active') : t('metrics.inactive')" :severity="data.status === 'Enabled' ? 'success' : 'secondary'" />
                                    </template>
                                </Column>
                            </DataTable>
                        </Fieldset>
                    </div>
                </div>
            </TabPanel>
        </TabView>
    </div>
</template>

<style lang="scss" scoped></style>
