<script setup>
import { ref, onMounted, onErrorCaptured } from 'vue';
import 'echarts';
import VChart from 'vue-echarts';
import { use } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import {
    BarChart,
    LineChart,
    PieChart,
    ScatterChart,
    RadarChart,
    TreeChart,
    TreemapChart,
    GraphChart,
    ChordChart,
    GaugeChart,
    FunnelChart,
    ParallelChart,
    SankeyChart,
    BoxplotChart,
    CandlestickChart,
    EffectScatterChart,
    HeatmapChart,
    PictorialBarChart,
    ThemeRiverChart,
    SunburstChart
} from 'echarts/charts';
import { GridComponent, PolarComponent, ToolboxComponent, TooltipComponent, LegendComponent, VisualMapComponent, CalendarComponent, SingleAxisComponent } from 'echarts/components';

use([
    CanvasRenderer,
    BarChart,
    LineChart,
    PieChart,
    ScatterChart,
    RadarChart,
    TreeChart,
    TreemapChart,
    GraphChart,
    ChordChart,
    GaugeChart,
    FunnelChart,
    ParallelChart,
    SankeyChart,
    BoxplotChart,
    CandlestickChart,
    EffectScatterChart,
    HeatmapChart,
    PictorialBarChart,
    ThemeRiverChart,
    SunburstChart,
    GridComponent,
    PolarComponent,
    ToolboxComponent,
    TooltipComponent,
    LegendComponent,
    VisualMapComponent,
    CalendarComponent,
    SingleAxisComponent
]);

onErrorCaptured((err) => {
    console.error('[EChartsDemo] Captured error:', err);
    return false;
});

const categories = [
    { name: 'All', icon: 'pi pi-th-large' },
    { name: 'Comparison', icon: 'pi pi-chart-bar' },
    { name: 'Distribution', icon: 'pi pi-chart-line' },
    { name: 'Trend', icon: 'pi pi-chart-line' },
    { name: 'Composition', icon: 'pi pi-chart-pie' },
    { name: 'Flow', icon: 'pi pi-arrow-right-arrow-left' },
    { name: 'Statistical', icon: 'pi pi-sliders-h' },
    { name: 'Hierarchy', icon: 'pi pi-sitemap' }
];

const activeCategory = ref('All');
const selectedChart = ref('Bar');
const chartOptions = ref({});

const chartDefinitions = {
    Bar: { category: 'Comparison', desc: 'Compare values across categories' },
    'Grouped Bar': { category: 'Comparison', desc: 'Multiple series grouped' },
    'Stacked Bar': { category: 'Comparison', desc: 'Part-to-whole across categories' },
    Line: { category: 'Time Series', desc: 'Trend over time' },
    Area: { category: 'Time Series', desc: 'Magnitude of change' },
    Pie: { category: 'Composition', desc: 'Proportion of categories' },
    Doughnut: { category: 'Composition', desc: 'Proportion with center hole' },
    Rose: { category: 'Composition', desc: 'Angular area comparison' },
    Scatter: { category: 'Distribution', desc: 'Correlation between variables' },
    Bubble: { category: 'Distribution', desc: '3 dimensions on 2D plane' },
    Radar: { category: 'Comparison', desc: 'Multi-dimensional' },
    Funnel: { category: 'Flow', desc: 'Progressive reduction' },
    Heatmap: { category: 'Distribution', desc: 'Matrix value intensity' },
    Candlestick: { category: 'Statistical', desc: 'K-line chart' },
    Boxplot: { category: 'Statistical', desc: 'Statistical distribution' },
    Treemap: { category: 'Hierarchy', desc: 'Hierarchical proportion' },
    Sankey: { category: 'Flow', desc: 'Energy/material flow' },
    Graph: { category: 'Flow', desc: 'Network relationships' },
    Calendar: { category: 'Time Series', desc: 'Calendar heatmap' },
    Pictorial: { category: 'Comparison', desc: 'Icon-based bars' },
    Waterfall: { category: 'Statistical', desc: 'Incremental waterfall' },
    Parallel: { category: 'Comparison', desc: 'Multi-dim parallel' },
    Gauge: { category: 'Statistical', desc: 'Dashboard meter' },
    Sunburst: { category: 'Hierarchy', desc: 'Radial hierarchy breakdown' },
    Tree: { category: 'Hierarchy', desc: 'Tree-structured hierarchy' },
    Chord: { category: 'Flow', desc: 'Circular flow relationships' },
    'Theme River': { category: 'Time Series', desc: 'Thematic river over time' },
    'Effect Scatter': { category: 'Distribution', desc: 'Scatter with ripple effect' },
    'Step Line': { category: 'Time Series', desc: 'Stepped trend lines' },
    'Radial Bar': { category: 'Comparison', desc: 'Polar coordinate bars' }
};

