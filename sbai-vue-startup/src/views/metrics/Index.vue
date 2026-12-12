<script setup>
import { ref, computed, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import Tree from 'primevue/tree';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import Button from 'primevue/button';
import InputText from 'primevue/inputtext';
import IconField from 'primevue/iconfield';
import InputIcon from 'primevue/inputicon';
import Tag from 'primevue/tag';
import Fieldset from 'primevue/fieldset';
import Divider from 'primevue/divider';
import Dialog from 'primevue/dialog';
import InputNumber from 'primevue/inputnumber';
import Select from 'primevue/select';
import Textarea from 'primevue/textarea';
import { list as listMetrics, getById, create as createMetric, update as updateMetric, deleteMetric, listAlerts, createAlert, updateAlert, deleteAlert, evaluateAlert, getAlertLogs } from '@/api/metrics';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();
const treeNodes = ref([]);
const metrics = ref([]);
const selectedMetricDetail = ref({});
const selectedMetric = ref(null);
const searchQuery = ref('');
const loading = ref(false);
const detailLoading = ref(false);

const dialogVisible = ref(false);
const editingMetric = ref(null);
const form = ref({
    name: '',
    code: '',
    description: '',
    expression: '',
    aggregationType: 'SUM',
    dataSourceId: null,
    category: '',
    refreshInterval: 24
});
const aggregationTypes = ['SUM', 'AVG', 'COUNT', 'MIN', 'MAX', 'DISTINCT_COUNT'];

// —— 指标阈值告警 ——
const alertRules = ref([]);
const alertDialogVisible = ref(false);
const editingAlert = ref(null);
const isAlertNew = ref(false);
const alertLogsVisible = ref(false);
const alertLogs = ref([]);
const alertLogsTitle = ref('');
const alertOperators = ['>', '>=', '<', '<=', '=', '!='];
const alertStatusSeverity = { OK: 'success', ALERT: 'danger', ERROR: 'warn' };

const filteredMetrics = computed(() => {
    if (!searchQuery.value) return metrics.value;
    const q = searchQuery.value.toLowerCase();
    return metrics.value.filter((m) => (m.name && m.name.toLowerCase().includes(q)) || (m.code && m.code.toLowerCase().includes(q)) || (m.description && m.description.toLowerCase().includes(q)));
});

let searchTimer = null;
watch(searchQuery, () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {}, 300);
});

const buildTree = (metricList) => {
    const categories = {};
    metricList.forEach((m) => {
        const cat = m.category || 'Other';
        if (!categories[cat]) {
            categories[cat] = { key: cat, label: cat, icon: 'pi pi-folder-open', children: [] };
        }
        categories[cat].children.push({
            key: `${cat}-${m.id}`,
            label: m.name,
            icon: 'pi pi-file',
            data: { id: m.id, code: m.code }
        });
    });
    return [
        {
            key: '0',
            label: t('metrics.businessMetrics'),
            icon: 'pi pi-folder',
            children: Object.values(categories)
        }
    ];
};

onMounted(async () => {
    loading.value = true;
    try {
        const res = await listMetrics();
        metrics.value = res.data || [];
        treeNodes.value = buildTree(metrics.value);
    } catch (e) {
        console.error('Failed to load metrics:', e);
    }
    try {
        const res = await listAlerts();
        alertRules.value = res.data || [];
    } catch (e) {
        console.error('Failed to load alert rules:', e);
    } finally {
        loading.value = false;
    }
});

const onNodeSelect = async (node) => {
    if (node.data && node.data.id) {
        detailLoading.value = true;
        try {
            const res = await getById(node.data.id);
            selectedMetricDetail.value = res.data || {};
            selectedMetric.value = metrics.value.find((m) => m.id === node.data.id) || null;
        } catch (e) {
            console.error('Failed to load metric detail:', e);
        } finally {
            detailLoading.value = false;
        }
    }
};

async function handleDeleteMetric(id) {
    try {
        await deleteMetric(id);
        toast.add({ severity: 'success', summary: t('metrics.deleted'), detail: t('metrics.metricDeleted'), life: 3000 });
        const res = await listMetrics();
        metrics.value = res.data || [];
        treeNodes.value = buildTree(metrics.value);
    } catch (e) {
        console.error('Failed to delete metric:', e);
        toast.add({ severity: 'error', summary: t('metrics.deleteFailed'), detail: e.message || t('metrics.unableToDelete'), life: 3000 });
    }
}

