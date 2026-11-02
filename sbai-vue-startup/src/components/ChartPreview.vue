<script setup>
import { ref, computed } from 'vue';
import { useToast } from 'primevue/usetoast';
import VChart from 'vue-echarts';
import { create, update, getData } from '@/api/charts';
import { buildChartOption } from '@/utils/chartOptions';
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
const isMock = ref(false);
const option = ref(null);

const payload = computed(() => ({
    name: props.chartName || props.type,
    chartType: props.type,
    dataSourceId: props.dataSourceId,
    chartConfigJson: JSON.stringify({ filters: props.config.filters || [], schema: props.config.schema, tableName: props.config.tableName }),
    datasetConfigJson: JSON.stringify({ dimensions: props.config.dimensions || [], metrics: props.config.metrics || [] })
}));

function renderMock() {
    isMock.value = true;
    option.value = buildChartOption(props.type, props.config);
}

async function run() {
    if (!props.dataSourceId) {
        toast.add({ severity: 'warn', summary: t('explore.run'), detail: t('explore.runFirst'), life: 2500 });
        return;
    }
    running.value = true;
    isMock.value = false;
    try {
        let id = props.chartId;
        if (id) {
            await update(id, payload.value);
        } else {
            const res = await create(payload.value);
            id = res.data?.id;
            if (!id) {
                toast.add({ severity: 'error', summary: t('explore.saveFailed'), detail: t('explore.saveFailedMsg'), life: 3000 });
                return;
            }
            emit('saved', id);
        }
        const dataRes = await getData(id);
        const data = dataRes?.data;
        if (data && (data.rows || data.series || data.values)) {
            option.value = buildChartOption(props.type, { ...props.config, data });
        } else {
            renderMock();
        }
    } catch (e) {
        console.error('Failed to run chart query', e);
        renderMock();
    } finally {
        running.value = false;
    }
}

defineExpose({ run, isMock });
</script>

<template>
    <div class="chart-preview relative h-full">
        <div class="flex justify-between items-center mb-2">
            <Tag v-if="isMock" severity="warn" :value="t('explore.mockData')" />
            <span v-else />
            <Button v-if="running" :label="t('explore.running')" icon="pi pi-spin pi-spinner" text size="small" :disabled="true" />
        </div>
        <div class="surface-ground border-round overflow-hidden" :style="{ height }">
            <VChart v-if="option" :option="option" autoresize style="height: 100%; width: 100%" />
            <div v-else-if="type === 'KPI'" class="flex flex-col items-center justify-content-center h-full">
                <span class="text-5xl font-bold text-primary">{{ (props.config.metrics || ['Value'])[0] }}</span>
                <span class="text-color-secondary mt-2">{{ props.type }}</span>
            </div>
            <div v-else-if="type === 'Table'" class="p-3 overflow-auto">
                <DataTable :value="(props.config.dimensions || ['A', 'B', 'C']).map((d, i) => ({ dimension: d, value: (i + 1) * 7 + ((i * 3) % 11) }))" stripedRows size="small">
                    <Column field="dimension" :header="t('explore.dimensions')" />
                    <Column field="value" :header="t('explore.metrics')" />
                </DataTable>
            </div>
            <div v-else class="flex items-center justify-content-center h-full">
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
