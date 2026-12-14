<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import { list as listDashboards } from '@/api/dashboards';
import { list as listDatasources } from '@/api/datasources';
import { getHealth, getMonitorStats } from '@/api/audit';
import { listPipelines } from '@/api/etl';
import { typeConfig } from '@/config/datasource-types';
import { t, getLocale } from '@/i18n';

const router = useRouter();

const loading = ref(true);

const now = ref(new Date());
const greeting = computed(() => {
    const h = now.value.getHours();
    if (h < 12) return t('dashboard.goodMorning');
    if (h < 18) return t('dashboard.goodAfternoon');
    return t('dashboard.goodEvening');
});
const localeMap = { zh: 'zh-CN', en: 'en-US', ko: 'ko-KR', ja: 'ja-JP', 'zh-TW': 'zh-TW' };
const currentLocale = computed(() => localeMap[getLocale()] || 'zh-CN');
const timeStr = computed(() => now.value.toLocaleTimeString(currentLocale.value, { hour: '2-digit', minute: '2-digit', second: '2-digit' }));
const dateStr = computed(() => now.value.toLocaleDateString(currentLocale.value, { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' }));

const weekDays = () => [t('dashboard.mon'), t('dashboard.tue'), t('dashboard.wed'), t('dashboard.thu'), t('dashboard.fri'), t('dashboard.sat'), t('dashboard.sun')];

let timer;
const kpiCards = ref([]);

const connectionPieData = ref({
    labels: [t('dashboard.connected'), t('dashboard.disconnected'), t('dashboard.error'), t('dashboard.pending')],
    datasets: [{ data: [0, 0, 0, 0], backgroundColor: ['#22c55e', '#ef4444', '#f59e0b', '#94a3b8'], borderWidth: 0 }]
});
const connectionPieOptions = ref({
    plugins: { legend: { position: 'bottom', labels: { usePointStyle: true, padding: 16 } } },
    responsive: true,
    maintainAspectRatio: false
});

const aiTrendData = ref({
    labels: weekDays(),
    datasets: [
        {
            label: t('dashboard.chats'),
            data: [0, 0, 0, 0, 0, 0, 0],
            fill: true,
            borderColor: '#06b6d4',
            backgroundColor: 'rgba(6, 182, 212, 0.1)',
            tension: 0.4,
            pointBackgroundColor: '#06b6d4'
        }
    ]
});
const aiTrendOptions = ref({
    plugins: { legend: { display: false } },
    responsive: true,
    maintainAspectRatio: false,
    scales: { y: { beginAtZero: true, grid: { color: 'rgba(0,0,0,0.05)' } }, x: { grid: { display: false } } }
});

const etlTasks = ref([]);

const systemHealthItems = ref([]);

const recentAccess = ref([]);

const favorites = ref([]);

const commonSources = ref([]);

const gaugeValue = computed(() => {
    const items = systemHealthItems.value;
    if (!items.length) return 0;
    const avg = items.reduce((s, i) => s + (i.value / i.max) * 100, 0) / items.length;
    return Math.round(avg);
});

function gaugeColor(val) {
    if (val >= 80) return '#ef4444';
    if (val >= 60) return '#f59e0b';
    return '#22c55e';
}

onMounted(() => {
    timer = setInterval(() => {
        now.value = new Date();
    }, 1000);
    loadDashboard();
});

onUnmounted(() => {
    clearInterval(timer);
});

async function loadDashboard() {
    try {
        const [dsRes, dashRes, healthRes, statsRes, pipeRes] = await Promise.all([listDatasources(), listDashboards(), getHealth(), getMonitorStats(), listPipelines()]);

        // request.js 响应拦截器已返回 body（{code, message, data}），这里只需再取一层 data
        const dsList = dsRes.data || [];
        const dashList = dashRes.data || [];
        const health = healthRes.data || {};
        const healthComponents = health.components || {};
        const stats = statsRes.data || {};
        const pipeList = pipeRes.data || [];

        kpiCards.value = [
            { label: t('dashboard.kpiDataSources'), value: String(dsList.length), change: '+12%', icon: 'pi pi-database', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10', trend: 'up' },
            { label: t('dashboard.kpiDashboards'), value: String(dashList.length), change: '+8%', icon: 'pi pi-th-large', color: 'text-purple-500', bg: 'bg-purple-50 dark:bg-purple-500/10', trend: 'up' },
            { label: t('dashboard.kpiAiChats'), value: String(stats.aiChats || stats.ai_chats || 0), change: '+45%', icon: 'pi pi-comments', color: 'text-cyan-500', bg: 'bg-cyan-50 dark:bg-cyan-500/10', trend: 'up' },
            { label: t('dashboard.kpiReports'), value: String(stats.reports || 0), change: '+15%', icon: 'pi pi-file', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10', trend: 'up' }
        ];

        // 后端 healthStatus：1-正常，0-异常
        const connected = dsList.filter((d) => d.healthStatus === 1).length;
        const disconnected = 0;
        const errorCount = dsList.filter((d) => d.healthStatus !== 1).length;
        const pending = 0;
        connectionPieData.value = {
            labels: [t('dashboard.connected'), t('dashboard.disconnected'), t('dashboard.error'), t('dashboard.pending')],
            datasets: [{ data: [connected, disconnected, errorCount, pending], backgroundColor: ['#22c55e', '#ef4444', '#f59e0b', '#94a3b8'], borderWidth: 0 }]
        };

        // 后端 ETL pipeline status：0-草稿 1-运行中 2-完成 3-失败
        const etlStatusMap = {
            0: { label: t('dashboard.etlDraft'), severity: 'secondary', color: 'bg-gray-400' },
            1: { label: t('dashboard.etlRunning'), severity: 'info', color: 'bg-blue-500' },
            2: { label: t('dashboard.etlDone'), severity: 'success', color: 'bg-green-500' },
            3: { label: t('dashboard.etlFailed'), severity: 'danger', color: 'bg-red-500' }
        };
        etlTasks.value = pipeList.slice(0, 6).map((p) => {
            const s = etlStatusMap[p.status] || etlStatusMap[0];
            return {
                name: p.name,
                progress: p.progress || 0,
                status: s.label,
                severity: s.severity,
                color: s.color
            };
        });

        systemHealthItems.value = [
            { label: t('dashboard.cpuUsage'), value: healthComponents.cpu || 0, max: 100, color: '#22c55e' },
            { label: t('dashboard.memory'), value: healthComponents.memory || 0, max: 100, color: '#f59e0b' },
            { label: t('dashboard.diskIo'), value: healthComponents.disk || 0, max: 100, color: '#22c55e' },
            { label: t('dashboard.network'), value: healthComponents.network || 0, max: 100, color: '#06b6d4' }
        ];

        recentAccess.value = dsList.slice(0, 4).map((d) => ({
            name: d.name,
            icon: 'pi pi-database',
            time: d.updatedAt || d.createdAt || t('dashboard.recent'),
            color: d.healthStatus === 1 ? 'text-green-500' : 'text-blue-500'
        }));

        favorites.value = dashList.slice(0, 3).map((d) => ({
            name: d.name || d.title,
            icon: 'pi pi-star-fill'
        }));

        const typeNames = [...new Set(dsList.map((d) => typeConfig(d.typeCode)?.label || d.typeCode))];
        commonSources.value = typeNames
            .filter(Boolean)
            .slice(0, 4)
            .map((t) => ({
                name: t,
                chip: t
            }));

        if (stats.aiTrend || stats.ai_trend) {
            const trend = stats.aiTrend || stats.ai_trend;
            aiTrendData.value = {
                labels: trend.labels || weekDays(),
                datasets: [
                    {
                        label: t('dashboard.chats'),
                        data: trend.data || [0, 0, 0, 0, 0, 0, 0],
                        fill: true,
                        borderColor: '#06b6d4',
                        backgroundColor: 'rgba(6, 182, 212, 0.1)',
                        tension: 0.4,
                        pointBackgroundColor: '#06b6d4'
                    }
                ]
            };
        }
    } catch (e) {
        console.error('Failed to load dashboard data', e);
    } finally {
        loading.value = false;
    }
}
</script>

<template>
    <div class="card">
        <div class="flex flex-wrap items-center justify-between mb-6">
            <div>
                <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl">{{ greeting }}, {{ t('dashboard.admin') }}</div>
                <div class="text-surface-500 dark:text-surface-400 text-sm mt-1">{{ dateStr }} | {{ timeStr }}</div>
            </div>
            <div class="flex gap-2 mt-3 sm:mt-0">
                <Button :label="t('dashboard.quickReport')" icon="pi pi-file-plus" severity="secondary" outlined size="small" @click="router.push({ name: 'reports' })" />
                <Button :label="t('dashboard.refresh')" icon="pi pi-refresh" severity="secondary" outlined size="small" @click="loadDashboard" />
            </div>
        </div>

        <div class="grid grid-cols-12 gap-4 mb-6">
            <div v-for="kpi in kpiCards" :key="kpi.label" class="col-span-12 sm:col-span-6 lg:col-span-3">
                <Card>
                    <template #content>
                        <div class="flex items-center justify-between">
                            <div>
                                <span class="text-surface-500 dark:text-surface-400 text-sm font-medium">{{ kpi.label }}</span>
                                <div class="text-3xl font-bold mt-1 text-surface-900 dark:text-surface-0">{{ kpi.value }}</div>
                                <div class="flex items-center gap-1 mt-1">
                                    <i :class="['pi', kpi.trend === 'up' ? 'pi-arrow-up' : 'pi-arrow-down', 'text-sm', kpi.trend === 'up' ? 'text-green-500' : 'text-red-500']"></i>
                                    <span class="text-sm font-medium" :class="kpi.trend === 'up' ? 'text-green-500' : 'text-red-500'">{{ kpi.change }}</span>
                                    <span class="text-surface-400 dark:text-surface-500 text-sm">{{ t('dashboard.vsLastMonth') }}</span>
                                </div>
                            </div>
                            <div class="flex items-center justify-center w-14 h-14 rounded-full" :class="kpi.bg">
                                <i :class="[kpi.icon, 'text-2xl', kpi.color]"></i>
                            </div>
                        </div>
                    </template>
                </Card>
            </div>
        </div>

        <div class="grid grid-cols-12 gap-6 mb-6">
            <div class="col-span-12 md:col-span-6 lg:col-span-3">
                <Card>
                    <template #title>
                        <div class="flex items-center gap-2 text-surface-900 dark:text-surface-0 font-medium">
                            <i class="pi pi-share-alt text-blue-500"></i>
                            <span class="text-sm">{{ t('dashboard.sourceConnection') }}</span>
                        </div>
                    </template>
                    <template #content>
                        <div style="height: 220px">
                            <Chart type="doughnut" :data="connectionPieData" :options="connectionPieOptions" />
                        </div>
                    </template>
                </Card>
            </div>
            <div class="col-span-12 md:col-span-6 lg:col-span-3">
                <Card>
                    <template #title>
                        <div class="flex items-center gap-2 text-surface-900 dark:text-surface-0 font-medium">
                            <i class="pi pi-chart-line text-cyan-500"></i>
                            <span class="text-sm">{{ t('dashboard.aiUsageTrend') }}</span>
                        </div>
                    </template>
                    <template #content>
                        <div style="height: 220px">
                            <Chart type="line" :data="aiTrendData" :options="aiTrendOptions" />
                        </div>
                    </template>
                </Card>
            </div>
            <div class="col-span-12 md:col-span-6 lg:col-span-3">
                <Card>
                    <template #title>
                        <div class="flex items-center gap-2 text-surface-900 dark:text-surface-0 font-medium">
                            <i class="pi pi-cog text-orange-500"></i>
                            <span class="text-sm">{{ t('dashboard.etlTaskMonitor') }}</span>
                        </div>
                    </template>
                    <template #content>
                        <div class="space-y-3" style="height: 220px">
                            <div v-for="task in etlTasks" :key="task.name" class="flex flex-col gap-1">
                                <div class="flex items-center justify-between text-sm">
                                    <span class="text-surface-700 dark:text-surface-200 truncate">{{ task.name }}</span>
                                    <Tag :value="task.status" :severity="task.severity" rounded />
                                </div>
                                <ProgressBar :value="task.progress" :showValue="false" style="height: 6px" />
                            </div>
                        </div>
                    </template>
                </Card>
            </div>
            <div class="col-span-12 md:col-span-6 lg:col-span-3">
                <Card>
                    <template #title>
                        <div class="flex items-center gap-2 text-surface-900 dark:text-surface-0 font-medium">
                            <i class="pi pi-heart-fill text-green-500"></i>
                            <span class="text-sm">{{ t('dashboard.systemHealth') }}</span>
                        </div>
                    </template>
                    <template #content>
                        <div class="flex flex-col items-center justify-center" style="height: 220px">
                            <div class="relative w-28 h-28 mb-3">
                                <svg viewBox="0 0 120 120" class="w-full h-full -rotate-90">
                                    <circle cx="60" cy="60" r="50" fill="none" stroke="#e5e7eb" stroke-width="8" />
                                    <circle cx="60" cy="60" r="50" fill="none" :stroke="gaugeColor(gaugeValue)" stroke-width="8" stroke-dasharray="314.16" :stroke-dashoffset="314.16 - (314.16 * gaugeValue) / 100" stroke-linecap="round" />
                                </svg>
                                <div class="absolute inset-0 flex items-center justify-center">
                                    <span class="text-2xl font-bold" :style="{ color: gaugeColor(gaugeValue) }">{{ gaugeValue }}%</span>
                                </div>
                            </div>
                            <div class="flex flex-wrap gap-3 justify-center">
                                <div v-for="item in systemHealthItems" :key="item.label" class="flex items-center gap-1 text-xs">
                                    <span class="w-2 h-2 rounded-full inline-block" :style="{ backgroundColor: item.color }"></span>
                                    <span class="text-surface-500 dark:text-surface-400">{{ item.label }}</span>
                                </div>
                            </div>
                        </div>
                    </template>
                </Card>
            </div>
        </div>

        <Divider />

        <div class="grid grid-cols-12 gap-6">
            <div class="col-span-12 md:col-span-4">
                <div class="flex items-center gap-2 mb-3">
                    <i class="pi pi-clock text-surface-400"></i>
                    <span class="font-medium text-surface-900 dark:text-surface-0 text-sm">{{ t('dashboard.recentAccess') }}</span>
                </div>
                <div class="flex flex-col gap-2">
                    <div v-for="item in recentAccess" :key="item.name" class="flex items-center gap-3 p-2 rounded-lg hover:bg-surface-50 dark:hover:bg-surface-800 cursor-pointer transition-colors" @click="router.push({ name: 'datasource' })">
                        <i :class="[item.icon, 'text-lg', item.color]"></i>
                        <div class="flex-1 min-w-0">
                            <div class="text-sm font-medium text-surface-700 dark:text-surface-200 truncate">{{ item.name }}</div>
                            <div class="text-xs text-surface-400">{{ item.time }}</div>
                        </div>
                    </div>
                </div>
            </div>
            <div class="col-span-12 md:col-span-4">
                <div class="flex items-center gap-2 mb-3">
                    <i class="pi pi-star-fill text-yellow-500"></i>
                    <span class="font-medium text-surface-900 dark:text-surface-0 text-sm">{{ t('dashboard.favorites') }}</span>
                </div>
                <div class="flex flex-wrap gap-2">
                    <Chip v-for="fav in favorites" :key="fav.name" :label="fav.name" :icon="fav.icon" class="cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-700 transition-colors" @click="router.push({ name: 'visualize-edit' })" />
                </div>
            </div>
            <div class="col-span-12 md:col-span-4">
                <div class="flex items-center gap-2 mb-3">
                    <i class="pi pi-database text-green-500"></i>
                    <span class="font-medium text-surface-900 dark:text-surface-0 text-sm">{{ t('dashboard.commonDataSources') }}</span>
                </div>
                <div class="flex flex-wrap gap-2">
                    <Chip v-for="src in commonSources" :key="src.name" :label="src.name" class="cursor-pointer hover:bg-surface-100 dark:hover:bg-surface-700 transition-colors" @click="router.push({ name: 'datasource' })">
                        <template #content>
                            <div class="flex items-center gap-1">
                                <i class="pi pi-database text-green-500 text-xs"></i>
                                <span>{{ src.name }}</span>
                                <Tag :value="src.chip" severity="info" rounded class="text-xs" />
                            </div>
                        </template>
                    </Chip>
                </div>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