function openNewDialog() {
    editingMetric.value = null;
    form.value = { name: '', code: '', description: '', expression: '', aggregationType: 'SUM', dataSourceId: null, category: '', refreshInterval: 24 };
    dialogVisible.value = true;
}

function openEditDialog(metric) {
    editingMetric.value = metric;
    form.value = {
        name: metric.name || '',
        code: metric.code || '',
        description: metric.description || '',
        expression: metric.expression || '',
        aggregationType: metric.aggregationType || 'SUM',
        dataSourceId: metric.dataSourceId || null,
        category: metric.category || '',
        refreshInterval: metric.refreshInterval ?? 24
    };
    dialogVisible.value = true;
}

async function saveMetric() {
    try {
        if (editingMetric.value) {
            await updateMetric(editingMetric.value.id, form.value);
            toast.add({ severity: 'success', summary: t('metrics.updated'), detail: t('metrics.metricUpdated'), life: 3000 });
        } else {
            await createMetric(form.value);
            toast.add({ severity: 'success', summary: t('metrics.created'), detail: t('metrics.metricCreated'), life: 3000 });
        }
        dialogVisible.value = false;
        const res = await listMetrics();
        metrics.value = res.data || [];
        treeNodes.value = buildTree(metrics.value);
    } catch (e) {
        console.error('Failed to save metric:', e);
        toast.add({ severity: 'error', summary: t('metrics.saveFailed'), detail: e.message || t('metrics.unableToSave'), life: 3000 });
    }
}

async function openNewAlert() {
    isAlertNew.value = true;
    editingAlert.value = {
        name: '',
        dataSourceId: null,
        metricSql: '',
        operator: '>',
        threshold: null,
        scheduleCron: '0 */5 * * *',
        enabled: 1,
        quietMinutes: 60,
        recipients: '',
        channel: 'IN_APP',
        description: ''
    };
    alertDialogVisible.value = true;
}

function editAlert(rule) {
    isAlertNew.value = false;
    editingAlert.value = { ...rule, enabled: rule.enabled ? 1 : 0 };
    alertDialogVisible.value = true;
}

async function saveAlert() {
    try {
        const payload = { ...editingAlert.value, enabled: editingAlert.value.enabled ? 1 : 0 };
        if (isAlertNew.value) {
            await createAlert(payload);
        } else {
            await updateAlert(editingAlert.value.id, payload);
        }
        alertDialogVisible.value = false;
        const res = await listAlerts();
        alertRules.value = res.data || [];
        toast.add({ severity: 'success', summary: '已保存', detail: '告警规则已保存，调度器按 cron 自动评估', life: 3000 });
    } catch (e) {
        console.error('Failed to save alert rule:', e);
        toast.add({ severity: 'error', summary: '失败', detail: e?.response?.data?.message || '告警规则保存失败', life: 4000 });
    }
}

async function removeAlert(rule) {
    try {
        await deleteAlert(rule.id);
        const res = await listAlerts();
        alertRules.value = res.data || [];
        toast.add({ severity: 'success', summary: '已删除', detail: '告警规则已删除', life: 3000 });
    } catch (e) {
        console.error('Failed to delete alert rule:', e);
    }
}

async function runEvaluate(rule) {
    try {
        const res = await evaluateAlert(rule.id);
        const status = res.data?.status;
        const breach = res.data?.breach;
        toast.add({
            severity: breach ? 'warn' : 'success',
            summary: `评估完成：${status}`,
            detail: breach ? `当前值 ${res.data?.value} 越界（阈值 ${res.data?.threshold}）` : `当前值 ${res.data?.value}，未越界`,
            life: 4000
        });
        const list = await listAlerts();
        alertRules.value = list.data || [];
    } catch (e) {
        console.error('Failed to evaluate alert:', e);
        toast.add({ severity: 'error', summary: '失败', detail: e?.response?.data?.message || '评估失败', life: 4000 });
    }
}

async function showLogs(rule) {
    try {
        const res = await getAlertLogs(rule.id);
        alertLogs.value = res.data || [];
        alertLogsTitle.value = `告警历史：${rule.name}`;
        alertLogsVisible.value = true;
    } catch (e) {
        console.error('Failed to load alert logs:', e);
    }
}
</script>

