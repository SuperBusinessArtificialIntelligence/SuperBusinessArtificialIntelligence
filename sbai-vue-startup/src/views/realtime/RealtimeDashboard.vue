<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue';
import * as echarts from 'echarts';
import Card from 'primevue/card';
import Button from 'primevue/button';
import Tag from 'primevue/tag';
import Select from 'primevue/select';
import Toast from 'primevue/toast';
import { useToast } from 'primevue/usetoast';

const toast = useToast();

const connected = ref(false);
const stompClient = ref(null);
const messages = ref([]);
const connectionStatus = ref('Disconnected');
const topic = ref('realtime');
const autoRefresh = ref(true);

const chartRef = ref(null);
let chartInstance = null;

const realtimeMetrics = ref({
    totalMessages: 0,
    messagesPerSecond: 0,
    lastUpdate: null
});

const timeSeriesData = ref([]);

const availableTopics = ref([
    { label: 'Realtime General', value: 'realtime' },
    { label: 'Data Updates', value: 'data-updates' },
    { label: 'System Alerts', value: 'system-alerts' },
    { label: 'ETL Status', value: 'etl-status' }
]);

let reconnectTimer = null;
let metricsTimer = null;

function resolveWsUrl() {
    const wsBase = import.meta.env.VITE_WS_BASE;
    if (wsBase) {
        return wsBase.replace(/\/+$/, '') + '/ws';
    }
    const protocol = window.location.protocol === 'https:' ? 'https:' : 'http:';
    return protocol + '//' + window.location.host + '/ws';
}

function connect() {
    const SockJSImpl = window.SockJS;
    const StompImpl = window.Stomp;
    if (!SockJSImpl || !StompImpl) {
        connected.value = false;
        connectionStatus.value = 'Unavailable';
        toast.add({
            severity: 'warn',
            summary: 'Realtime unavailable',
            detail: 'sockjs-client and @stomp/stompjs are not installed',
            life: 6000
        });
        return;
    }
    try {
        const socket = new SockJSImpl(resolveWsUrl());
        stompClient.value = StompImpl.over(socket);

        stompClient.value.connect(
            {},
            function () {
                connected.value = true;
                connectionStatus.value = 'Connected';
                toast.add({ severity: 'success', summary: 'Connected', detail: 'WebSocket connected', life: 3000 });

                stompClient.value.subscribe('/topic/' + topic.value, function (message) {
                    var payload = JSON.parse(message.body);
                    handleRealtimeMessage(payload);
                });

                stompClient.value.subscribe('/user/queue/realtime', function (message) {
                    var payload = JSON.parse(message.body);
                    handleRealtimeMessage(payload);
                });
            },
            function (error) {
                connected.value = false;
                connectionStatus.value = 'Disconnected';
                toast.add({ severity: 'error', summary: 'Connection Failed', detail: String(error), life: 5000 });
                scheduleReconnect();
            }
        );
    } catch (e) {
        toast.add({ severity: 'error', summary: 'Error', detail: String(e), life: 5000 });
    }
}

function scheduleReconnect() {
    if (reconnectTimer) clearTimeout(reconnectTimer);
    reconnectTimer = setTimeout(function () {
        if (!connected.value) connect();
    }, 5000);
}

function disconnect() {
    if (stompClient.value) {
        stompClient.value.disconnect();
        connected.value = false;
        connectionStatus.value = 'Disconnected';
    }
    if (reconnectTimer) clearTimeout(reconnectTimer);
}

function handleRealtimeMessage(payload) {
    messages.value.unshift({
        id: Date.now(),
        type: payload.type || 'update',
        data: payload,
        time: new Date().toLocaleTimeString()
    });

    if (messages.value.length > 100) {
        messages.value = messages.value.slice(0, 100);
    }

    realtimeMetrics.value.totalMessages++;
    realtimeMetrics.value.lastUpdate = new Date().toLocaleTimeString();

    var now = Date.now();
    timeSeriesData.value.push({ time: now, value: 1 });
    timeSeriesData.value = timeSeriesData.value.filter(function (d) {
        return now - d.time < 60000;
    });
    realtimeMetrics.value.messagesPerSecond = timeSeriesData.value.length;

    updateChart();
}

function initChart() {
    nextTick(function () {
        if (chartRef.value) {
            chartInstance = echarts.init(chartRef.value);
            chartInstance.setOption({
                title: { text: 'Messages (1min)', textStyle: { fontSize: 14, color: '#e2e8f0' } },
                backgroundColor: 'transparent',
                grid: { top: 40, right: 20, bottom: 30, left: 50 },
                xAxis: { type: 'time', axisLine: { lineStyle: { color: '#475569' } }, axisLabel: { color: '#94a3b8' } },
                yAxis: { type: 'value', axisLine: { lineStyle: { color: '#475569' } }, axisLabel: { color: '#94a3b8' }, splitLine: { lineStyle: { color: '#334155' } } },
                series: [{ type: 'line', smooth: true, areaStyle: { opacity: 0.3 }, lineStyle: { color: '#3b82f6' }, itemStyle: { color: '#3b82f6' }, data: [] }]
            });

            window.addEventListener('resize', onChartResize);
        }
    });
}

