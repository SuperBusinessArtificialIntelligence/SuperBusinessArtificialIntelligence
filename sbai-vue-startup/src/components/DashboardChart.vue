<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue';
import VChart from 'vue-echarts';
import { getData } from '@/api/charts';
import { buildChartOption, effectiveMetrics } from '@/utils/chartOptions';
import { applyClientFilters, clauseFromCrossFilter } from '@/utils/dashboardFilters';
import { t } from '@/i18n';

const props = defineProps({
    widget: { type: Object, required: true },
    globalFilters: { type: Array, default: () => [] },
    crossFilters: { type: Array, default: () => [] },
    drill: { type: Object, default: null },
    refreshToken: { type: Number, default: 0 },
    /** 全局时间范围条件（看板级注入，仅未自带时间列配置的图表） */
    timeClauses: { type: Array, default: () => [] },
    /** 注释层：单点 markLine / 区间 markArea */
    annotations: { type: Array, default: () => [] }
});
const emit = defineEmits(['point-click', 'rows', 'drill-back']);

const option = ref(null);
const rows = ref([]);
const metricKey = ref(null);
const errorMessage = ref('');
const errorDetail = ref('');
const loading = ref(false);
let timer = null;
let reqId = 0;

const relevantFilters = computed(() => {
    const out = [];
    props.globalFilters.forEach((f) => out.push({ ...f }));
    props.timeClauses.forEach((f) => out.push({ ...f }));
    props.crossFilters.forEach((f) => {
        const clause = clauseFromCrossFilter(f);
        if (clause) out.push(clause);
    });
    return out;
});

function resolveMetricKey(data) {
    const rows = Array.isArray(data?.rows) ? data.rows : [];
    const keys = rows.length && rows[0] && typeof rows[0] === 'object' ? Object.keys(rows[0]) : [];
    const metricColumns = Array.isArray(data?.metricColumns) ? data.metricColumns : [];
    const dimensionColumns = Array.isArray(data?.dimensionColumns) ? data.dimensionColumns : [];
    const dimCount = data?.semantic === true || metricColumns.length
        ? dimensionColumns.length
        : Math.max(keys.length - 1, 0);
    if (keys.length > dimCount) return keys[dimCount];
    if (metricColumns.length) return metricColumns[0];
    if (props.widget.metrics?.length) return props.widget.metrics[0];
    return null;
}

