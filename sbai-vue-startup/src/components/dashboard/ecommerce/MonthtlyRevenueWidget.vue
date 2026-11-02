<script setup>
import { useLayout } from '@/layout/composables/layout';
import { ref, watch } from 'vue';

const { isDarkTheme } = useLayout();

const selectedRevenueMonth = ref(null);
const revenueChartOptions = ref(null);

const revenueMonth = ref([
    { name: 'January - July 2025', code: '0' },
    { name: 'August - December 2025', code: '1' }
]);

const revenueChart = ref({
    labels: ['January', 'February', 'March', 'April', 'May', 'June', 'July'],
    datasets: [
        {
            label: 'Sales',
            data: [37, 34, 21, 27, 10, 18, 15],
            borderColor: '#EEE500',
            pointBackgroundColor: '#EEE500',
            backgroundColor: 'rgba(238, 229, 0, 0.05)',
            fill: true,
            tension: 0.4
        },
        {
            label: 'Revenue',
            data: [31, 27, 30, 37, 23, 29, 20],
            borderColor: '#00D0DE',
            pointBackgroundColor: '#00D0DE',
            backgroundColor: 'rgba(0, 208, 222, 0.05)',
            fill: true,
            tension: 0.4
        },
        {
            label: 'Expenses',
            data: [21, 7, 13, 3, 19, 11, 6],
            borderColor: '#FC6161',
            pointBackgroundColor: '#FC6161',
            backgroundColor: 'rgba(253, 72, 74, 0.05)',
            fill: true,
            tension: 0.4
        },
        {
            label: 'Customer',
            data: [47, 31, 35, 20, 46, 39, 25],
            borderColor: '#0F8BFD',
            pointBackgroundColor: '#0F8BFD',
            backgroundColor: 'rgba(15, 139, 253, 0.05)',
            fill: true,
            tension: 0.4
        }
    ]
});

function initChart() {
    const documentStyle = getComputedStyle(document.documentElement);
    const textColor = documentStyle.getPropertyValue('--text-color');

    revenueChartOptions.value = {
        maintainAspectRatio: false,
        plugins: {
            legend: {
                labels: {
                    color: textColor
                }
            }
        },
        responsive: true,
        hover: {
            mode: 'index'
        },
        scales: {
            x: {
                ticks: {
                    color: textColor
                }
            },
            y: {
                ticks: {
                    color: textColor,
                    min: 0,
                    max: 60,
                    stepSize: 5
                }
            }
        }
    };

    selectedRevenueMonth.value = revenueMonth.value[0];
}

function changeRevenueChart(event) {
    const dataSet1 = [
        [37, 34, 21, 27, 10, 18, 15],
        [31, 27, 30, 37, 23, 29, 20],
        [21, 7, 13, 3, 19, 11, 6],
        [47, 31, 35, 20, 46, 39, 25]
    ];
    const dataSet2 = [
        [31, 27, 30, 37, 23, 29, 20],
        [47, 31, 35, 20, 46, 39, 25],
        [37, 34, 21, 27, 10, 18, 15],
        [21, 7, 13, 3, 19, 11, 6]
    ];
    if (event.value.code === '1') {
        revenueChart.value.datasets[0].data = dataSet2[parseInt('0')];
        revenueChart.value.datasets[1].data = dataSet2[parseInt('1')];
        revenueChart.value.datasets[2].data = dataSet2[parseInt('2')];
        revenueChart.value.datasets[3].data = dataSet2[parseInt('3')];
    } else {
        revenueChart.value.datasets[0].data = dataSet1[parseInt('0')];
        revenueChart.value.datasets[1].data = dataSet1[parseInt('1')];
        revenueChart.value.datasets[2].data = dataSet1[parseInt('2')];
        revenueChart.value.datasets[3].data = dataSet1[parseInt('3')];
    }
}
watch(
    [isDarkTheme],
    () => {
        initChart();
    },
    { immediate: true }
);
</script>

<template>
    <div class="card">
        <div class="card-header leading-loose">
            <span>Monthly Revenue</span>
            <Select :options="revenueMonth" v-model="selectedRevenueMonth" optionLabel="name" @change="changeRevenueChart($event)"></Select>
        </div>

        <div class="graph">
            <Chart type="line" :height="426" :data="revenueChart" :options="revenueChartOptions" id="revenue-chart"></Chart>
        </div>
    </div>
</template>
