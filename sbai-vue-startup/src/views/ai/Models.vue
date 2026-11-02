<script setup>
import { ref, onMounted } from 'vue';
import { useToast } from 'primevue/usetoast';
import { listModels, createModel, updateModel, deleteModel } from '@/api/aiModels';
import { t } from '@/i18n';

const toast = useToast();

const models = ref([]);
const loading = ref(false);
const showDialog = ref(false);
const isEditing = ref(false);
const selectedModel = ref(null);

const formData = ref({
    name: '',
    provider: 'openai',
    modelType: 'chat',
    endpoint: '',
    apiKey: '',
    maxTokens: 4096,
    temperature: 0.7,
    enabled: true
});

const providerOptions = ref([
    { label: 'OpenAI', value: 'openai' },
    { label: 'Anthropic', value: 'anthropic' },
    { label: 'Azure OpenAI', value: 'azure' },
    { label: 'Local', value: 'local' }
]);

const modelTypeOptions = ref([
    { label: 'Chat', value: 'chat' },
    { label: 'Embedding', value: 'embedding' },
    { label: 'Completion', value: 'completion' }
]);

function loadModels() {
    loading.value = true;
    listModels()
        .then((r) => {
            models.value = r.data || [];
        })
        .finally(() => {
            loading.value = false;
        });
}

onMounted(loadModels);

function openCreateDialog() {
    isEditing.value = false;
    formData.value = {
        name: '',
        provider: 'openai',
        modelType: 'chat',
        endpoint: '',
        apiKey: '',
        maxTokens: 4096,
        temperature: 0.7,
        enabled: true
    };
    showDialog.value = true;
}

function openEditDialog(model) {
    isEditing.value = true;
    selectedModel.value = model;
    formData.value = { ...model };
    showDialog.value = true;
}

function handleSave() {
    const savePromise = isEditing.value ? updateModel(selectedModel.value.id, formData.value) : createModel(formData.value);

    savePromise
        .then(() => {
            toast.add({
                severity: 'success',
                summary: isEditing.value ? t('aiModel.updated') : t('aiModel.created'),
                life: 3000
            });
            showDialog.value = false;
            loadModels();
        })
        .catch((e) => {
            toast.add({
                severity: 'error',
                summary: t('aiModel.saveFailed'),
                detail: e.message,
                life: 3000
            });
        });
}

function handleDelete(model) {
    if (!confirm(t('aiModel.confirmDelete', { name: model.name }))) return;
    deleteModel(model.id)
        .then(() => {
            toast.add({
                severity: 'success',
                summary: t('aiModel.deleted'),
                life: 3000
            });
            loadModels();
        })
        .catch((e) => {
            toast.add({
                severity: 'error',
                summary: t('aiModel.deleteFailed'),
                detail: e.message,
                life: 3000
            });
        });
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-medium text-2xl mb-6">{{ t('aiModel.title') }}</div>

        <Toolbar class="mb-4">
            <template #start>
                <Button :label="t('aiModel.addModel')" icon="pi pi-plus" severity="primary" @click="openCreateDialog" />
            </template>
            <template #end>
                <Button icon="pi pi-refresh" severity="secondary" text rounded @click="loadModels" />
            </template>
        </Toolbar>

        <DataTable :value="models" :loading="loading" paginator :rows="10" :rowsPerPageOptions="[10, 25, 50]" sortField="name" :sortOrder="1">
            <Column field="name" :header="t('aiModel.colName')" sortable style="min-width: 200px">
                <template #body="{ data }">
                    <span class="font-medium">{{ data.name }}</span>
                </template>
            </Column>
            <Column field="provider" :header="t('aiModel.colProvider')" sortable style="min-width: 120px" />
            <Column field="modelType" :header="t('aiModel.colType')" sortable style="min-width: 120px" />
            <Column field="maxTokens" :header="t('aiModel.colMaxTokens')" sortable style="min-width: 100px" />
            <Column field="temperature" :header="t('aiModel.colTemperature')" sortable style="min-width: 100px" />
            <Column field="enabled" :header="t('aiModel.colEnabled')" sortable style="min-width: 100px">
                <template #body="{ data }">
                    <Tag :value="data.enabled ? t('aiModel.enabled') : t('aiModel.disabled')" :severity="data.enabled ? 'success' : 'warn'" rounded />
                </template>
            </Column>
            <Column :header="t('aiModel.colActions')" style="min-width: 100px">
                <template #body="{ data }">
                    <div class="flex gap-1">
                        <Button icon="pi pi-pencil" severity="info" text rounded size="small" @click="openEditDialog(data)" />
                        <Button icon="pi pi-trash" severity="danger" text rounded size="small" @click="handleDelete(data)" />
                    </div>
                </template>
            </Column>
        </DataTable>

        <Dialog v-model:visible="showDialog" :header="isEditing ? t('aiModel.editModel') : t('aiModel.addModel')" modal style="width: 500px">
            <div class="flex flex-col gap-4">
                <div>
                    <label class="block font-medium mb-2">{{ t('aiModel.name') }}</label>
                    <InputText v-model="formData.name" class="w-full" :disabled="isEditing" />
                </div>
                <div>
                    <label class="block font-medium mb-2">{{ t('aiModel.provider') }}</label>
                    <Dropdown v-model="formData.provider" :options="providerOptions" optionLabel="label" optionValue="value" class="w-full" />
                </div>
                <div>
                    <label class="block font-medium mb-2">{{ t('aiModel.modelType') }}</label>
                    <Dropdown v-model="formData.modelType" :options="modelTypeOptions" optionLabel="label" optionValue="value" class="w-full" />
                </div>
                <div>
                    <label class="block font-medium mb-2">{{ t('aiModel.endpoint') }}</label>
                    <InputText v-model="formData.endpoint" class="w-full" placeholder="https://api.openai.com/v1" />
                </div>
                <div>
                    <label class="block font-medium mb-2">{{ t('aiModel.apiKey') }}</label>
                    <InputText v-model="formData.apiKey" type="password" class="w-full" />
                </div>
                <div class="grid grid-cols-2 gap-4">
                    <div>
                        <label class="block font-medium mb-2">{{ t('aiModel.maxTokens') }}</label>
                        <InputNumber v-model="formData.maxTokens" class="w-full" />
                    </div>
                    <div>
                        <label class="block font-medium mb-2">{{ t('aiModel.temperature') }}</label>
                        <InputNumber v-model="formData.temperature" class="w-full" :minFractionDigits="1" :maxFractionDigits="1" />
                    </div>
                </div>
                <div class="flex items-center gap-2">
                    <Checkbox v-model="formData.enabled" :binary="true" inputId="enabled" />
                    <label for="enabled">{{ t('aiModel.enabled') }}</label>
                </div>
            </div>
            <template #footer>
                <Button :label="t('aiModel.cancel')" severity="secondary" text @click="showDialog = false" />
                <Button :label="t('aiModel.save')" severity="primary" @click="handleSave" />
            </template>
        </Dialog>
    </div>
</template>

<style lang="scss" scoped></style>