function updateChart() {
    if (!chartInstance) return;
    var chartData = timeSeriesData.value.map(function (d) {
        return [new Date(d.time), d.value];
    });
    chartInstance.setOption({ series: [{ data: chartData }] });
}

function onChartResize() {
    if (chartInstance) chartInstance.resize();
}

function getSeverity(type) {
    var map = { update: 'info', alert: 'warn', error: 'danger', etl: 'success' };
    return map[type] || 'secondary';
}

onMounted(function () {
    connect();
    initChart();
    metricsTimer = setInterval(function () {
        if (autoRefresh.value) updateChart();
    }, 1000);
});

onUnmounted(function () {
    disconnect();
    if (metricsTimer) clearInterval(metricsTimer);
    window.removeEventListener('resize', onChartResize);
    if (chartInstance) chartInstance.dispose();
});
</script>

<template>
    <Toast />
    <div class="min-h-screen bg-slate-900 p-4">
        <div class="flex items-center justify-between mb-6">
            <h1 class="text-2xl font-bold text-white">Realtime Dashboard</h1>
            <div class="flex items-center gap-3">
                <Tag :value="connectionStatus" :severity="connected ? 'success' : 'danger'" />
                <Select v-model="topic" :options="availableTopics" optionLabel="label" optionValue="value" class="w-48" />
                <Button v-if="!connected" label="Connect" icon="pi pi-link" @click="connect" />
                <Button v-else label="Disconnect" icon="pi pi-times" severity="secondary" @click="disconnect" />
            </div>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-6">
            <Card class="bg-slate-800 border-slate-700">
                <template #title><span class="text-sm text-slate-400">Total Messages</span></template>
                <template #content
                    ><span class="text-3xl font-bold text-blue-400">{{ realtimeMetrics.totalMessages }}</span></template
                >
            </Card>
            <Card class="bg-slate-800 border-slate-700">
                <template #title><span class="text-sm text-slate-400">Msg/Sec (1min)</span></template>
                <template #content
                    ><span class="text-3xl font-bold text-green-400">{{ realtimeMetrics.messagesPerSecond }}</span></template
                >
            </Card>
            <Card class="bg-slate-800 border-slate-700">
                <template #title><span class="text-sm text-slate-400">Status</span></template>
                <template #content
                    ><span class="text-3xl font-bold" :class="connected ? 'text-green-400' : 'text-red-400'">{{ connected ? 'LIVE' : 'OFF' }}</span></template
                >
            </Card>
            <Card class="bg-slate-800 border-slate-700">
                <template #title><span class="text-sm text-slate-400">Last Update</span></template>
                <template #content
                    ><span class="text-2xl font-bold text-slate-200">{{ realtimeMetrics.lastUpdate || '-' }}</span></template
                >
            </Card>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-2 gap-4 mb-6">
            <Card class="bg-slate-800 border-slate-700">
                <template #title><span class="text-white">Message Trend</span></template>
                <template #content>
                    <div ref="chartRef" style="width: 100%; height: 300px"></div>
                </template>
            </Card>

            <Card class="bg-slate-800 border-slate-700">
                <template #title><span class="text-white">Live Messages</span></template>
                <template #content>
                    <div class="overflow-y-auto" style="max-height: 300px">
                        <div v-for="msg in messages" :key="msg.id" class="flex items-center gap-3 p-2 border-b border-slate-700">
                            <Tag :value="msg.type" :severity="getSeverity(msg.type)" class="text-xs" />
                            <span class="text-slate-300 text-sm flex-1 truncate">{{ JSON.stringify(msg.data) }}</span>
                            <span class="text-slate-500 text-xs whitespace-nowrap">{{ msg.time }}</span>
                        </div>
                        <div v-if="messages.length === 0" class="text-center text-slate-500 py-8">Waiting for messages...</div>
                    </div>
                </template>
            </Card>
        </div>

        <Card class="bg-slate-800 border-slate-700">
            <template #title><span class="text-white">Subscription Management</span></template>
            <template #content>
                <div class="text-slate-400 text-center py-4">
                    Manage subscriptions via the REST API:
                    <br />
                    <code class="text-blue-400">POST /api/v1/realtime/subscribe</code> |
                    <code class="text-blue-400">GET /api/v1/realtime/subscriptions</code>
                </div>
            </template>
        </Card>
    </div>
</template>
