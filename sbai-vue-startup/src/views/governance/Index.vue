<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { listMetadata, listQualityRules, syncMetadata } from '@/api/governance';
import { getConfigs } from '@/api/system';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();

const activeTab = ref(0);

const statCards = ref([
    { label: t('gov.statQuality'), value: '98.5%', change: '+0.3%', changeType: 'up', icon: 'pi pi-check-circle', color: 'text-green-500', bg: 'bg-green-50 dark:bg-green-500/10' },
    { label: t('gov.statCoverage'), value: '85.2%', change: '+1.2%', changeType: 'up', icon: 'pi pi-shield', color: 'text-blue-500', bg: 'bg-blue-50 dark:bg-blue-500/10' },
    { label: t('gov.statLineage'), value: '92.3%', change: '+0.8%', changeType: 'up', icon: 'pi pi-sitemap', color: 'text-purple-500', bg: 'bg-purple-50 dark:bg-purple-500/10' },
    { label: t('gov.statStandardization'), value: '88.7%', change: '+2.1%', changeType: 'up', icon: 'pi pi-book', color: 'text-orange-500', bg: 'bg-orange-50 dark:bg-orange-500/10' }
]);

const qualityRules = ref([]);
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
    scales: { y: { beginAtZero: false, min: 90, max: 100 }, y1: { position: 'right', beginAtZero: true } }
});

const ruleTypeSeverity = {
    Null: 'warn',
    Unique: 'info',
    Format: 'success',
    Range: 'primary'
};

const metadataSearch = ref('');
const metadataList = ref([]);
const standards = ref([]);
const classificationRules = ref([]);
const loading = ref(false);
const syncLoading = ref(false);

const levelSeverity = {
    Public: 'info',
    Internal: 'success',
    Confidential: 'warn',
    Secret: 'danger'
};

const statusSeverity = {
    Published: 'success',
    Draft: 'secondary',
    Active: 'success',
    Inactive: 'secondary'
};

onMounted(async () => {
    loading.value = true;
    try {
        const [qualityRes, metadataRes, configRes] = await Promise.all([listQualityRules(), listMetadata(), getConfigs().catch(() => ({ data: [] }))]);
        qualityRules.value = qualityRes.data || [];
        metadataList.value = (metadataRes.data || []).map((m) => ({
            id: m.id,
            schema: m.schemaName || m.datasourceId || '',
            table: m.tableName || '',
            field: (m.columns || []).map((c) => c.name || c.columnName).join(', '),
            type: (m.columns || []).map((c) => c.dataType || c.type).join(', '),
            description: m.description || '',
            tags: m.tags || '',
            lastCollected: m.lastCollected || m.updatedAt || ''
        }));

        const configs = configRes.data || [];
        const standardConfig = configs.find((c) => c.key === 'data_standards');
        if (standardConfig) {
            try {
                standards.value = JSON.parse(standardConfig.value);
            } catch (e) {
                standards.value = [];
            }
        }
        const securityConfig = configs.find((c) => c.key === 'data_security');
        if (securityConfig) {
            try {
                const sec = JSON.parse(securityConfig.value);
                classificationRules.value = sec.classificationRules || [];
            } catch (e) {
                classificationRules.value = [];
            }
        }
    } catch (e) {
        console.error('Failed to load governance data:', e);
    } finally {
        loading.value = false;
    }
});

async function handleSyncMetadata() {
    syncLoading.value = true;
    try {
        const res = await syncMetadata();
        toast.add({ severity: 'success', summary: t('gov.metadataSynced'), detail: res?.data?.message || t('gov.metadataTriggered'), life: 3000 });
    } catch (e) {
        console.error('Failed to sync metadata:', e);
        toast.add({ severity: 'error', summary: t('gov.syncFailed'), detail: e?.response?.data?.message || t('gov.syncMetadataFailed'), life: 3000 });
    } finally {
        syncLoading.value = false;
    }
}

function openNewStandard() {
    router.push('/governance/standards');
}

function viewStandard(standard) {
    toast.add({ severity: 'info', summary: t('gov.viewStandard'), detail: t('gov.viewing', { name: standard.name }), life: 3000 });
}

function editStandard() {
    router.push('/governance/standards');
}

async function deleteStandard(standard) {
    try {
        const idx = standards.value.indexOf(standard);
        if (idx !== -1) standards.value.splice(idx, 1);
        toast.add({ severity: 'success', summary: t('gov.deleted'), detail: t('gov.standardRemoved', { name: standard.name }), life: 3000 });
    } catch (e) {
        console.error('Failed to delete standard:', e);
    }
}

function editClassificationRule(rule) {
    toast.add({ severity: 'info', summary: t('gov.editRule'), detail: t('gov.editingClassRule', { level: rule.level }), life: 3000 });
}
</script>

