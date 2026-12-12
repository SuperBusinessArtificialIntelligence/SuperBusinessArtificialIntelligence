import 'echarts';
import 'echarts-wordcloud';
import { t } from '@/i18n';
import chinaGeo from '@/assets/map/china.json';
import { registerMap } from 'echarts';
import { getRenderer } from './chartRegistry';
import { registerChartType as registerPluginChart, registeredChartTypes as registeredPluginCharts, unregisterChartType as unregisterPluginChart, getChartDefinition as getRegistryChartDefinition, clearRegistry as clearPluginRegistry } from './chartRegistry';
registerMap('china', chinaGeo);

export const PALETTE = ['#6366f1', '#8b5cf6', '#ec4899', '#ef4444', '#f59e0b', '#10b981', '#06b6d4', '#64748b'];

export const CHART_TYPES = [
    { name: 'Bar', group: 'comparison', icon: 'pi pi-chart-bar' },
    { name: 'Line', group: 'comparison', icon: 'pi pi-chart-line' },
    { name: 'Area', group: 'trend', icon: 'pi pi-chart-line' },
    { name: 'DualAxis', group: 'comparison', icon: 'pi pi-chart-bar' },
    { name: 'Radar', group: 'comparison', icon: 'pi pi-star' },
    { name: 'Boxplot', group: 'statistics', icon: 'pi pi-chart-bar' },
    { name: 'Pie', group: 'composition', icon: 'pi pi-chart-pie' },
    { name: 'Scatter', group: 'distribution', icon: 'pi pi-circle' },
    { name: 'EffectScatter', group: 'distribution', icon: 'pi pi-circle' },
    { name: 'Heatmap', group: 'distribution', icon: 'pi pi-th-large' },
    { name: 'Calendar', group: 'distribution', icon: 'pi pi-calendar' },
    { name: 'Parallel', group: 'distribution', icon: 'pi pi-th-large' },
    { name: 'WordCloud', group: 'distribution', icon: 'pi pi-comments' },
    { name: 'Funnel', group: 'process', icon: 'pi pi-arrow-down' },
    { name: 'Sankey', group: 'process', icon: 'pi pi-sort' },
    { name: 'Gauge', group: 'statistics', icon: 'pi pi-gauge' },
    { name: 'Treemap', group: 'hierarchy', icon: 'pi pi-sitemap' },
    { name: 'Sunburst', group: 'hierarchy', icon: 'pi pi-sun' },
    { name: 'Candlestick', group: 'trend', icon: 'pi pi-chart-line' },
    { name: 'Waterfall', group: 'composition', icon: 'pi pi-chart-bar' },
    { name: 'KPI', group: 'statistics', icon: 'pi pi-chart-bar' },
    { name: 'Table', group: 'statistics', icon: 'pi pi-table' },
    { name: 'Map', group: 'distribution', icon: 'pi pi-map' },
    { name: 'GeoMap', group: 'geography', icon: 'pi pi-globe' },
    { name: 'GeoHeat', group: 'geography', icon: 'pi pi-map' }
];

export const chartTypeNames = new Set(CHART_TYPES.map((c) => c.name));

/** 图表类型是否可渲染（内置 25 类或已注册的自定义类型）。 */
export function isKnownChartType(type) {
    return chartTypeNames.has(type) || !!getRenderer(type);
}

/** 插件注册入口（转发注册表，便于第三方只 import chartOptions）。 */
export function registerChartType(def) {
    return registerPluginChart(def);
}

export function registeredChartTypes() {
    return registeredPluginCharts();
}

export function unregisterChartType(type) {
    return unregisterPluginChart(type);
}

export function getChartDefinition(type) {
    return getRegistryChartDefinition(type);
}

export function clearRegistry() {
    clearPluginRegistry();
}