<template>
    <div class="grid grid-cols-12 gap-6">
        <div class="col-span-12 lg:col-span-3">
            <div class="card">
                <div class="text-surface-900 dark:text-surface-0 font-medium text-lg mb-4">{{ t('metrics.catalog') }}</div>
                <Tree :value="treeNodes" selectionMode="single" @nodeSelect="onNodeSelect" class="w-full" />
            </div>
        </div>
        <div class="col-span-12 lg:col-span-9">
            <div class="card">
                <div class="flex flex-wrap items-center justify-between gap-3 mb-4">
                    <IconField class="w-full sm:w-72">
                        <InputIcon class="pi pi-search" />
                        <InputText v-model="searchQuery" :placeholder="t('metrics.searchMetrics')" class="w-full" />
                    </IconField>
                    <Button :label="t('metrics.newMetric')" icon="pi pi-plus" severity="primary" @click="openNewDialog" />
                </div>

                <DataTable :value="filteredMetrics" paginator :rows="5" :rowsPerPageOptions="[5, 10, 20]" sortField="id" :sortOrder="1" class="mb-6">
                    <Column field="name" :header="t('metrics.name')" sortable headerClass="whitespace-nowrap" style="min-width: 160px">
                        <template #body="{ data }">
                            <span class="font-medium">{{ data.name }}</span>
                        </template>
                    </Column>
                    <Column field="code" :header="t('metrics.code')" sortable headerClass="whitespace-nowrap" style="min-width: 80px" />
                    <Column field="category" :header="t('metrics.category')" sortable headerClass="whitespace-nowrap" style="min-width: 110px" />
                    <Column field="aggregationType" :header="t('metrics.aggregation')" sortable headerClass="whitespace-nowrap" style="min-width: 100px">
                        <template #body="{ data }">
                            <Tag :value="data.aggregationType" severity="info" />
                        </template>
                    </Column>
                    <Column field="updatedAt" :header="t('metrics.lastUpdated')" sortable headerClass="whitespace-nowrap" style="min-width: 130px" />
                    <Column field="status" :header="t('metrics.status')" sortable headerClass="whitespace-nowrap" style="min-width: 90px">
                        <template #body="{ data }">
                            <Tag :value="data.status === 1 ? t('metrics.active') : t('metrics.inactive')" :severity="data.status === 1 ? 'success' : 'secondary'" />
                        </template>
                    </Column>
                    <Column :header="t('metrics.actions')" headerClass="whitespace-nowrap" style="min-width: 100px">
                        <template #body="{ data }">
                            <div class="flex gap-1">
                                <Button icon="pi pi-eye" severity="info" text rounded size="small" v-tooltip.top="t('metrics.view')" @click="router.push({ name: 'metrics-detail', params: { id: data.id } })" />
                                <Button icon="pi pi-pencil" severity="warn" text rounded size="small" v-tooltip.top="t('metrics.edit')" @click="openEditDialog(data)" />
                                <Button icon="pi pi-trash" severity="danger" text rounded size="small" v-tooltip.top="t('metrics.delete')" @click="handleDeleteMetric(data.id)" />
                            </div>
                        </template>
                    </Column>
                </DataTable>

                <Fieldset :legend="t('metrics.selectedMetricDetail')" toggleable>
                    <div class="grid grid-cols-12 gap-4">
                        <div class="col-span-12 md:col-span-6">
                            <div class="mb-3">
                                <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.name') }}</div>
                                <div class="text-surface-900 dark:text-surface-0 font-medium">{{ selectedMetricDetail.name }}</div>
                            </div>
                            <div class="mb-3">
                                <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.code') }}</div>
                                <div class="text-surface-900 dark:text-surface-0 font-medium">{{ selectedMetricDetail.code }}</div>
                            </div>
                            <div class="mb-3">
                                <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.expression') }}</div>
                                <div class="text-surface-900 dark:text-surface-0 text-sm break-all">{{ selectedMetricDetail.expression }}</div>
                            </div>
                            <div class="mb-3">
                                <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.dataSourceId') }}</div>
                                <div class="text-surface-900 dark:text-surface-0 font-medium">{{ selectedMetricDetail.dataSourceId }}</div>
                            </div>
                        </div>
                        <div class="col-span-12 md:col-span-6">
                            <div class="mb-3">
                                <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.refreshInterval') }}</div>
                                <div class="text-surface-900 dark:text-surface-0 font-medium">{{ selectedMetricDetail.refreshInterval }}h</div>
                            </div>
                            <div class="mb-3">
                                <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.createdBy') }}</div>
                                <div class="text-surface-900 dark:text-surface-0 font-medium">{{ selectedMetricDetail.createdBy }}</div>
                            </div>
                            <Divider />
                            <div class="mb-3">
                                <div class="text-surface-500 dark:text-surface-400 text-sm">{{ t('metrics.description') }}</div>
                                <div class="text-surface-900 dark:text-surface-0 text-sm break-all">{{ selectedMetricDetail.description }}</div>
                            </div>
                        </div>
                    </div>
                </Fieldset>

                <Fieldset legend="指标阈值告警" toggleable class="mt-4">
                    <div class="flex justify-end mb-3">
                        <Button label="新建告警规则" icon="pi pi-plus" size="small" @click="openNewAlert" />
                    </div>
                    <DataTable :value="alertRules" paginator :rows="5">
                        <Column field="name" header="规则名" headerClass="whitespace-nowrap" style="min-width: 140px">
                            <template #body="{ data }">
                                <span class="font-medium">{{ data.name }}</span>
                            </template>
                        </Column>
                        <Column field="metricSql" header="指标 SQL" headerClass="whitespace-nowrap" style="min-width: 220px">
                            <template #body="{ data }">
                                <code class="text-xs">{{ data.metricSql }}</code>
                            </template>
                        </Column>
                        <Column header="阈值条件" headerClass="whitespace-nowrap" style="min-width: 110px">
                            <template #body="{ data }">
                                <Tag :value="`${data.operator} ${data.threshold}`" severity="info" />
                            </template>
                        </Column>
                        <Column field="scheduleCron" header="调度 cron" headerClass="whitespace-nowrap" style="min-width: 110px" />
                        <Column field="lastStatus" header="最近状态" headerClass="whitespace-nowrap" style="min-width: 100px">
                            <template #body="{ data }">
                                <Tag v-if="data.lastStatus" :value="data.lastStatus" :severity="alertStatusSeverity[data.lastStatus] || 'secondary'" />
                                <span v-else class="text-surface-400">未评估</span>
                            </template>
                        </Column>
                        <Column field="lastValue" header="最近值" headerClass="whitespace-nowrap" style="min-width: 90px" />
                        <Column field="enabled" header="启用" headerClass="whitespace-nowrap" style="min-width: 80px">
                            <template #body="{ data }">
                                <Tag :value="data.enabled ? '启用' : '停用'" :severity="data.enabled ? 'success' : 'secondary'" />
                            </template>
                        </Column>
                        <Column header="操作" headerClass="whitespace-nowrap" style="min-width: 170px">
                            <template #body="{ data }">
                                <div class="flex gap-1">
                                    <Button icon="pi pi-play" severity="info" text rounded size="small" title="立即检测" @click="runEvaluate(data)" />
                                    <Button icon="pi pi-history" severity="secondary" text rounded size="small" title="告警历史" @click="showLogs(data)" />
                                    <Button icon="pi pi-pencil" severity="warn" text rounded size="small" title="编辑" @click="editAlert(data)" />
                                    <Button icon="pi pi-trash" severity="danger" text rounded size="small" title="删除" @click="removeAlert(data)" />
                                </div>
                            </template>
                        </Column>
                    </DataTable>
                </Fieldset>
            </div>
        </div>
    </div>

    <Dialog v-model:visible="dialogVisible" :header="editingMetric ? t('metrics.editMetric') : t('metrics.newMetricDialog')" :modal="true" :style="{ width: '550px' }">
        <div class="flex flex-col gap-4">
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.name') }}</label>
                <InputText v-model="form.name" class="w-full" />
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.code') }}</label>
                <InputText v-model="form.code" class="w-full" />
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.description') }}</label>
                <Textarea v-model="form.description" class="w-full" rows="3" />
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.expression') }}</label>
                <InputText v-model="form.expression" class="w-full" />
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.aggregation') }}</label>
                <Select v-model="form.aggregationType" :options="aggregationTypes" class="w-full" />
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.dataSourceId') }}</label>
                <InputNumber v-model="form.dataSourceId" class="w-full" :min="1" />
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.category') }}</label>
                <InputText v-model="form.category" class="w-full" />
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">{{ t('metrics.refreshIntervalHours') }}</label>
                <InputNumber v-model="form.refreshInterval" class="w-full" :min="1" />
            </div>
        </div>
        <template #footer>
            <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" @click="dialogVisible = false" />
            <Button :label="t('common.save')" icon="pi pi-check" severity="primary" @click="saveMetric" />
        </template>
    </Dialog>

    <Dialog v-model:visible="alertDialogVisible" :header="isAlertNew ? '新建告警规则' : '编辑告警规则'" modal :style="{ width: '600px' }">
        <div class="flex flex-col gap-4">
            <div class="grid grid-cols-2 gap-3">
                <div>
                    <label class="text-sm text-surface-500 block mb-1">规则名</label>
                    <InputText v-model="editingAlert.name" class="w-full" />
                </div>
                <div>
                    <label class="text-sm text-surface-500 block mb-1">数据源 ID</label>
                    <InputNumber v-model="editingAlert.dataSourceId" class="w-full" :min="1" />
                </div>
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">指标 SQL（只读，返回单行单列数值）</label>
                <Textarea v-model="editingAlert.metricSql" rows="2" class="w-full" placeholder="SELECT SUM(amount) FROM sales WHERE dt = '2026-12-11'" />
            </div>
            <div class="grid grid-cols-2 gap-3">
                <div>
                    <label class="text-sm text-surface-500 block mb-1">比较运算符</label>
                    <Select v-model="editingAlert.operator" :options="alertOperators" class="w-full" />
                </div>
                <div>
                    <label class="text-sm text-surface-500 block mb-1">阈值</label>
                    <InputNumber v-model="editingAlert.threshold" class="w-full" mode="decimal" />
                </div>
            </div>
            <div class="grid grid-cols-2 gap-3">
                <div>
                    <label class="text-sm text-surface-500 block mb-1">调度 cron（5 段式，留空则只手动评估）</label>
                    <InputText v-model="editingAlert.scheduleCron" class="w-full" placeholder="0 */5 * * *" />
                </div>
                <div>
                    <label class="text-sm text-surface-500 block mb-1">静默分钟数（防重复轰炸）</label>
                    <InputNumber v-model="editingAlert.quietMinutes" class="w-full" :min="0" />
                </div>
            </div>
            <div class="grid grid-cols-2 gap-3">
                <div>
                    <label class="text-sm text-surface-500 block mb-1">订阅人（用户 ID，逗号分隔）</label>
                    <InputText v-model="editingAlert.recipients" class="w-full" placeholder="2, 3" />
                </div>
                <div>
                    <label class="text-sm text-surface-500 block mb-1">通知渠道</label>
                    <Select v-model="editingAlert.channel" :options="['IN_APP', 'EMAIL', 'IM']" class="w-full" />
                </div>
            </div>
            <div>
                <label class="text-sm text-surface-500 block mb-1">说明</label>
                <InputText v-model="editingAlert.description" class="w-full" />
            </div>
            <div class="flex items-center gap-2">
                <label>启用</label>
                <InputSwitch v-model="editingAlert.enabled" :true-value="1" :false-value="0" />
            </div>
        </div>
        <template #footer>
            <Button label="取消" severity="secondary" @click="alertDialogVisible = false" />
            <Button label="保存" @click="saveAlert" />
        </template>
    </Dialog>

    <Dialog v-model:visible="alertLogsVisible" :header="alertLogsTitle" modal :style="{ width: '640px' }">
        <div v-if="alertLogs.length" class="overflow-auto" style="max-height: 50vh">
            <DataTable :value="alertLogs" size="small" stripedRows>
                <Column field="createdAt" header="时间" style="min-width: 150px" />
                <Column field="status" header="状态" style="min-width: 80px">
                    <template #body="{ data }">
                        <Tag :value="data.status" :severity="alertStatusSeverity[data.status] || 'secondary'" />
                    </template>
                </Column>
                <Column field="metricValue" header="当前值" style="min-width: 90px" />
                <Column field="threshold" header="阈值" style="min-width: 90px" />
                <Column field="notified" header="已通知" style="min-width: 80px" />
                <Column field="message" header="消息" style="min-width: 260px" />
            </DataTable>
        </div>
        <div v-else class="text-surface-400 py-8 text-center">暂无评估记录</div>
    </Dialog>
</template>

<style lang="scss" scoped></style>
