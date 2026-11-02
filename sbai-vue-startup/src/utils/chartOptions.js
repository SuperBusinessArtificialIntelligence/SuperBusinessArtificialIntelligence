import 'echarts';
import 'echarts-wordcloud';
import { t } from '@/i18n';
import chinaGeo from '@/assets/map/china.json';
import { registerMap } from 'echarts';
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

export const typeNameMap = { bar: 'Bar', line: 'Line', pie: 'Pie', scatter: 'Scatter', area: 'Area', radar: 'Radar', funnel: 'Funnel', gauge: 'Gauge', kpi: 'KPI', table: 'Table', heatmap: 'Heatmap', treemap: 'Treemap' };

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

function mockSeries(w, count) {
    const color = w.color || '#6366f1';
    const dims = w.dimensions?.length ? w.dimensions : ['A', 'B', 'C', 'D'];
    const metrics = w.metrics?.length ? w.metrics : ['Value'];
    const rows = w.data?.rows;
    if (Array.isArray(rows) && rows.length && typeof rows[0] === 'object' && rows[0] !== null) {
        const objs = rows.filter((r) => r && typeof r === 'object');
        const catField = dims[0];
        const metField = metrics[0];
        return { color, dims: objs.map((r) => String(r[catField] ?? r.name ?? r.label ?? '')), metrics, data: objs.map((r) => Number(r[metField] ?? 0)), isReal: true };
    }
    const data = rows || Array.from({ length: count || dims.length }, (_, i) => (i + 1) * 7 + ((i * 3) % 11));
    return { color, dims, metrics, data, isReal: false };
}

