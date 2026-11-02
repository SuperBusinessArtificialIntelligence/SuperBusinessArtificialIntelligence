<script setup>
import { useLayout } from '@/layout/composables/layout';
import { ref, watch } from 'vue';

const { getPrimary, isDarkTheme } = useLayout();

const selectedVisitorYear = ref(null);
const visitorChart = ref(null);
const visitorChartOptions = ref(null);
const visitorYear = ref([
    { name: '2025', code: '0' },
    { name: '2024', code: '1' }
]);
const growth = ref('$620,076');
const avgCustomer = ref('$1,120');

function changeVisitorChart(event) {
    const dataSet1 = [
        [630, 630, 695, 695, 695, 760, 760, 760, 840, 840, 840, 840],
        [600, 671, 660, 665, 700, 610, 810, 790, 710, 860, 810, 780]
    ];
    const dataSet2 = [
        [580, 580, 620, 620, 620, 680, 680, 680, 730, 730, 730, 730],
        [550, 592, 600, 605, 630, 649, 660, 690, 710, 720, 730, 780]
    ];
    if (event.value.code === '1') {
        visitorChart.value.datasets[0].data = dataSet2[parseInt('0')];
        visitorChart.value.datasets[1].data = dataSet2[parseInt('1')];
    } else {
        visitorChart.value.datasets[0].data = dataSet1[parseInt('0')];
        visitorChart.value.datasets[1].data = dataSet1[parseInt('1')];
    }
}

function initChart() {
    const documentStyle = getComputedStyle(document.documentElement);
    const textColor = documentStyle.getPropertyValue('--text-color');

    visitorChart.value = {
        labels: ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'July', 'Aug', 'Sept', 'Oct', 'Nov', 'Dec'],
        datasets: [
            {
                label: 'Plan',
                data: [630, 630, 695, 695, 695, 760, 760, 760, 840, 840, 840, 840],
                borderColor: ['#FC6161'],
                pointBorderColor: 'transparent',
                pointBackgroundColor: 'transparent',
                type: 'line',
                fill: false,
                barPercentage: 0.5,
                stepped: true
            },
            {
                label: 'Growth actual',
                data: [600, 671, 660, 665, 700, 610, 810, 790, 710, 860, 810, 780],
                backgroundColor: documentStyle.getPropertyValue('--primary-color'),
                fill: true,
                barPercentage: 0.5
            }
        ]
    };

    visitorChartOptions.value = {
        plugins: {
            legend: {
                position: 'top',
                align: 'end',
                labels: {
                    color: textColor
                }
            }
        },
        responsive: true,
        maintainAspectRatio: false,
        hover: {
            mode: 'index'
        },
        scales: {
            y: {
                ticks: {
                    color: textColor
                },
                min: 500,
                max: 900,
                grid: {
                    display: false
                }
            },
            x: {
                ticks: {
                    color: textColor
                },
                barPercentage: 0.5,
                grid: {
                    display: false
                }
            }
        }
    };

    selectedVisitorYear.value = visitorYear.value[0];
}

watch(
    [getPrimary, isDarkTheme],
    () => {
        initChart();
    },
    { immediate: true }
);
</script>

<template>
    <div class="card widget-visitor-graph">
        <div class="card-header leading-loose">
            <span>Unique Visitor Graph</span>
            <Select :options="visitorYear" v-model="selectedVisitorYear" optionLabel="name" @change="changeVisitorChart($event)"></Select>
        </div>

        <div class="graph-content grid grid-cols-12 gap-4 mt-6">
            <div class="col-span-12 md:col-span-6">
                <div class="text-3xl font-semibold">{{ growth }}</div>
                <div class="font-semibold my-4">MRR GROWTH</div>
                <p class="text-surface-500 dark:text-surface-400">Measure how fast you’re growing mothly recurring revenue. <a href="#" class="text-primary hover:text-primary-400 duration-200">Learn more</a></p>
            </div>
            <div class="col-span-12 md:col-span-6">
                <div class="text-3xl font-semibold">{{ avgCustomer }}</div>
                <div class="font-semibold my-4">AVG. MRR/CUSTOMER</div>
                <p class="text-surface-500 dark:text-surface-400">The revenue generated per account on a monthly or yearly basis. <a href="#" class="text-primary hover:text-primary-400 duration-200">Learn more</a></p>
            </div>
        </div>

        <div class="graph">
            <div class="text-xl font-semibold mt-6">Revenue</div>

            <Chart ref="visitor" type="bar" :height="380" :data="visitorChart" :options="visitorChartOptions" id="visitor-chart"></Chart>
        </div>
    </div>
</template>
