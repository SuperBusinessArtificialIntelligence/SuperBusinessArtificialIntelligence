<script setup>
import { ref, computed } from 'vue';
import { useToast } from 'primevue/usetoast';
import VChart from 'vue-echarts';
import { previewChart } from '@/api/datasets';
import { buildChartOption, effectiveMetrics } from '@/utils/chartOptions';
import { t } from '@/i18n';

const props = defineProps({
    type: { type: String, required: true },
    config: { type: Object, required: true },
    dataSourceId: { type: [Number, String], default: null },
    chartName: { type: String, default: '' },
    chartId: { type: [Number, String], default: null },
    height: { type: String, default: '100%' }
});
const emit = defineEmits(['saved']);

const toast = useToast();
const running = ref(false);
const option = ref(null);
const payloadData = ref(null);
const errorMessage = ref('');
const hasRun = ref(false);

const rows = computed(() => (Array.isArray(payloadData.value?.rows) ? payloadData.value.rows : []));
const isEmpty = computed(() => hasRun.value && !errorMessage.value && rows.value.length === 0);

const tableColumns = computed(() => (rows.value.length ? Object.keys(rows.value[0]) : []));

const kpiValue = computed(() => {
    if (!rows.value.length) return '—';
    const row = rows.value[0];
    const metricKey = payloadData.value?.metricColumns?.[0];
    if (metricKey && row[metricKey] !== undefined && row[metricKey] !== null) return row[metricKey];
    const keys = Object.keys(row);
    return keys.length ? row[keys[keys.length - 1]] : '—';
});

async function run() {
    if (!props.dataSourceId) {
        toast.add({ severity: 'warn', summary: t('explore.run'), detail: t('explore.runFirst'), life: 2500 });
        return;
    }
    running.value = true;
    hasRun.value = true;
    errorMessage.value = '';
    option.value = null;
    try {
        // 预览不落库（对齐 Superset ad-hoc Explore）：运行 = POST /charts/preview，
        // 不再创建/更新图表资产；图表仅在显式"保存"时落库。
        const dataRes = await previewChart({
            dataSourceId: props.dataSourceId,
            datasetId: props.config.datasetId ?? null,
            datasetConfig: { table: props.config.tableName || null, tableName: props.config.tableName || null },
            dataRequest: {
                dimensions: props.config.dimensions || [],
                metrics: effectiveMetrics(props.config),
                having: props.config.having || [],
                timeColumn: props.config.timeColumn || null,
                timeGrain: props.config.timeGrain || null,
                limit: 1000
            }
        });
        const data = dataRes?.data;
        payloadData.value = data || null;
        if (data && Array.isArray(data.rows) && data.rows.length) {
            option.value = buildChartOption(props.type, { ...props.config, data }, data);
        }
    } catch (e) {
        console.error('Failed to run chart query', e);
        payloadData.value = null;
        errorMessage.value = e?.response?.data?.message || e?.message || t('dashboardRuntime.viewFailed');
        toast.add({ severity: 'error', summary: t('explore.run'), detail: errorMessage.value, life: 3000 });
    } finally {
        running.value = false;
    }
}

defineExpose({ run, isEmpty, errorMessage, rows, payloadData });
</script>

<template>
    <div class="chart-preview relative h-full">
        <div class="flex justify-between items-center mb-2">
            <Tag v-if="errorMessage" severity="danger" :value="t('dashboardRuntime.viewFailed')" />
            <Tag v-else-if="isEmpty" severity="warn" :value="t('common.noData')" />
            <span v-else />
            <Button v-if="running" :label="t('explore.running')" icon="pi pi-spin pi-spinner" text size="small" :disabled="true" />
        </div>
        <div class="surface-ground border-round overflow-hidden" :style="{ height }">
            <VChart v-if="option" :option="option" autoresize style="height: 100%; width: 100%" />
            <div v-else-if="type === 'KPI'" class="flex flex-col items-center justify-content-center h-full px-3 text-center">
                <span v-if="rows.length" class="text-5xl font-bold text-primary">{{ kpiValue }}</span>
                <span v-else class="text-color-secondary">{{ errorMessage || t('common.noData') }}</span>
                <span class="text-color-secondary mt-2 text-sm">{{ props.config.metrics?.[0] || props.type }}</span>
            </div>
            <div v-else-if="type === 'Table'" class="p-3 overflow-auto" :style="{ height: '100%' }">
                <DataTable v-if="rows.length" :value="rows" stripedRows size="small" scrollable scrollHeight="flex">
                    <Column v-for="col in tableColumns" :key="col" :field="col" :header="col" />
                </DataTable>
                <div v-else class="flex items-center justify-content-center h-full text-color-secondary">
                    {{ errorMessage || t('common.noData') }}
                </div>
            </div>
            <div v-else-if="running" class="flex items-center justify-content-center h-full">
                <i class="pi pi-spin pi-spinner text-primary text-2xl"></i>
            </div>
            <div v-else-if="errorMessage" class="flex flex-col items-center justify-content-center h-full gap-2 px-4 text-center">
                <i class="pi pi-exclamation-circle text-red-500 text-3xl"></i>
                <span class="text-color-secondary text-sm break-all">{{ errorMessage }}</span>
            </div>
            <div v-else-if="isEmpty" class="flex flex-col items-center justify-center h-full gap-2">
                <i class="pi pi-inbox text-color-secondary text-3xl"></i>
                <span class="text-color-secondary text-sm">{{ t('common.noData') }}</span>
            </div>
            <div v-else class="flex items-center justify-center h-full">
                <span class="text-color-secondary">{{ t('explore.preview') }}</span>
            </div>
        </div>
    </div>
</template>

<style scoped lang="scss">
.chart-preview {
    width: 100%;
}
</style>