// 后端 chartType（小写）→ 前端 UI 名称的完整映射，与后端 CHART_TYPES 一一对应
export const typeNameMap = {
    bar: 'Bar',
    line: 'Line',
    area: 'Area',
    dualaxis: 'DualAxis',
    radar: 'Radar',
    boxplot: 'Boxplot',
    pie: 'Pie',
    scatter: 'Scatter',
    effectscatter: 'EffectScatter',
    heatmap: 'Heatmap',
    calendar: 'Calendar',
    parallel: 'Parallel',
    wordcloud: 'WordCloud',
    funnel: 'Funnel',
    sankey: 'Sankey',
    gauge: 'Gauge',
    treemap: 'Treemap',
    sunburst: 'Sunburst',
    candlestick: 'Candlestick',
    waterfall: 'Waterfall',
    kpi: 'KPI',
    table: 'Table',
    map: 'Map',
    geomap: 'GeoMap',
    geoheat: 'GeoHeat'
};

export const typeGroupLabels = {
    comparison: () => t('explore.typeGroupComparison'),
    trend: () => t('explore.typeGroupTrend'),
    distribution: () => t('explore.typeGroupDistribution'),
    composition: () => t('explore.typeGroupComposition'),
    process: () => t('explore.typeGroupProcess'),
    statistics: () => t('explore.typeGroupStatistics'),
    hierarchy: () => t('explore.typeGroupHierarchy'),
    geography: () => t('explore.typeGroupGeography')
};

export const AGGREGATE_OPTIONS = [
    { label: 'SUM', value: 'sum' },
    { label: 'AVG', value: 'avg' },
    { label: 'MIN', value: 'min' },
    { label: 'MAX', value: 'max' },
    { label: 'COUNT', value: 'count' },
    { label: 'COUNT DISTINCT', value: 'count_distinct' }
];

export const TIME_GRAINS = [
    { label: '-', value: null },
    { label: '秒', value: 'second' },
    { label: '分钟', value: 'minute' },
    { label: '小时', value: 'hour' },
    { label: '天', value: 'day' },
    { label: '周', value: 'week' },
    { label: '月', value: 'month' },
    { label: '季度', value: 'quarter' },
    { label: '年', value: 'year' }
];

const AGGREGATE_PATTERN = /^\s*(sum|avg|min|max|count)\s*\(\s*(?:distinct\s+)?([A-Za-z_][\w.]*|\*)\s*\)\s*$/i;
const COUNT_DISTINCT_PATTERN = /^\s*count_distinct\s*\(\s*([A-Za-z_][\w.]*)\s*\)\s*$/i;

export function isAggregateMetric(value) {
    return AGGREGATE_PATTERN.test(value || '') || COUNT_DISTINCT_PATTERN.test(value || '');
}

export function metricExpression(column, aggregate) {
    if (!column) return column;
    if (!aggregate) return column;
    if (aggregate === 'count_distinct') return `count(distinct ${column})`;
    return `${aggregate}(${column})`;
}

/** 把表单里的裸列名指标转换成后端可聚合的表达式；已是聚合表达式则原样保留。 */
export function effectiveMetrics(w) {
    const metrics = (w?.metrics || []).filter(Boolean);
    const aggregate = w?.metricAgg;
    if (!aggregate) return metrics;
    return metrics.map((m) => (isAggregateMetric(m) ? m : metricExpression(m, aggregate)));
}

/** 从保存的指标表达式反解出列名和聚合方式，供编辑表单回填。 */
export function parseMetrics(metrics) {
    const columns = [];
    const aggregates = new Set();
    (metrics || []).forEach((m) => {
        const aggregate = AGGREGATE_PATTERN.exec(m);
        const distinct = COUNT_DISTINCT_PATTERN.exec(m);
        if (aggregate) {
            const column = aggregate[2];
            if (column && column !== '*') columns.push(column);
            aggregates.add(aggregate[1].toLowerCase());
        } else if (distinct) {
            columns.push(distinct[1]);
            aggregates.add('count_distinct');
        } else if (m) {
            columns.push(m);
        }
    });
    return { columns, aggregate: aggregates.size === 1 ? [...aggregates][0] : null };
}

