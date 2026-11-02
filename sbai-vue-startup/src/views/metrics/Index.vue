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
import { list as listMetrics, getById, create as createMetric, update as updateMetric, deleteMetric } from '@/api/metrics';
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
</template>

<style lang="scss" scoped></style>
