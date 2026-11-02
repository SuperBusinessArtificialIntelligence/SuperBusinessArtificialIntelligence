<script setup>
import { ref, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { FormService } from '@/service/FormService';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const formSchema = ref(null);
const loading = ref(true);
const saving = ref(false);
const activeTab = ref('basic');
const categoryOptions = ref([]);

const methodOptions = [
    { label: 'POST', value: 'POST' },
    { label: 'PUT', value: 'PUT' },
    { label: 'PATCH', value: 'PATCH' }
];

onMounted(async () => {
    const id = route.params.id;
    const [form, types] = await Promise.all([FormService.getFormById(id), FormService.getFormTypes()]);
    if (form) {
        formSchema.value = form;
    }
    categoryOptions.value = types.map((t) => ({ label: t.name, value: t.id }));
    loading.value = false;
});

async function saveSettings() {
    if (!formSchema.value) return;
    saving.value = true;
    try {
        await FormService.saveForm(formSchema.value);
        toast.add({ severity: 'success', summary: t('form.settings.saveSuccess'), detail: t('form.settings.saveDetail'), life: 2000 });
    } catch (e) {
        toast.add({ severity: 'error', summary: t('form.settings.saveFailed'), detail: e.message, life: 3000 });
    }
    saving.value = false;
}
</script>

<template>
    <div v-if="loading" class="flex items-center justify-center py-8">
        <i class="pi pi-spin pi-spinner text-3xl text-primary-500"></i>
    </div>

    <div v-else-if="!formSchema" class="text-center py-8 text-surface-400">
        <p>{{ t('form.common.formNotFound') }}</p>
    </div>

    <div v-else class="card mx-auto" style="max-width: 900px">
        <div class="flex items-center justify-between mb-6">
            <h2 class="m-0">{{ formSchema.name }} - {{ t('form.settings.title') }}</h2>
            <div class="flex gap-2">
                <Button :label="t('form.settings.saveSettings')" icon="pi pi-save" :loading="saving" @click="saveSettings" />
                <Button :label="t('form.common.backDesigner')" icon="pi pi-arrow-left" severity="secondary" text @click="router.push({ name: 'form-designer', params: { id: formSchema.id } })" />
            </div>
        </div>

        <div class="flex gap-1 mb-6">
            <Button :label="t('form.settings.tabBasic')" icon="pi pi-cog" :text="activeTab !== 'basic'" :severity="activeTab === 'basic' ? 'primary' : 'secondary'" @click="activeTab = 'basic'" />
            <Button :label="t('form.settings.tabFlow')" icon="pi pi-sitemap" :text="activeTab !== 'workflow'" :severity="activeTab === 'workflow' ? 'primary' : 'secondary'" @click="activeTab = 'workflow'" />
            <Button :label="t('form.settings.tabIntegration')" icon="pi pi-link" :text="activeTab !== 'integration'" :severity="activeTab === 'integration' ? 'primary' : 'secondary'" @click="activeTab = 'integration'" />
            <Button :label="t('form.settings.tabPermission')" icon="pi pi-lock" :text="activeTab !== 'permission'" :severity="activeTab === 'permission' ? 'primary' : 'secondary'" @click="activeTab = 'permission'" />
        </div>

        <div v-if="activeTab === 'basic'" class="flex flex-col gap-4">
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                    <label class="block font-medium mb-1">{{ t('form.common.formName') }}</label>
                    <InputText v-model="formSchema.name" fluid />
                </div>
                <div>
                    <label class="block font-medium mb-1">{{ t('form.common.formCode') }}</label>
                    <InputText v-model="formSchema.code" fluid />
                </div>
            </div>
            <div>
                <label class="block font-medium mb-1">{{ t('form.common.category') }}</label>
                <Select v-model="formSchema.category" :options="categoryOptions" optionLabel="label" optionValue="value" fluid />
            </div>
            <div>
                <label class="block font-medium mb-1">{{ t('form.settings.desc') }}</label>
                <Textarea v-model="formSchema.description" rows="3" fluid />
            </div>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                    <label class="block font-medium mb-1">{{ t('form.settings.layoutCols') }}</label>
                    <Select v-model="formSchema.layout.columns" :options="[1, 2, 3]" fluid />
                </div>
                <div>
                    <label class="block font-medium mb-1">{{ t('form.settings.labelPos') }}</label>
                    <Select
                        v-model="formSchema.layout.labelPosition"
                        :options="[
                            { label: t('form.settings.labelTop'), value: 'top' },
                            { label: t('form.settings.labelLeft'), value: 'left' },
                            { label: t('form.settings.labelRight'), value: 'right' }
                        ]"
                        optionLabel="label"
                        optionValue="value"
                        fluid
                    />
                </div>
            </div>
        </div>

        <div v-if="activeTab === 'workflow'" class="flex flex-col gap-4">
            <div class="flex items-center gap-2">
                <ToggleSwitch v-model="formSchema.workflow.enabled" />
                <label>{{ t('form.settings.flowEnabled') }}</label>
            </div>

            <div v-if="formSchema.workflow.enabled" class="flex flex-col gap-4">
                <div>
                    <label class="block font-medium mb-1">{{ t('form.settings.flowNodes') }}</label>
                    <Textarea v-model="formSchema.workflow.config" rows="6" :placeholder="t('form.settings.flowNodesHint')" fluid />
                </div>
                <p class="text-sm text-surface-400">{{ t('form.settings.flowDesignerLater') }}</p>
            </div>
        </div>

        <div v-if="activeTab === 'integration'" class="flex flex-col gap-4">
            <div>
                <label class="block font-medium mb-1">{{ t('form.settings.integrationType') }}</label>
                <Select
                    v-model="formSchema.integration.type"
                    :options="[
                        { label: 'REST API', value: 'rest' },
                        { label: 'Webhook', value: 'webhook' }
                    ]"
                    optionLabel="label"
                    optionValue="value"
                    fluid
                />
            </div>
            <div>
                <label class="block font-medium mb-1">{{ t('form.settings.apiUrl') }}</label>
                <InputText v-model="formSchema.integration.endpoint" placeholder="https://api.example.com/form/submit" fluid />
            </div>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                    <label class="block font-medium mb-1">{{ t('form.settings.apiMethod') }}</label>
                    <Select v-model="formSchema.integration.method" :options="methodOptions" optionLabel="label" optionValue="value" fluid />
                </div>
                <div>
                    <label class="block font-medium mb-1">{{ t('form.settings.apiHeaders') }}</label>
                    <InputText v-model="formSchema.integration.headers" placeholder='{"Authorization": "Bearer xxx"}' fluid />
                </div>
            </div>
            <div>
                <label class="block font-medium mb-1">{{ t('form.settings.fieldMapping') }}</label>
                <Textarea v-model="formSchema.integration.mapping" rows="4" placeholder='{"fieldName": "$fieldId"}' fluid />
            </div>
        </div>

        <div v-if="activeTab === 'permission'" class="flex flex-col gap-4">
            <div v-for="perm in ['view', 'create', 'edit', 'delete', 'export']" :key="perm" class="flex items-center gap-4">
                <label class="block font-medium w-20 capitalize">{{ perm }}</label>
                <InputTags v-model="formSchema.permissions[perm]" :placeholder="t('form.settings.rolesHint')" fluid />
                <small class="text-surface-400">{{ t('form.settings.roles') }}</small>
            </div>
        </div>
    </div>
</template>