function toNumber(value) {
    if (value === null || value === undefined || value === '') return null;
    const parsed = Number(value);
    return Number.isFinite(parsed) ? parsed : null;
}

function colors(w, index, total) {
    if (total <= 1 && w?.color) return w.color;
    return PALETTE[index % PALETTE.length];
}

/**
 * 把查询结果拆成“维度分类 + 多指标序列”。
 * 列顺序与后端 SELECT 一致：维度在前、指标在后；因此即使方言改写了列名（如 DATE_TRUNC），也能按位置对齐。
 */
export function extractSeries(w, data) {
    const payload = data || w?.data;
    const rows = Array.isArray(payload?.rows) ? payload.rows.filter((r) => r && typeof r === 'object') : [];
    if (!rows.length) return null;
    const keys = Object.keys(rows[0]);
    if (!keys.length) return null;

    const dimensions = (w?.dimensions || []).filter(Boolean);
    const dimensionColumns = Array.isArray(payload?.dimensionColumns) ? payload.dimensionColumns : [];
    const metricColumns = Array.isArray(payload?.metricColumns) ? payload.metricColumns : [];
    const metrics = effectiveMetrics(w);
    const semantic = payload?.semantic === true;

    let dimCount;
    if (semantic) {
        // 语义模型：维度列数量由后端精确给出（含时间粒度表达式）。
        dimCount = dimensionColumns.length;
    } else if (metricColumns.length) {
        // 旧 fields 模型但含聚合：非聚合字段都被后端标为维度列。
        dimCount = dimensionColumns.length;
    } else if (dimensions.length) {
        // 旧 fields 模型 + 原始投影：保留首列作维度、其余作指标的兼容行为。
        dimCount = Math.min(dimensions.length, Math.max(keys.length - 1, 0));
    } else {
        dimCount = keys.length > 1 ? 1 : 0;
    }
    dimCount = Math.max(0, Math.min(dimCount, keys.length));
    const metCount = keys.length - dimCount;
    if (metCount <= 0) return null;

    const dimKeys = keys.slice(0, dimCount);
    const metKeys = keys.slice(dimCount);
    const series = metKeys.map((key, i) => ({
        key,
        name: metricColumns[i] || metrics[i] || key,
        data: rows.map((row) => toNumber(row[key]))
    }));
    const hasValue = series.some((s) => s.data.some((value) => value !== null));
    if (!hasValue) return null;

    const categories = rows.map((row) => (dimKeys.length ? dimKeys.map((k) => String(row[k] ?? '')).join(' / ') : ''));
    const dimValues = (index) => rows.map((row) => String(row[dimKeys[index]] ?? ''));
    return { rows, keys, dimKeys, metKeys, series, categories, dimValues, hasValue };
}

export function buildChartOption(type, w, data) {
    const pluginRenderer = getRenderer(type);
    if (pluginRenderer) {
        return applyAnnotations(pluginRenderer(w, data), w);
    }
    return applyAnnotations(buildChartOptionRaw(type, w, data), w);
}

/**
 * 注释层标记（对齐 Superset Annotations 的基础能力）：
 * 单点 → markLine（xAxis 定位）；区间（endValue 有值）→ markArea。
 * 附加到每个 series，ECharts 在非类目轴上会自动忽略 xAxis 型标记。
 */
