<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { getConfigs, updateConfig } from '@/api/system';
import { t } from '@/i18n';

const toast = useToast();

const standards = ref([]);
const loading = ref(false);

const statusSeverity = {
    Published: 'success',
    Draft: 'secondary',
    Deprecated: 'warn'
};

const showDialog = ref(false);
const dialogMode = ref('new');
const editingStandard = ref({
    name: '',
    type: '',
    status: 'Draft',
    description: ''
});

const standardTypes = ref(['Naming', 'Format', 'Value Range']);

const loadStandards = async () => {
    loading.value = true;
    try {
        const res = await getConfigs();
        const configs = res.data || [];
        const standardConfig = configs.find((c) => c.key === 'data_standards');
        if (standardConfig) {
            standards.value = JSON.parse(standardConfig.value);
        }
    } catch (e) {
        console.error('Failed to load standards:', e);
    } finally {
        loading.value = false;
    }
};

const saveStandards = async () => {
    try {
        await updateConfig('data_standards', JSON.stringify(standards.value));
    } catch (e) {
        console.error('Failed to save standards:', e);
    }
};

onMounted(loadStandards);

const openNew = () => {
    dialogMode.value = 'new';
    editingStandard.value = { name: '', type: '', status: 'Draft', description: '' };
    showDialog.value = true;
};

const openEdit = (standard) => {
    dialogMode.value = 'edit';
    editingStandard.value = { ...standard };
    showDialog.value = true;
};

const saveStandard = async () => {
    if (dialogMode.value === 'new') {
        editingStandard.value.id = standards.value.length + 1;
        editingStandard.value.compliance = 0;
        standards.value.push({ ...editingStandard.value });
    } else {
        const idx = standards.value.findIndex((s) => s.id === editingStandard.value.id);
        if (idx !== -1) {
            standards.value[idx] = { ...editingStandard.value };
        }
    }
    await saveStandards();
    showDialog.value = false;
};

function viewStandard(standard) {
    toast.add({ severity: 'info', summary: t('gov.viewStandard'), detail: t('gov.viewing', { name: standard.name }), life: 3000 });
}

async function deleteStandard(standard) {
    try {
        const idx = standards.value.indexOf(standard);
        if (idx !== -1) standards.value.splice(idx, 1);
        await saveStandards();
        toast.add({ severity: 'success', summary: t('gov.deleted'), detail: t('gov.standardRemoved', { name: standard.name }), life: 3000 });
    } catch (e) {
        console.error('Failed to delete standard:', e);
        toast.add({ severity: 'error', summary: t('gov.failed'), detail: t('gov.deleteStandardFailed'), life: 3000 });
    }
}
</script>

<template>
    <div>
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('gov.titleStandards') }}</div>

        <div class="card">
            <div class="flex justify-end mb-4">
                <Button :label="t('gov.newStandard')" icon="pi pi-plus" severity="primary" @click="openNew" />
            </div>

            <DataTable :value="standards" paginator :rows="10" :rowsPerPageOptions="[10, 20, 50]" sortField="id" :sortOrder="1">
                <Column field="name" :header="t('gov.name')" sortable headerClass="whitespace-nowrap" style="min-width: 200px">
                    <template #body="{ data }">
                        <span class="font-medium">{{ data.name }}</span>
                    </template>
                </Column>
                <Column field="type" :header="t('gov.type')" sortable headerClass="whitespace-nowrap" style="min-width: 120px">
                    <template #body="{ data }">
                        <Tag :value="data.type" :severity="data.type === 'Naming' ? 'info' : data.type === 'Format' ? 'success' : 'warn'" />
                    </template>
                </Column>
                <Column field="status" :header="t('gov.status')" sortable headerClass="whitespace-nowrap" style="min-width: 100px">
                    <template #body="{ data }">
                        <Tag :value="data.status" :severity="statusSeverity[data.status]" />
                    </template>
                </Column>
                <Column field="compliance" :header="t('gov.compliance')" sortable headerClass="whitespace-nowrap" style="min-width: 160px">
                    <template #body="{ data }">
                        <div class="flex items-center gap-2">
                            <ProgressBar :value="data.compliance" class="w-24" />
                            <span class="text-sm font-medium">{{ data.compliance }}%</span>
                        </div>
                    </template>
                </Column>
                <Column :header="t('gov.actions')" headerClass="whitespace-nowrap" style="min-width: 120px">
                    <template #body="{ data }">
                        <div class="flex gap-1">
                            <Button icon="pi pi-eye" severity="info" text rounded size="small" v-tooltip.top="t('gov.view')" @click="viewStandard(data)" />
                            <Button icon="pi pi-pencil" severity="warn" text rounded size="small" v-tooltip.top="t('gov.edit')" @click="openEdit(data)" />
                            <Button icon="pi pi-trash" severity="danger" text rounded size="small" v-tooltip.top="t('gov.delete')" @click="deleteStandard(data)" />
                        </div>
                    </template>
                </Column>
            </DataTable>
        </div>

        <Dialog v-model:visible="showDialog" :header="dialogMode === 'new' ? t('gov.newStandardDialog') : t('gov.editStandardDialog')" :modal="true" class="w-full sm:w-96">
            <div class="flex flex-col gap-4">
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.name') }}</label>
                    <InputText v-model="editingStandard.name" class="w-full" :placeholder="t('gov.phStandardName')" />
                </div>
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.type') }}</label>
                    <Dropdown v-model="editingStandard.type" :options="standardTypes" class="w-full" :placeholder="t('gov.selectType')" />
                </div>
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.status') }}</label>
                    <Dropdown v-model="editingStandard.status" :options="['Draft', 'Published', 'Deprecated']" class="w-full" />
                </div>
                <div>
                    <label class="text-surface-500 dark:text-surface-400 text-sm block mb-1">{{ t('gov.description') }}</label>
                    <InputTextarea v-model="editingStandard.description" class="w-full" rows="3" :placeholder="t('gov.phStandardDesc')" />
                </div>
            </div>
            <template #footer>
                <Button :label="t('common.cancel')" severity="secondary" text @click="showDialog = false" />
                <Button :label="t('common.save')" severity="primary" @click="saveStandard" />
            </template>
        </Dialog>
    </div>
</template>

<style lang="scss" scoped></style>