function clientFilter(rawRows, key) {
    let out = applyClientFilters(rawRows, relevantFilters.value);
    if (props.drill && props.drill.next) {
        let drillRows = out;
        (props.drill.levels || []).forEach((lvl) => {
            if (lvl.value === null || lvl.value === undefined) return;
            drillRows = drillRows.filter(
                (r) =>
                    r &&
                    typeof r === 'object' &&
                    Object.prototype.hasOwnProperty.call(r, lvl.field) &&
                    String(r[lvl.field]) === String(lvl.value)
            );
        });
        const field = props.drill.next;
        const metric = key || Object.keys(drillRows[0] || {})[Object.keys(drillRows[0] || {}).length - 1];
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

function resetEmpty() {
    option.value = null;
    rows.value = [];
    emit('rows', { id: props.widget.id, rows: [], dataSourceId: props.widget.dataSourceId, dims: props.widget.dimensions });
}

async function run() {
    if (!props.widget.chartId) {
        resetEmpty();
        return;
    }
    loading.value = true;
    errorMessage.value = '';
    errorDetail.value = '';
    const id = ++reqId;
    try {
        const body = {};
        if (relevantFilters.value.length) {
            // id 仅用于前端作用域匹配，不下发后端（ChartFilter 无此字段）
            body.filters = relevantFilters.value.map(({ id: _id, ...rest }) => rest);
        }
        if (props.drill) {
            const last = props.drill.levels?.[props.drill.levels.length - 1];
            if (last) body.drill = { field: last.field, value: last.value, next: props.drill.next };
        }
        const res = await getData(props.widget.chartId, Object.keys(body).length ? body : undefined);
        if (id !== reqId) return;
        const data = res?.data;
        if (data && Array.isArray(data.rows)) {
            const key = resolveMetricKey(data);
            metricKey.value = key;
            const filtered = clientFilter(data.rows || [], key);
            if (Array.isArray(filtered) && filtered.length) {
                rows.value = filtered;
                const drillField = props.drill ? props.drill.next || props.drill.levels?.[props.drill.levels.length - 1]?.field : null;
                const chartWidget = drillField ? { ...props.widget, dimensions: [drillField, ...(props.widget.dimensions || [])] } : props.widget;
                option.value = applyTooltip(
                    buildChartOption(props.widget.type, { ...chartWidget, data: { ...data, rows: filtered }, annotations: props.annotations }, { ...data, rows: filtered })
                );
                emit('rows', { id: props.widget.id, rows: filtered, dataSourceId: props.widget.dataSourceId, dims: props.widget.dimensions });
                return;
            }
        }
        resetEmpty();
    } catch (e) {
        if (id !== reqId) return;
        console.error('Failed to fetch chart data', props.widget.label, e);
        errorDetail.value = e?.response?.data?.message || e?.message || '';
        errorMessage.value = errorDetail.value || t('dashboardRuntime.viewFailed');
        resetEmpty();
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

const kpiValue = computed(() => {
    if (!rows.value.length) return '—';
    const row = rows.value[0];
    if (metricKey.value && row[metricKey.value] !== undefined && row[metricKey.value] !== null) return row[metricKey.value];
    const metrics = effectiveMetrics(props.widget);
    if (metrics.length && row[metrics[0]] !== undefined) return row[metrics[0]];
    const keys = Object.keys(row);
    return keys.length ? row[keys[keys.length - 1]] : '—';
});

watch([() => props.globalFilters, () => props.timeClauses, () => props.crossFilters, () => props.drill, () => props.refreshToken, () => props.annotations], () => {
    clearTimeout(timer);
    timer = setTimeout(run, 300);
});

onMounted(run);
onBeforeUnmount(() => clearTimeout(timer));

defineExpose({ run, rows, errorMessage });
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
            <Tag v-if="errorMessage" severity="danger" :value="t('dashboardRuntime.viewFailed')" rounded />
            <i v-if="loading" class="pi pi-spin pi-spinner text-primary text-sm"></i>
        </div>
        <div class="flex-1 min-h-0 surface-ground border-round overflow-hidden">
            <VChart v-if="option" :option="option" autoresize style="height: 100%; width: 100%" @chart-click="onChartClick" />
            <div v-else-if="widget.type === 'KPI'" class="h-full flex flex-col items-center justify-center px-3 text-center">
                <span class="text-5xl font-bold" :style="{ color: widget.color }">{{ kpiValue }}</span>
                <span class="text-xs text-surface-400 mt-1">{{ widget.label }}</span>
            </div>
            <div v-else-if="widget.type === 'Table'" class="h-full p-2 overflow-auto">
                <DataTable v-if="rows.length" :value="rows" size="small" stripedRows scrollable scrollHeight="flex">
                    <Column v-for="col in Object.keys(rows[0])" :key="col" :field="col" :header="col" />
                </DataTable>
                <div v-else class="h-full flex items-center justify-center text-surface-400 text-sm">{{ errorMessage || t('dashboardRuntime.noData') }}</div>
            </div>
            <div v-else-if="loading" class="h-full flex items-center justify-center">
                <i class="pi pi-spin pi-spinner text-surface-400 text-2xl"></i>
            </div>
            <div v-else-if="errorMessage" class="h-full flex flex-col items-center justify-center gap-2 px-3 text-center">
                <i class="pi pi-exclamation-circle text-red-500 text-2xl"></i>
                <span class="text-surface-500 text-xs break-all">{{ errorMessage }}</span>
            </div>
            <div v-else class="h-full flex flex-col items-center justify-center gap-2">
                <i class="pi pi-inbox text-surface-400 text-2xl"></i>
                <span class="text-surface-400 text-sm">{{ t('dashboardRuntime.noData') }}</span>
            </div>
        </div>
    </div>
</template>