export function applyAnnotations(option, w) {
    const annotations = Array.isArray(w?.annotations) ? w.annotations : [];
    if (!option || !option.series?.length || !annotations.length) return option;
    const points = annotations.filter((a) => a?.timeValue && !a?.endValue);
    const ranges = annotations.filter((a) => a?.timeValue && a?.endValue);
    const markLine = points.length
        ? {
              silent: true,
              symbol: 'none',
              lineStyle: { type: 'dashed', width: 1.5 },
              label: { show: true, position: 'insideEndTop', fontSize: 10 },
              data: points.map((a) => ({
                  xAxis: a.timeValue,
                  name: a.label || '',
                  lineStyle: { color: a.color || '#64748b' },
                  label: { color: a.color || '#64748b', formatter: a.label || '' }
              }))
          }
        : null;
    const markArea = ranges.length
        ? {
              silent: true,
              label: { show: true, position: 'insideTop', fontSize: 10 },
              data: ranges.map((a) => [
                  {
                      xAxis: a.timeValue,
                      name: a.label || '',
                      itemStyle: { color: (a.color || '#64748b') + '22' }
                  },
                  { xAxis: a.endValue }
              ])
          }
        : null;
    option.series.forEach((s) => {
        if (markLine) s.markLine = { ...(s.markLine || {}), ...markLine };
        if (markArea) s.markArea = { ...(s.markArea || {}), ...markArea };
    });
    return option;
}

