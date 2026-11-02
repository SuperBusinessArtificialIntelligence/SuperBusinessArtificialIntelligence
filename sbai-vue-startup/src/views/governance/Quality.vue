<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { listQualityRules, createQualityRule, executeQualityRule, getQualityScorecard, getQualityAlerts } from '@/api/governance';
import { t } from '@/i18n';

const toast = useToast();

const activeTab = ref(0);

const statCards = ref([
    { label: t('gov.statQuality'), value: '98.5%', change: '+0.3%', changeType: 'up', icon: 'pi pi-check-circle', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-500/10' },
    { label: t('gov.statCoverage'), value: '85.2%', change: '+1.2%', changeType: 'up', icon: 'pi pi-shield', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10' },
    { label: t('gov.statLineage'), value: '92.3%', change: '+0.8%', changeType: 'up', icon: 'pi pi-sitemap', color: 'text-purple-500', bg: 'bg-purple-50 dark:bg-purple-500/10' },
    { label: t('gov.statStandardization'), value: '88.7%', change: '+2.1%', changeType: 'up', icon: 'pi pi-book', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10' }
]);

const qualityRules = ref([]);
const loading = ref(false);
const showNewRuleDialog = ref(false);
const newRule = ref({ ruleCode: '', table: '', type: null, threshold: 90, status: 'Active' });
const ruleTypes = ['Null', 'Unique', 'Format', 'Range'];
const runningAll = ref(false);
const scorecard = ref([]);
const scoreTrend = ref({ labels: [], datasets: [] });
const qualityAlerts = ref([]);
const selectedSourceType = ref('table');
const sourceTypes = ['datasource', 'table', 'column'];

const qualityChartData = ref({
    labels: [t('gov.jan'), t('gov.feb'), t('gov.mar'), t('gov.apr'), t('gov.may'), t('gov.jun'), t('gov.jul')],
    datasets: [
        { label: t('gov.passRate'), data: [95, 96, 95.5, 97, 97.5, 98, 98.5], fill: false, borderColor: '#22c55e', tension: 0.4 },
        { label: t('gov.alertCount'), data: [12, 10, 8, 7, 5, 4, 3], fill: false, borderColor: '#ef4444', tension: 0.4, yAxisID: 'y1' }
    ]
});

const qualityChartOptions = ref({
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { position: 'bottom' } },
    scales: {
        y: { beginAtZero: false, min: 90, max: 100 },
        y1: { position: 'right', beginAtZero: true }
    }
});

const ruleTypeSeverity = {
    Null: 'warn',
    Unique: 'info',
    Format: 'success',
    Range: 'primary'
};

onMounted(async () => {
    loading.value = true;
    try {
        const res = await listQualityRules();
        qualityRules.value = res.data || [];
    } catch (e) {
        console.error('Failed to load quality rules:', e);
    } finally {
        loading.value = false;
    }
    loadScorecard();
    loadAlerts();
});

async function handleCreateRule() {
    try {
        await createQualityRule(newRule.value);
        toast.add({ severity: 'success', summary: t('gov.ruleCreated'), detail: t('gov.ruleCreatedMsg', { name: newRule.value.ruleCode }), life: 3000 });
        showNewRuleDialog.value = false;
        newRule.value = { ruleCode: '', table: '', type: null, threshold: 90, status: 'Active' };
        const res = await listQualityRules();
        qualityRules.value = res.data || [];
    } catch (e) {
        console.error('Failed to create rule:', e);
        toast.add({ severity: 'error', summary: t('gov.failed'), detail: e?.response?.data?.message || t('gov.failedCreateRule'), life: 3000 });
    }
}

async function handleRunAllChecks() {
    runningAll.value = true;
    try {
        const results = await Promise.allSettled(qualityRules.value.map((r) => executeQualityRule(r.id || r.ruleCode).catch(() => {})));
        const succeeded = results.filter((r) => r.status === 'fulfilled').length;
        toast.add({ severity: 'success', summary: t('gov.checksComplete'), detail: t('gov.checksCompleteMsg', { done: succeeded, total: results.length }), life: 3000 });
    } catch (e) {
        console.error('Failed to run checks:', e);
        toast.add({ severity: 'error', summary: t('gov.failed'), detail: t('gov.failedRunChecks'), life: 3000 });
    } finally {
        runningAll.value = false;
    }
}

async function loadScorecard() {
    try {
        const res = await getQualityScorecard(selectedSourceType.value);
        scorecard.value = res.data || [];
    } catch (e) {
        console.error('Failed to load scorecard:', e);
    }
}

async function loadAlerts() {
    try {
        const res = await getQualityAlerts();
        qualityAlerts.value = res.data || [];
    } catch (e) {
        console.error('Failed to load alerts:', e);
    }
}
</script>

<template>
    <div>
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('gov.titleQuality') }}</div>

        <div class="grid grid-cols-12 gap-4 mb-6">
            <div v-for="stat in statCards" :key="stat.label" class="col-span-12 sm:col-span-6 lg:col-span-3">
                <div class="flex items-center p-4 rounded-lg shadow-sm border border-surface-200 dark:border-surface-700" :class="stat.bg">
                    <div class="flex items-center justify-center w-12 h-12 rounded-full mr-4" :class="stat.bg">
                        <i :class="[stat.icon, stat.color, 'text-xl']"></i>
                    </div>
                    <div>
                        <div class="text-surface-600 dark:text-surface-300 text-sm">{{ stat.label }}</div>
                        <div class="flex items-baseline gap-2">
                            <span class="text-2xl font-bold" :class="stat.color">{{ stat.value }}</span>
                            <span class="text-xs text-green-500 font-medium">{{ stat.change }}</span>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <div class="card">
            <TabView v-model:activeIndex="activeTab">
                <TabPanel :header="t('gov.tabQuality')">
                    <div class="grid grid-cols-12 gap-6">
                        <div class="col-span-12 lg:col-span-7">
                            <div class="flex flex-wrap gap-2 mb-4">
                                <Button :label="t('gov.newRule')" icon="pi pi-plus" severity="primary" size="small" @click="showNewRuleDialog = true" />
                                <Button :label="t('gov.runAllChecks')" icon="pi pi-play" severity="secondary" outlined size="small" :loading="runningAll" @click="handleRunAllChecks" />
                            </div>
                            <DataTable :value="qualityRules" paginator :rows="5">
                                <Column field="ruleCode" :header="t('gov.ruleCode')" headerClass="whitespace-nowrap" style="min-width: 100px">
                                    <template #body="{ data }">
                                        <span class="font-medium">{{ data.ruleCode }}</span>
                                    </template>
                                </Column>
                                <Column field="table" :header="t('gov.table')" headerClass="whitespace-nowrap" style="min-width: 150px" />
                                <Column field="type" :header="t('gov.type')" headerClass="whitespace-nowrap" style="min-width: 90px">
                                    <template #body="{ data }">
                                        <Tag :value="data.type" :severity="ruleTypeSeverity[data.type]" />
                                    </template>
                                </Column>
                                <Column field="threshold" :header="t('gov.threshold')" headerClass="whitespace-nowrap" style="min-width: 110px" />
                                <Column field="status" :header="t('gov.status')" headerClass="whitespace-nowrap" style="min-width: 80px">
                                    <template #body="{ data }">
                                        <Tag :value="data.status" :severity="data.status === 'Active' ? 'success' : 'secondary'" />
                                    </template>
                                </Column>
                                <Column field="result" :header="t('gov.result')" headerClass="whitespace-nowrap" style="min-width: 80px">
                                    <template #body="{ data }">
                                        <Tag :value="data.result" :severity="data.result === 'Pass' ? 'success' : data.result === 'Fail' ? 'danger' : 'secondary'" />
                                    </template>
                                </Column>
                            </DataTable>
                        </div>
                        <div class="col-span-12 lg:col-span-5">
                            <Chart type="line" :data="qualityChartData" :options="qualityChartOptions" class="h-64" />
                        </div>
                    </div>
                </TabPanel>
                <TabPanel header="Quality Scorecard">
                    <div class="grid grid-cols-12 gap-4 mb-4">
                        <div class="col-span-12 sm:col-span-4">
                            <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">Source Type</label>
                            <Dropdown v-model="selectedSourceType" :options="sourceTypes" class="w-full" @change="loadScorecard" />
                        </div>
                    </div>
                    <div class="grid grid-cols-12 gap-4 mb-6">
                        <div v-for="item in scorecard" :key="item.id" class="col-span-12 sm:col-span-6 lg:col-span-4">
                            <div class="p-4 rounded-lg border border-surface-200 dark:border-surface-700">
                                <div class="flex items-center justify-between mb-2">
                                    <span class="text-sm text-surface-600 dark:text-surface-300">Source #{{ item.sourceId }}</span>
                                    <Tag :value="item.sourceType" severity="info" />
                                </div>
                                <div class="text-3xl font-bold mb-1" :class="item.score >= 80 ? 'text-green-500' : item.score >= 60 ? 'text-yellow-500' : 'text-red-500'">{{ item.score }}%</div>
                                <div class="text-xs text-surface-500">{{ item.passCount }}/{{ item.ruleCount }} rules passed</div>
                            </div>
                        </div>
                        <div v-if="scorecard.length === 0" class="col-span-12 text-center text-surface-400 py-8">No quality scores available. Run checks first.</div>
                    </div>
                    <div class="card" v-if="scoreTrend.labels.length > 0">
                        <div class="text-lg font-medium mb-3">Score Trend (30 days)</div>
                        <Chart type="line" :data="scoreTrend" :options="{ responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } }, scales: { y: { beginAtZero: false, min: 0, max: 100 } } }" class="h-64" />
                    </div>
                </TabPanel>
                <TabPanel header="Quality Alerts">
                    <DataTable :value="qualityAlerts" paginator :rows="5" v-if="qualityAlerts.length > 0">
                        <Column field="sourceType" header="Source Type" />
                        <Column field="sourceId" header="Source ID" />
                        <Column field="score" header="Score">
                            <template #body="{ data }">
                                <Tag :value="data.score + '%'" :severity="data.score >= 80 ? 'success' : data.score >= 60 ? 'warn' : 'danger'" />
                            </template>
                        </Column>
                        <Column field="ruleCount" header="Rules" />
                        <Column field="passCount" header="Passed" />
                        <Column field="checkedAt" header="Checked At">
                            <template #body="{ data }">
                                {{ data.checkedAt ? new Date(data.checkedAt).toLocaleString() : '' }}
                            </template>
                        </Column>
                    </DataTable>
                    <div v-else class="text-center text-surface-400 py-8">No quality alerts. All scores are above threshold.</div>
                </TabPanel>
            </TabView>
        </div>

        <Dialog v-model:visible="showNewRuleDialog" :header="t('gov.dialogNewRule')" :modal="true" class="w-full sm:w-96">
            <div class="flex flex-col gap-4">
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.ruleCode') }}</label>
                    <InputText v-model="newRule.ruleCode" class="w-full" :placeholder="t('gov.phRuleCode')" />
                </div>
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.table') }}</label>
                    <InputText v-model="newRule.table" class="w-full" :placeholder="t('gov.phTableName')" />
                </div>
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.type') }}</label>
                    <Dropdown v-model="newRule.type" :options="ruleTypes" class="w-full" :placeholder="t('gov.selectType')" />
                </div>
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.thresholdPct') }}</label>
                    <InputNumber v-model="newRule.threshold" :min="0" :max="100" class="w-full" />
                </div>
            </div>
            <template #footer>
                <Button :label="t('common.cancel')" severity="secondary" text @click="showNewRuleDialog = false" />
                <Button :label="t('gov.create')" severity="primary" @click="handleCreateRule" />
            </template>
        </Dialog>
    </div>
</template>

<style lang="scss" scoped></style>