const filteredCharts = ref([]);

function filterByCategory() {
    if (activeCategory.value === 'All') {
        filteredCharts.value = Object.keys(chartDefinitions);
        return;
    }
    const targetCategory = activeCategory.value === 'Trend' ? 'Time Series' : activeCategory.value;
    filteredCharts.value = Object.entries(chartDefinitions)
        .filter(([, def]) => def.category === targetCategory)
        .map(([name]) => name);
}

function selectCategory(cat) {
    activeCategory.value = cat;
    filterByCategory();
    if (filteredCharts.value.length > 0) selectChart(filteredCharts.value[0]);
}

function selectChart(name) {
    selectedChart.value = name;
    chartOptions.value = buildOptions(name);
}

function buildOptions(type) {
    const base = { tooltip: {}, toolbox: { feature: { saveAsImage: {}, restore: {} } } };
    switch (type) {
        case 'Bar':
            return {
                ...base,
                tooltip: { trigger: 'axis' },
                xAxis: { type: 'category', data: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'] },
                yAxis: { type: 'value' },
                series: [{ type: 'bar', data: [120, 200, 150, 80, 70, 110, 130], itemStyle: { borderRadius: [4, 4, 0, 0] } }]
            };
        case 'Grouped Bar':
            return {
                ...base,
                tooltip: { trigger: 'axis' },
                legend: { data: ['2025', '2026'] },
                xAxis: { type: 'category', data: ['Q1', 'Q2', 'Q3', 'Q4'] },
                yAxis: { type: 'value' },
                series: [
                    { name: '2025', type: 'bar', data: [400, 300, 500, 450] },
                    { name: '2026', type: 'bar', data: [450, 380, 520, 480] }
                ]
            };
        case 'Stacked Bar':
            return {
                ...base,
                legend: { data: ['Direct', 'Indirect', 'Referral'] },
                xAxis: { type: 'category', data: ['Jan', 'Feb', 'Mar', 'Apr', 'May'] },
                yAxis: { type: 'value' },
                series: [
                    { name: 'Direct', type: 'bar', stack: 'total', data: [320, 302, 341, 374, 390] },
                    { name: 'Indirect', type: 'bar', stack: 'total', data: [120, 132, 101, 134, 90] },
                    { name: 'Referral', type: 'bar', stack: 'total', data: [220, 182, 191, 234, 290] }
                ]
            };
        case 'Line':
            return { ...base, xAxis: { type: 'category', data: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun'] }, yAxis: { type: 'value' }, series: [{ type: 'line', data: [150, 230, 224, 218, 270, 350], smooth: true, areaStyle: { opacity: 0.15 } }] };
        case 'Area':
            return {
                ...base,
                xAxis: { type: 'category', boundaryGap: false, data: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul'] },
                yAxis: { type: 'value' },
                series: [{ type: 'line', data: [820, 932, 901, 934, 1290, 1330, 1420], smooth: true, areaStyle: {} }]
            };
        case 'Pie':
            return {
                ...base,
                tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
                series: [
                    {
                        type: 'pie',
                        radius: '70%',
                        data: [
                            { value: 1048, name: 'Direct' },
                            { value: 735, name: 'Organic' },
                            { value: 580, name: 'Social' },
                            { value: 484, name: 'Referral' },
                            { value: 300, name: 'Email' }
                        ]
                    }
                ]
            };
        case 'Doughnut':
            return {
                ...base,
                tooltip: { trigger: 'item' },
                series: [
                    {
                        type: 'pie',
                        radius: ['40%', '70%'],
                        label: { show: false },
                        data: [
                            { value: 735, name: 'Direct' },
                            { value: 580, name: 'Organic' },
                            { value: 484, name: 'Social' },
                            { value: 300, name: 'Referral' }
                        ]
                    }
                ]
            };
        case 'Rose':
            return {
                ...base,
                series: [
                    {
                        type: 'pie',
                        roseType: 'area',
                        radius: ['20%', '80%'],
                        data: [
                            { value: 40, name: 'A' },
                            { value: 38, name: 'B' },
                            { value: 32, name: 'C' },
                            { value: 30, name: 'D' }
                        ]
                    }
                ]
            };
        case 'Scatter':
            return {
                ...base,
                xAxis: { type: 'value', name: 'Height' },
                yAxis: { type: 'value', name: 'Weight' },
                series: [
                    {
                        type: 'scatter',
                        data: [
                            [170, 68],
                            [165, 55],
                            [180, 78],
                            [175, 72],
                            [160, 62],
                            [185, 85],
                            [172, 70],
                            [168, 58],
                            [178, 76],
                            [182, 80]
                        ],
                        symbolSize: 10
                    }
                ]
            };
        case 'Bubble':
            return {
                ...base,
                xAxis: { type: 'value', name: 'GDP' },
                yAxis: { type: 'value', name: 'Life Exp' },
                series: [
                    {
                        type: 'scatter',
                        data: [
                            [5000, 72, 100],
                            [30000, 80, 200],
                            [15000, 76, 150],
                            [8000, 70, 80],
                            [40000, 82, 250]
                        ],
                        symbolSize: (v) => v[2] / 5
                    }
                ]
            };
        case 'Radar':
            return {
                ...base,
                radar: {
                    indicator: [
                        { name: 'Sales', max: 100 },
                        { name: 'Growth', max: 100 },
                        { name: 'Profit', max: 100 },
                        { name: 'Retention', max: 100 },
                        { name: 'Satisfaction', max: 100 }
                    ]
                },
                series: [
                    {
                        type: 'radar',
                        data: [
                            { value: [85, 70, 92, 78, 88], name: 'A' },
                            { value: [75, 88, 65, 92, 70], name: 'B' }
                        ]
                    }
                ]
            };
        case 'Funnel':
            return {
                ...base,
                series: [
                    {
                        type: 'funnel',
                        left: '10%',
                        right: '10%',
                        data: [
                            { value: 100, name: 'Visits' },
                            { value: 80, name: 'Interested' },
                            { value: 50, name: 'Evaluating' },
                            { value: 30, name: 'Negotiation' },
                            { value: 15, name: 'Closed' }
                        ]
                    }
                ]
            };
        case 'Heatmap':
            return {
                ...base,
                xAxis: { type: 'category', data: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri'] },
                yAxis: { type: 'category', data: ['AM', 'PM'] },
                visualMap: { min: 0, max: 100 },
                series: [
                    {
                        type: 'heatmap',
                        data: [
                            [0, 0, 80],
                            [0, 1, 45],
                            [1, 0, 92],
                            [1, 1, 60],
                            [2, 0, 75],
                            [2, 1, 50],
                            [3, 0, 88],
                            [3, 1, 70],
                            [4, 0, 95],
                            [4, 1, 85]
                        ]
                    }
                ]
            };
        case 'Candlestick':
            return {
                ...base,
                xAxis: { data: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri'] },
                yAxis: {},
                series: [
                    {
                        type: 'candlestick',
                        data: [
                            [20, 34, 15, 28],
                            [25, 38, 22, 32],
                            [18, 30, 16, 26],
                            [22, 36, 20, 30],
                            [28, 40, 24, 35]
                        ]
                    }
                ]
            };
        case 'Boxplot':
            return {
                ...base,
                xAxis: { type: 'category', data: ['A', 'B', 'C', 'D'] },
                series: [
                    {
                        type: 'boxplot',
                        data: [
                            [650, 780, 820, 890, 950],
                            [580, 690, 750, 810, 880],
                            [720, 790, 840, 910, 980],
                            [600, 720, 780, 840, 920]
                        ]
                    }
                ]
            };
        case 'Treemap':
            return {
                ...base,
                series: [
                    {
                        type: 'treemap',
                        data: [
                            {
                                name: 'Electronics',
                                value: 1200,
                                children: [
                                    { name: 'Phones', value: 500 },
                                    { name: 'Laptops', value: 400 }
                                ]
                            },
                            {
                                name: 'Clothing',
                                value: 800,
                                children: [
                                    { name: 'Men', value: 350 },
                                    { name: 'Women', value: 450 }
                                ]
                            }
                        ]
                    }
                ]
            };
        case 'Sankey':
            return {
                ...base,
                series: [
                    {
                        type: 'sankey',
                        data: [{ name: 'Raw' }, { name: 'Process' }, { name: 'Package' }, { name: 'Ship' }, { name: 'Waste' }],
                        links: [
                            { source: 'Raw', target: 'Process', value: 100 },
                            { source: 'Process', target: 'Package', value: 80 },
                            { source: 'Process', target: 'Waste', value: 20 },
                            { source: 'Package', target: 'Ship', value: 70 }
                        ]
                    }
                ]
            };
        case 'Graph':
            return {
                ...base,
                series: [
                    {
                        type: 'graph',
                        layout: 'force',
                        symbolSize: 50,
                        roam: true,
                        data: [{ name: 'A' }, { name: 'B' }, { name: 'C' }, { name: 'D' }, { name: 'E' }],
                        links: [
                            { source: 'A', target: 'B' },
                            { source: 'A', target: 'C' },
                            { source: 'B', target: 'D' },
                            { source: 'C', target: 'D' },
                            { source: 'D', target: 'E' }
                        ]
                    }
                ]
            };
        case 'Calendar':
            return {
                ...base,
                visualMap: { min: 0, max: 100, type: 'piecewise', orient: 'horizontal', left: 'center', top: 10 },
                calendar: { range: new Date().getFullYear() + '-07', cellSize: ['auto', 25] },
                series: [
                    {
                        type: 'heatmap',
                        coordinateSystem: 'calendar',
                        data: [
                            [new Date().getFullYear() + '-07-01', 85],
                            [new Date().getFullYear() + '-07-02', 72],
                            [new Date().getFullYear() + '-07-03', 90],
                            [new Date().getFullYear() + '-07-04', 65],
                            [new Date().getFullYear() + '-07-05', 78]
                        ]
                    }
                ]
            };
        case 'Pictorial':
            return {
                ...base,
                xAxis: { type: 'category', data: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri'] },
                yAxis: { type: 'value' },
                series: [{ type: 'pictorialBar', symbol: 'path://M0,10 L10,10 L5,0 Z', data: [40, 60, 30, 80, 55], symbolSize: [20, 20], symbolRepeat: true }]
            };
        case 'Waterfall':
            return { ...base, xAxis: { type: 'category', data: ['Start', 'Revenue', 'Cost', 'Tax', 'Profit'] }, yAxis: { type: 'value' }, series: [{ type: 'bar', stack: 'total', data: [100, { value: 120 }, { value: -40 }, { value: -15 }, 65] }] };
        case 'Parallel':
            return {
                ...base,
                parallelAxis: [
                    { dim: 0, name: 'Price' },
                    { dim: 1, name: 'Quality' },
                    { dim: 2, name: 'Service' },
                    { dim: 3, name: 'Speed' }
                ],
                series: [
                    {
                        type: 'parallel',
                        lineStyle: { width: 2 },
                        data: [
                            [85, 90, 78, 82],
                            [70, 85, 92, 75],
                            [60, 75, 80, 88],
                            [90, 80, 70, 85]
                        ]
                    }
                ]
            };
        case 'Gauge':
            return { ...base, series: [{ type: 'gauge', min: 0, max: 100, detail: { formatter: '{value}%' }, data: [{ value: 78, name: 'Progress' }] }] };
        case 'Sunburst':
            return {
                ...base,
                tooltip: { trigger: 'item', formatter: '{b}: {c}' },
                series: [
                    {
                        type: 'sunburst',
                        data: [
                            {
                                name: 'Sales',
                                children: [
                                    {
                                        name: 'Direct',
                                        value: 40,
                                        children: [
                                            { name: 'Online', value: 25 },
                                            { name: 'Store', value: 15 }
                                        ]
                                    },
                                    {
                                        name: 'Indirect',
                                        value: 35,
                                        children: [
                                            { name: 'Partner', value: 20 },
                                            { name: 'Reseller', value: 15 }
                                        ]
                                    },
                                    {
                                        name: 'Digital',
                                        value: 25,
                                        children: [
                                            { name: 'Social', value: 10 },
                                            { name: 'Email', value: 8 },
                                            { name: 'Search', value: 7 }
                                        ]
                                    }
                                ]
                            }
                        ],
                        radius: ['8%', '90%'],
                        label: { rotate: 'radial' }
                    }
                ]
            };
        case 'Tree':
            return {
                ...base,
                tooltip: { trigger: 'item', formatter: '{b}' },
                series: [
                    {
                        type: 'tree',
                        data: [
                            {
                                name: 'HQ',
                                children: [
                                    { name: 'Americas', children: [{ name: 'USA' }, { name: 'Canada' }, { name: 'Brazil' }] },
                                    { name: 'Europe', children: [{ name: 'UK' }, { name: 'Germany' }, { name: 'France' }] },
                                    { name: 'Asia', children: [{ name: 'China' }, { name: 'Japan' }, { name: 'India' }] }
                                ]
                            }
                        ],
                        top: '5%',
                        left: '10%',
                        bottom: '5%',
                        right: '20%',
                        symbolSize: 10,
                        label: { position: 'left', verticalAlign: 'middle', align: 'right', fontSize: 12 },
                        leaves: { label: { position: 'right', align: 'left' } },
                        expandAndCollapse: true,
                        initialTreeDepth: 2
                    }
                ]
            };
        case 'Chord':
            return {
                ...base,
                tooltip: { trigger: 'item', formatter: '{b}: {c}' },
                series: [
                    {
                        type: 'chord',
                        sort: 'ascending',
                        data: [{ name: 'Marketing' }, { name: 'Sales' }, { name: 'R&D' }, { name: 'Support' }, { name: 'Ops' }],
                        matrix: [
                            [0, 25, 10, 5, 8],
                            [25, 0, 15, 20, 12],
                            [10, 15, 0, 8, 6],
                            [5, 20, 8, 0, 18],
                            [8, 12, 6, 18, 0]
                        ],
                        ribbonType: true,
                        label: { fontSize: 12 }
                    }
                ]
            };
        case 'Theme River':
            return {
                ...base,
                singleAxis: { bottom: '5%', top: '15%' },
                series: [
                    {
                        type: 'themeRiver',
                        label: { show: true },
                        data: [
                            ['2025-Q1', 12, 'Revenue'],
                            ['2025-Q2', 18, 'Revenue'],
                            ['2025-Q3', 15, 'Revenue'],
                            ['2025-Q4', 22, 'Revenue'],
                            ['2025-Q1', 8, 'Cost'],
                            ['2025-Q2', 11, 'Cost'],
                            ['2025-Q3', 9, 'Cost'],
                            ['2025-Q4', 14, 'Cost'],
                            ['2025-Q1', 5, 'Profit'],
                            ['2025-Q2', 7, 'Profit'],
                            ['2025-Q3', 6, 'Profit'],
                            ['2025-Q4', 10, 'Profit']
                        ]
                    }
                ]
            };
        case 'Effect Scatter':
            return {
                ...base,
                xAxis: { type: 'value', name: 'X' },
                yAxis: { type: 'value', name: 'Y' },
                series: [
                    {
                        type: 'effectScatter',
                        data: [
                            [10, 25],
                            [30, 45],
                            [55, 30],
                            [70, 85],
                            [90, 50],
                            [40, 70],
                            [25, 60],
                            [80, 20]
                        ],
                        symbolSize: 18,
                        rippleEffect: { brushType: 'stroke', period: 3, scale: 3 }
                    }
                ]
            };
        case 'Step Line':
            return {
                ...base,
                tooltip: { trigger: 'axis' },
                legend: { data: ['Orders', 'Revenue'] },
                xAxis: { type: 'category', data: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'] },
                yAxis: { type: 'value' },
                series: [
                    { name: 'Orders', type: 'line', step: 'start', data: [120, 200, 150, 280, 190, 310, 260] },
                    { name: 'Revenue', type: 'line', step: 'end', data: [80, 140, 110, 200, 130, 240, 190] }
                ]
            };
        case 'Radial Bar':
            return {
                ...base,
                tooltip: { trigger: 'item' },
                polar: { radius: ['10%', '80%'] },
                angleAxis: { type: 'category', data: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug'], startAngle: 90 },
                radiusAxis: { type: 'value', max: 100 },
                series: [
                    {
                        type: 'bar',
                        data: [85, 72, 93, 68, 78, 88, 95, 82],
                        coordinateSystem: 'polar',
                        itemStyle: { borderRadius: [4, 4, 0, 0] }
                    }
                ]
            };
        default:
            return { xAxis: { data: ['A', 'B', 'C'] }, yAxis: {}, series: [{ type: 'bar', data: [1, 2, 3] }] };
    }
}

onMounted(() => {
    filterByCategory();
    if (filteredCharts.value.length > 0) selectChart(filteredCharts.value[0]);
});
</script>

<template>
    <div class="card p-6">
        <h1 class="text-2xl font-bold mb-2">ECharts Gallery</h1>
        <p class="text-muted-color mb-6">{{ Object.keys(chartDefinitions).length }} chart types powered by Apache ECharts</p>
        <div class="flex gap-4 mb-6 flex-wrap">
            <Button v-for="cat in categories" :key="cat.name" :label="cat.name" :icon="cat.icon" :class="activeCategory === cat.name ? 'p-button' : 'p-button-outlined'" @click="selectCategory(cat.name)" size="small" />
        </div>
        <div class="grid grid-cols-12 gap-6">
            <div class="col-span-12 lg:col-span-3">
                <div class="flex flex-col gap-2">
                    <div
                        v-for="name in filteredCharts"
                        :key="name"
                        class="p-3 border-round cursor-pointer transition-colors"
                        :class="selectedChart === name ? 'bg-primary text-primary-contrast' : 'surface-ground hover:surface-hover'"
                        @click="selectChart(name)"
                    >
                        <div class="font-medium text-sm">{{ name }}</div>
                        <div class="text-xs mt-1 opacity-75">{{ chartDefinitions[name].desc }}</div>
                    </div>
                </div>
            </div>
            <div class="col-span-12 lg:col-span-9">
                <div class="surface-ground border-round p-4" style="height: 480px">
                    <VChart :option="chartOptions" autoresize style="height: 100%; width: 100%" />
                </div>
            </div>
        </div>
    </div>
</template>