function buildChartOptionRaw(type, w, data) {
    if (type === 'KPI' || type === 'Table') return null;
    const extracted = extractSeries(w, data);
    if (!extracted) return null;
    const { categories, series } = extracted;
    const total = series.length;
    const first = series[0];
    const colorAt = (i) => colors(w, i, total);
    const axisBase = {
        xAxis: { type: 'category', data: categories, show: categories.length > 1 },
        yAxis: { type: 'value', show: false },
        grid: { top: 8, bottom: 8, left: 8, right: 8 }
    };
    const legend = total > 1 ? { legend: { show: true, top: 0 } } : {};

    switch (type) {
        case 'Bar':
            return {
                tooltip: { trigger: 'axis' },
                ...legend,
                ...axisBase,
                series: series.map((s, i) => ({ type: 'bar', name: s.name, data: s.data, itemStyle: { color: colorAt(i) } }))
            };
        case 'Line':
            return {
                tooltip: { trigger: 'axis' },
                ...legend,
                ...axisBase,
                series: series.map((s, i) => ({ type: 'line', name: s.name, data: s.data, smooth: true, lineStyle: { color: colorAt(i) }, itemStyle: { color: colorAt(i) } }))
            };
        case 'Area':
            return {
                tooltip: { trigger: 'axis' },
                ...legend,
                ...axisBase,
                series: series.map((s, i) => ({ type: 'line', name: s.name, data: s.data, smooth: true, areaStyle: { color: colorAt(i), opacity: 0.3 }, lineStyle: { color: colorAt(i) }, itemStyle: { color: colorAt(i) } }))
            };
        case 'DualAxis':
            return {
                tooltip: { trigger: 'axis' },
                ...legend,
                xAxis: { type: 'category', data: categories, show: categories.length > 1 },
                yAxis: [{ type: 'value', show: false }, { type: 'value', show: false }],
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: series.map((s, i) => ({ type: i % 2 === 0 ? 'bar' : 'line', name: s.name, yAxisIndex: i % 2, data: s.data, itemStyle: { color: colorAt(i) } }))
            };
        case 'Pie':
            return {
                tooltip: { trigger: 'item' },
                series: [{ type: 'pie', radius: ['30%', '70%'], center: ['50%', '50%'], data: categories.map((name, i) => ({ name, value: first.data[i] })) }]
            };
        case 'Scatter':
            return {
                tooltip: { trigger: 'item' },
                ...legend,
                xAxis: { type: 'value', show: false },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: series.map((s, i) => ({ type: 'scatter', name: s.name, data: s.data.map((v, j) => [j + 1, v]), symbolSize: 8, itemStyle: { color: colorAt(i) } }))
            };
        case 'EffectScatter':
            return {
                tooltip: { trigger: 'item' },
                ...legend,
                xAxis: { type: 'value', show: false },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: series.map((s, i) => ({ type: 'effectScatter', name: s.name, data: s.data.map((v, j) => [j + 1, v]), symbolSize: 10, rippleEffect: { brushType: 'stroke' }, itemStyle: { color: colorAt(i) } }))
            };
        case 'Radar':
            return {
                tooltip: { trigger: 'item' },
                ...legend,
                radar: { indicator: categories.map((name) => ({ name })), radius: '60%' },
                series: series.map((s, i) => ({ type: 'radar', name: s.name, data: [{ value: s.data }], areaStyle: { color: colorAt(i), opacity: 0.2 }, lineStyle: { color: colorAt(i) }, itemStyle: { color: colorAt(i) } }))
            };
        case 'Boxplot': {
            // 只有在提供 5 个指标（最小/下四分位/中位/上四分位/最大）时才认为统计口径完整，绝不合成数值。
            if (total < 5) return null;
            return {
                tooltip: { trigger: 'axis' },
                xAxis: { type: 'category', data: categories, show: categories.length > 1 },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: [{ type: 'boxplot', name: 'Boxplot', data: categories.map((_, i) => series.slice(0, 5).map((s) => s.data[i])), itemStyle: { color: colorAt(0) } }]
            };
        }
        case 'Candlestick':
            // 需要 4 个指标（开/收/低/高）；不足则不渲染，避免用系数编造蜡烛。
            if (total < 4) return null;
            return {
                tooltip: { trigger: 'axis' },
                xAxis: { type: 'category', data: categories, show: categories.length > 1 },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: [{ type: 'candlestick', name: 'Candlestick', data: categories.map((_, i) => series.slice(0, 4).map((s) => s.data[i])) }]
            };
        case 'Waterfall': {
            const values = first.data.map((v) => v ?? 0);
            let running = 0;
            const bases = values.map((v) => {
                const base = running;
                running += v;
                return base;
            });
            return {
                tooltip: { trigger: 'axis' },
                ...axisBase,
                series: [
                    { type: 'bar', stack: 'total', itemStyle: { color: 'transparent' }, data: bases },
                    { type: 'bar', stack: 'total', name: first.name, data: values, itemStyle: { color: colorAt(0) } }
                ]
            };
        }
        case 'Funnel':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'funnel', left: '10%', width: '80%', data: categories.map((name, i) => ({ name, value: first.data[i] })), itemStyle: { color: colorAt(0) } }] };
        case 'Gauge':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'gauge', progress: { show: true }, axisLine: { lineStyle: { width: 12 } }, data: [{ value: first.data[0], name: categories[0] || first.name }], itemStyle: { color: colorAt(0) } }] };
        case 'Heatmap': {
            if (extracted.dimKeys.length >= 2) {
                const xValues = [...new Set(extracted.dimValues(0))];
                const yValues = [...new Set(extracted.dimValues(1))];
                const points = extracted.rows.map((row, i) => [xValues.indexOf(String(row[extracted.dimKeys[0]] ?? '')), yValues.indexOf(String(row[extracted.dimKeys[1]] ?? '')), first.data[i]]);
                return {
                    tooltip: { position: 'top' },
                    grid: { top: 8, bottom: 8, left: 8, right: 8 },
                    xAxis: { type: 'category', data: xValues, show: xValues.length > 4 },
                    yAxis: { type: 'category', data: yValues, show: false },
                    visualMap: { min: 0, max: Math.max(...first.data.map((v) => v ?? 0), 1), calculable: false, orient: 'horizontal', left: 'center', top: 0 },
                    series: [{ type: 'heatmap', data: points }]
                };
            }
            return {
                tooltip: { position: 'top' },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                xAxis: { type: 'category', data: categories, show: categories.length > 4 },
                yAxis: { type: 'category', data: [first.name], show: false },
                visualMap: { min: 0, max: Math.max(...first.data.map((v) => v ?? 0), 1), calculable: false, orient: 'horizontal', left: 'center', top: 0 },
                series: [{ type: 'heatmap', data: categories.map((_, i) => [i, 0, first.data[i]]) }]
            };
        }
        case 'Treemap':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'treemap', data: categories.map((name, i) => ({ name, value: first.data[i] })) }] };
        case 'Sunburst':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'sunburst', data: categories.map((name, i) => ({ name, value: first.data[i] })), radius: ['20%', '80%'] }] };
        case 'Sankey': {
            const nodes = [...new Set(extracted.dimValues(0))];
            const links = [];
            if (extracted.dimKeys.length >= 2) {
                const targets = [...new Set(extracted.dimValues(1))];
                const totals = new Map();
                extracted.rows.forEach((row, i) => {
                    const source = String(row[extracted.dimKeys[0]] ?? '');
                    const target = String(row[extracted.dimKeys[1]] ?? '');
                    const key = `${source}\u0000${target}`;
                    totals.set(key, (totals.get(key) || 0) + (first.data[i] ?? 0));
                });
                totals.forEach((value, key) => {
                    const [source, target] = key.split('\u0000');
                    links.push({ source, target, value });
                });
                targets.forEach((name) => {
                    if (!nodes.includes(name)) nodes.push(name);
                });
            } else {
                categories.slice(0, -1).forEach((name, i) => links.push({ source: name, target: categories[i + 1], value: first.data[i] ?? 0 }));
            }
            return { tooltip: { trigger: 'item' }, series: [{ type: 'sankey', left: '5%', right: '5%', top: '10%', bottom: '10%', data: nodes.map((name) => ({ name })), links }] };
        }
        case 'Parallel':
            return {
                tooltip: { trigger: 'item' },
                parallelAxis: series.map((s, i) => ({ dim: i, name: s.name })),
                parallel: { left: '8%', right: '8%', top: '10%', bottom: '10%' },
                series: [{ type: 'parallel', data: extracted.rows.map((_, i) => series.map((s) => s.data[i])) }]
            };
        case 'WordCloud':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'wordCloud', shape: 'circle', gridSize: 8, sizeRange: [12, 40], data: categories.map((name, i) => ({ name, value: first.data[i] })) }] };
        case 'Calendar': {
            const dates = extracted.dimValues(0).map((value) => new Date(value));
            if (dates.some((date) => Number.isNaN(date.getTime()))) return null;
            const years = dates.map((date) => date.getFullYear());
            return {
                tooltip: { trigger: 'item' },
                calendar: { range: [Math.min(...years), Math.max(...years)], cellSize: ['auto', 14] },
                visualMap: { min: 0, max: Math.max(...first.data.map((v) => v ?? 0), 1), calculable: false, orient: 'horizontal', left: 'center', top: 0 },
                series: [{ type: 'heatmap', coordinateSystem: 'calendar', data: dates.map((date, i) => [date, first.data[i]]) }]
            };
        }
        case 'Map': {
            const names = extracted.dimValues(0);
            return {
                tooltip: { trigger: 'item' },
                series: [{ type: 'map', map: 'china', roam: true, data: names.map((name, i) => ({ name, value: first.data[i] })), label: { show: false }, emphasis: { label: { show: true } } }]
            };
        }
        case 'GeoMap':
        case 'GeoHeat': {
            const names = extracted.dimValues(0);
            const values = first.data;
            return {
                tooltip: { trigger: 'item' },
                visualMap: type === 'GeoHeat'
                    ? { min: 0, max: Math.max(...values.map((v) => v ?? 0), 1), left: 0, bottom: 0, inRange: { color: ['#f7f7f7', '#f4a582', '#d6604d', '#b2182b'] } }
                    : undefined,
                series: [{ type: 'map', map: 'china', roam: true, data: names.map((name, i) => ({ name, value: values[i] })), label: { show: type === 'GeoHeat', color: '#333' }, emphasis: { label: { show: true, fontWeight: 'bold' } } }]
            };
        }
        default:
            return {
                tooltip: { trigger: 'axis' },
                ...axisBase,
                series: series.map((s, i) => ({ type: 'bar', name: s.name, data: s.data, itemStyle: { color: colorAt(i) } }))
            };
    }
}
