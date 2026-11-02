<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue';
import VChart from 'vue-echarts';
import { getData } from '@/api/charts';
import { buildChartOption } from '@/utils/chartOptions';
import { t } from '@/i18n';

const props = defineProps({
    widget: { type: Object, required: true },
    globalFilters: { type: Array, default: () => [] },
    crossFilters: { type: Array, default: () => [] },
    drill: { type: Object, default: null }
});
const emit = defineEmits(['point-click', 'rows', 'drill-back']);

const option = ref(null);
const rows = ref([]);
const isMock = ref(false);
const loading = ref(false);
let timer = null;
let reqId = 0;

const relevantFilters = computed(() => {
    const out = [];
    props.globalFilters.forEach((f) => out.push({ field: f.field, values: f.values }));
    props.crossFilters.forEach((f) => out.push({ field: f.field, values: [f.value] }));
    return out.filter((f) => (props.widget.dimensions || []).includes(f.field));
});

function clientFilter(rawRows) {
    if (!Array.isArray(rawRows) || !rawRows.length || typeof rawRows[0] !== 'object') return rawRows;
    let out = rawRows;
    relevantFilters.value.forEach((c) => {
        out = out.filter((r) => r && typeof r === 'object' && (!c.values.length || c.values.includes(String(r[c.field]))));
    });
    if (props.drill && props.drill.next) {
        let drillRows = out;
        (props.drill.levels || []).forEach((lvl) => {
            if (lvl.value === null || lvl.value === undefined) return;
            drillRows = drillRows.filter((r) => r && typeof r === 'object' && Object.prototype.hasOwnProperty.call(r, lvl.field) && String(r[lvl.field]) === String(lvl.value));
        });
        const field = props.drill.next;
        const metric = props.widget.metrics?.[0] || 'Value';
        const map = {};
        drillRows.forEach((r) => {
            const k = String(r[field] ?? '—');
            map[k] = (map[k] || 0) + Number(r[metric] ?? 0);
        });
        out = Object.entries(map).map(([k, v]) => ({ [field]: k, [metric]: v }));
    }
    return out;
}

function applyTooltip(opt) {
    if (opt?.tooltip) opt.tooltip.show = props.widget.hoverTooltip !== false;
    return opt;
}

function renderMock() {
    isMock.value = true;
    rows.value = [];
    option.value = applyTooltip(buildChartOption(props.widget.type, props.widget));
    emit('rows', { id: props.widget.id, rows: [], dataSourceId: props.widget.dataSourceId, dims: props.widget.dimensions });
}

async function run() {
    if (!props.widget.chartId) {
        renderMock();
        return;
    }
    loading.value = true;
    isMock.value = false;
    const id = ++reqId;
    try {
        const body = {};
        if (relevantFilters.value.length) body.filters = relevantFilters.value;
        if (props.drill) {
            const last = props.drill.levels?.[props.drill.levels.length - 1];
            if (last) body.drill = { field: last.field, value: last.value, next: props.drill.next };
        }
        const res = await getData(props.widget.chartId, Object.keys(body).length ? body : undefined);
        if (id !== reqId) return;
        const data = res?.data;
        if (data && Array.isArray(data.rows)) {
            const filtered = clientFilter(data.rows || []);
            if (Array.isArray(filtered) && filtered.length) {
                rows.value = filtered;
                const drillField = props.drill ? props.drill.next || props.drill.levels?.[props.drill.levels.length - 1]?.field : null;
                const chartWidget = drillField ? { ...props.widget, dimensions: [drillField, ...(props.widget.dimensions || [])] } : props.widget;
                option.value = applyTooltip(buildChartOption(props.widget.type, { ...chartWidget, data: { rows: filtered } }));
                emit('rows', { id: props.widget.id, rows: filtered, dataSourceId: props.widget.dataSourceId, dims: props.widget.dimensions });
                return;
            }
        }
        renderMock();
    } catch (e) {
        if (id !== reqId) return;
        console.error('Failed to fetch chart data', props.widget.label, e);
        renderMock();
    } finally {
        if (id === reqId) loading.value = false;
    }
}

function onChartClick(params) {
    const dims = props.widget.dimensions || [];
    if (!dims.length) return;
    const field = props.drill?.next || dims[0];
    emit('point-click', { widget: props.widget, field, value: params?.name ?? params?.value, rows: rows.value, params });
}

function onDrillBack() {
    emit('drill-back', props.widget.id);
}

watch([() => props.globalFilters, () => props.crossFilters, () => props.drill], () => {
    clearTimeout(timer);
    timer = setTimeout(run, 300);
});

onMounted(run);
onBeforeUnmount(() => clearTimeout(timer));

defineExpose({ run, rows });
</script>

<template>
    <div class="flex flex-col h-full min-h-0">
        <div v-if="drill && drill.levels?.length" class="flex items-center gap-1 mb-1 flex-wrap">
            <template v-for="(lvl, i) in drill.levels" :key="i">
                <i v-if="i > 0" class="pi pi-angle-right text-xs text-surface-400"></i>
                <Tag :value="lvl.field + ' = ' + lvl.value" severity="info" rounded />
            </template>
            <Button :label="t('dashboardRuntime.drillBack')" icon="pi pi-replay" text size="small" @click="onDrillBack" />
        </div>
        <div class="flex items-center gap-2 mb-1">
            <Tag v-if="isMock" severity="warn" :value="t('explore.mockData')" rounded />
            <i v-if="loading" class="pi pi-spin pi-spinner text-primary text-sm"></i>
        </div>
        <div class="flex-1 min-h-0 surface-ground border-round overflow-hidden">
            <VChart v-if="option" :option="option" autoresize style="height: 100%; width: 100%" @chart-click="onChartClick" />
            <div v-else-if="widget.type === 'KPI'" class="h-full flex flex-col items-center justify-center">
                <span class="text-5xl font-bold" :style="{ color: widget.color }">{{ rows?.[0]?.[widget.metrics?.[0]] ?? widget.metrics?.[0] ?? '—' }}</span>
                <span class="text-xs text-surface-400 mt-1">{{ widget.label }}</span>
            </div>
            <div v-else-if="widget.type === 'Table'" class="h-full p-2 overflow-auto">
                <DataTable v-if="rows.length" :value="rows" size="small" stripedRows scrollable scrollHeight="flex">
                    <Column v-for="col in Object.keys(rows[0])" :key="col" :field="col" :header="col" />
                </DataTable>
                <div v-else class="h-full flex items-center justify-center text-surface-400 text-sm">{{ t('dashboardRuntime.noData') }}</div>
            </div>
            <div v-else class="h-full flex items-center justify-center">
                <i class="pi pi-spin pi-spinner text-surface-400 text-2xl"></i>
            </div>
        </div>
    </div>
</template>