<template>
    <div>
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('gov.title') }}</div>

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
                                        <Tag :value="data.status" :severity="statusSeverity[data.status]" />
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
                <TabPanel :header="t('gov.tabMetadata')">
                    <div class="flex flex-wrap items-center justify-between gap-3 mb-4">
                        <IconField class="w-full sm:w-72">
                            <InputIcon class="pi pi-search" />
                            <InputText v-model="metadataSearch" :placeholder="t('gov.searchMetadata')" class="w-full" />
                        </IconField>
                        <Button :label="t('gov.collectNow')" icon="pi pi-sync" severity="primary" :loading="syncLoading" @click="handleSyncMetadata" />
                    </div>
                    <DataTable :value="metadataList" paginator :rows="10">
                        <Column field="schema" :header="t('gov.schema')" headerClass="whitespace-nowrap" style="min-width: 80px" />
                        <Column field="table" :header="t('gov.table')" headerClass="whitespace-nowrap" style="min-width: 120px">
                            <template #body="{ data }">
                                <span class="font-medium">{{ data.table }}</span>
                            </template>
                        </Column>
                        <Column field="field" :header="t('gov.field')" headerClass="whitespace-nowrap" style="min-width: 120px" />
                        <Column field="type" :header="t('gov.type')" headerClass="whitespace-nowrap" style="min-width: 120px" />
                        <Column field="description" :header="t('gov.description')" headerClass="whitespace-nowrap" style="min-width: 200px" />
                        <Column field="tags" :header="t('gov.tags')" headerClass="whitespace-nowrap" style="min-width: 150px">
                            <template #body="{ data }">
                                <Tag :value="data.tags" severity="info" />
                            </template>
                        </Column>
                        <Column field="lastCollected" :header="t('gov.lastCollected')" headerClass="whitespace-nowrap" style="min-width: 130px" />
                    </DataTable>
                </TabPanel>
                <TabPanel :header="t('gov.tabStandards')">
                    <div class="flex justify-end mb-4">
                        <Button :label="t('gov.newStandard')" icon="pi pi-plus" severity="primary" @click="openNewStandard" />
                    </div>
                    <DataTable :value="standards" paginator :rows="10">
                        <Column field="name" :header="t('gov.name')" headerClass="whitespace-nowrap" style="min-width: 200px">
                            <template #body="{ data }">
                                <span class="font-medium">{{ data.name }}</span>
                            </template>
                        </Column>
                        <Column field="type" :header="t('gov.type')" headerClass="whitespace-nowrap" style="min-width: 120px" />
                        <Column field="status" :header="t('gov.status')" headerClass="whitespace-nowrap" style="min-width: 100px">
                            <template #body="{ data }">
                                <Tag :value="data.status" :severity="statusSeverity[data.status]" />
                            </template>
                        </Column>
                        <Column field="compliance" :header="t('gov.compliance')" headerClass="whitespace-nowrap" style="min-width: 130px">
                            <template #body="{ data }">
                                <div class="flex items-center gap-2">
                                    <ProgressBar :value="data.compliance" class="w-24" />
                                    <span class="text-sm font-medium">{{ data.compliance }}%</span>
                                </div>
                            </template>
                        </Column>
                        <Column :header="t('gov.actions')" headerClass="whitespace-nowrap" style="min-width: 100px">
                            <template #body="{ data }">
                                <div class="flex gap-1">
                                    <Button icon="pi pi-eye" severity="info" text rounded size="small" @click="viewStandard(data)" />
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" @click="editStandard(data)" />
                                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="deleteStandard(data)" />
                                </div>
                            </template>
                        </Column>
                    </DataTable>
                </TabPanel>
                <TabPanel :header="t('gov.tabSecurity')">
                    <Fieldset :legend="t('gov.classificationRulesLegend')">
                        <DataTable :value="classificationRules">
                            <Column field="level" :header="t('gov.classificationLevel')" headerClass="whitespace-nowrap" style="min-width: 160px">
                                <template #body="{ data }">
                                    <Tag :value="data.level" :severity="levelSeverity[data.level]" class="font-medium" />
                                </template>
                            </Column>
                            <Column field="maskingRule" :header="t('gov.maskingRule')" headerClass="whitespace-nowrap" style="min-width: 140px" />
                            <Column field="targetTables" :header="t('gov.targetTables')" headerClass="whitespace-nowrap" style="min-width: 250px" />
                            <Column :header="t('gov.actions')" headerClass="whitespace-nowrap" style="min-width: 100px">
                                <template #body="{ data }">
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" @click="editClassificationRule(data)" />
                                </template>
                            </Column>
                        </DataTable>
                    </Fieldset>
                </TabPanel>
            </TabView>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