export function buildChartOption(type, w, data) {
    const cfg = mockSeries({ ...w, data }, data && data.rows ? data.rows.length : 0);
    const { color, dims, metrics, data: values } = cfg;
    const base = { tooltip: { trigger: 'axis' } };
    const axisBase = { xAxis: { type: 'category', data: dims, show: dims.length > 4 }, yAxis: { type: 'value', show: false }, grid: { top: 8, bottom: 8, left: 8, right: 8 } };
    switch (type) {
        case 'Bar':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'bar', name: m, data: values, itemStyle: { color } })) };
        case 'Line':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'line', name: m, data: values, smooth: true, lineStyle: { color }, itemStyle: { color } })) };
        case 'Area':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'line', name: m, data: values, smooth: true, areaStyle: { color, opacity: 0.3 }, lineStyle: { color }, itemStyle: { color } })) };
        case 'DualAxis':
            return {
                ...base,
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: [
                    { type: 'value', show: false },
                    { type: 'value', show: false }
                ],
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: metrics.map((m, i) => ({ type: i % 2 === 0 ? 'bar' : 'line', name: m, yAxisIndex: i % 2, data: values, itemStyle: { color: i % 2 ? '#f59e0b' : color } }))
            };
        case 'Pie':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'pie', radius: ['30%', '70%'], center: ['50%', '50%'], data: dims.map((d, i) => ({ name: d, value: values[i] })), itemStyle: { color } }] };
        case 'Scatter':
            return {
                tooltip: { trigger: 'item' },
                xAxis: { type: 'value', show: false },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: metrics.map((m) => ({ type: 'scatter', name: m, data: values.map((v, i) => [i + 1, v]), symbolSize: 8, itemStyle: { color } }))
            };
        case 'EffectScatter':
            return {
                tooltip: { trigger: 'item' },
                xAxis: { type: 'value', show: false },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: metrics.map((m) => ({ type: 'effectScatter', name: m, data: values.map((v, i) => [i + 1, v]), symbolSize: 10, rippleEffect: { brushType: 'stroke' }, itemStyle: { color } }))
            };
        case 'Radar':
            return {
                tooltip: { trigger: 'item' },
                radar: { indicator: dims.map((d) => ({ name: d })), radius: '60%' },
                series: metrics.map((m) => ({ type: 'radar', name: m, data: [{ value: values }], areaStyle: { color, opacity: 0.2 }, lineStyle: { color }, itemStyle: { color } }))
            };
        case 'Boxplot':
            return {
                ...base,
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: [{ type: 'boxplot', name: 'Boxplot', data: dims.map((_, i) => [values[i] * 0.5, values[i] * 0.8, values[i], values[i] * 1.2, values[i] * 1.5]), itemStyle: { color } }]
            };
        case 'Candlestick':
            return {
                tooltip: { trigger: 'axis' },
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: { type: 'value', show: false },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                series: [{ type: 'candlestick', name: 'Candlestick', data: dims.map((_, i) => [values[i], values[i] * 1.1, values[i] * 0.9, values[i] * 1.2]) }]
            };
        case 'Waterfall':
            return {
                ...base,
                ...axisBase,
                series: [
                    { type: 'bar', stack: 'total', itemStyle: { color: 'transparent' }, data: dims.map(() => values.reduce((a, b) => a + b, 0)) },
                    { type: 'bar', stack: 'total', data: values, itemStyle: { color } }
                ]
            };
        case 'Funnel':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'funnel', left: '10%', width: '80%', data: dims.map((d, i) => ({ name: d, value: values[i] })), itemStyle: { color } }] };
        case 'Gauge':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'gauge', progress: { show: true }, axisLine: { lineStyle: { width: 12 } }, data: [{ value: values[0], name: dims[0] }], itemStyle: { color } }] };
        case 'Heatmap':
            return {
                tooltip: { position: 'top' },
                grid: { top: 8, bottom: 8, left: 8, right: 8 },
                xAxis: { type: 'category', data: dims, show: dims.length > 4 },
                yAxis: { type: 'category', data: metrics, show: false },
                visualMap: { min: 0, max: Math.max(...values, 1), calculable: false, orient: 'horizontal', left: 'center', top: 0 },
                series: [{ type: 'heatmap', data: dims.map((_, i) => [i, 0, values[i]]), itemStyle: { color } }]
            };
        case 'Treemap':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'treemap', data: dims.map((d, i) => ({ name: d, value: values[i] })) }] };
        case 'Sunburst':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'sunburst', data: dims.map((d, i) => ({ name: d, value: values[i] })), radius: ['20%', '80%'] }] };
        case 'Sankey':
            return {
                tooltip: { trigger: 'item' },
                series: [
                    {
                        type: 'sankey',
                        left: '5%',
                        right: '5%',
                        top: '10%',
                        bottom: '10%',
                        data: dims.map((d) => ({ name: d })),
                        links: dims.slice(0, -1).map((d, i) => ({ source: d, target: dims[i + 1], value: values[i] }))
                    }
                ]
            };
        case 'Parallel':
            return {
                tooltip: { trigger: 'item' },
                parallelAxis: dims.map((d, i) => ({ dim: i, name: d })),
                parallel: { left: '8%', right: '8%', top: '10%', bottom: '10%' },
                series: [{ type: 'parallel', data: [values, values.map((v) => v * 0.7 + 3)] }]
            };
        case 'WordCloud':
            return { tooltip: { trigger: 'item' }, series: [{ type: 'wordCloud', shape: 'circle', gridSize: 8, sizeRange: [12, 40], data: dims.map((d, i) => ({ name: d, value: values[i] })) }] };
        case 'Calendar':
            return {
                tooltip: { trigger: 'item' },
                calendar: { range: 2026, cellSize: ['auto', 14] },
                visualMap: { min: 0, max: Math.max(...values, 1), calculable: false, orient: 'horizontal', left: 'center', top: 0 },
                series: [{ type: 'heatmap', coordinateSystem: 'calendar', data: dims.map((_, i) => [new Date(2026, i % 12, (i % 27) + 1), values[i]]) }]
            };
        case 'Map':
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'bar', name: m, data: values, itemStyle: { color } })) };
        case 'GeoMap': {
            const rows = Array.isArray(w) ? w : data && data.rows ? data.rows : [];
            const cats = rows.map((r) => (typeof r === 'string' ? r : r[0]));
            const vals = rows.map((r) => (typeof r === 'string' ? 1 : Number(r[1] ?? 1)));
            return {
                tooltip: { trigger: 'item' },
                series: [
                    {
                        type: 'map',
                        map: 'china',
                        roam: true,
                        data: cats.map((name, i) => ({ name, value: vals[i] })),
                        label: { show: false },
                        emphasis: { label: { show: true } }
                    }
                ]
            };
        }
        case 'GeoHeat': {
            const rows = Array.isArray(w) ? w : data && data.rows ? data.rows : [];
            const cats = rows.map((r) => (typeof r === 'string' ? r : r[0]));
            const vals = rows.map((r) => (typeof r === 'string' ? 1 : Number(r[1] ?? 1)));
            return {
                tooltip: { trigger: 'item' },
                visualMap: { min: 0, max: Math.max(...vals, 1), left: 0, bottom: 0, inRange: { color: ['#f7f7f7', '#f4a582', '#d6604d', '#b2182b'] } },
                series: [
                    {
                        type: 'map',
                        map: 'china',
                        roam: true,
                        data: cats.map((name, i) => ({ name, value: vals[i] })),
                        label: { show: true, color: '#333' },
                        emphasis: { label: { show: true, fontWeight: 'bold' } }
                    }
                ]
            };
        }
        case 'KPI':
        case 'Table':
            return null;
        default:
            return { ...base, ...axisBase, series: metrics.map((m) => ({ type: 'bar', name: m, data: values, itemStyle: { color } })) };
    }
}
