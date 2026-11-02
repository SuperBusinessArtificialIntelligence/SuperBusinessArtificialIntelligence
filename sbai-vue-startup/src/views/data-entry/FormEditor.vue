<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { createForm, getForm } from '@/api/dataEntry';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const isEdit = computed(() => route.path.includes('edit'));
const formId = computed(() => route.params.id);

const form = ref({
    name: '',
    description: '',
    datasourceId: null,
    targetTable: '',
    schemaJson: ''
});
const fields = ref([]);
const saving = ref(false);
const previewMode = ref(false);

const fieldTypes = [
    { label: 'Text', value: 'text' },
    { label: 'Number', value: 'number' },
    { label: 'Date', value: 'date' },
    { label: 'Email', value: 'email' },
    { label: 'Textarea', value: 'textarea' },
    { label: 'Select', value: 'select' },
    { label: 'Checkbox', value: 'checkbox' }
];

onMounted(async () => {
    if (isEdit.value && formId.value) {
        try {
            const r = await getForm(formId.value);
            if (r.data?.data) {
                form.value = r.data.data;
                if (form.value.schemaJson) {
                    try {
                        fields.value = JSON.parse(form.value.schemaJson).fields || [];
                    } catch {
                        fields.value = [];
                    }
                }
            }
        } catch (e) {
            toast.add({ severity: 'error', summary: t('common.error'), detail: e.message, life: 3000 });
        }
    }
});

function addField() {
    fields.value.push({
        name: '',
        type: 'text',
        label: '',
        required: false,
        defaultValue: '',
        options: []
    });
}

function removeField(index) {
    fields.value.splice(index, 1);
}

function moveField(index, direction) {
    const newIndex = index + direction;
    if (newIndex < 0 || newIndex >= fields.value.length) return;
    const temp = fields.value[index];
    fields.value[index] = fields.value[newIndex];
    fields.value[newIndex] = temp;
}

function addOption(field) {
    if (!field.options) field.options = [];
    field.options.push({ label: '', value: '' });
}

function removeOption(field, index) {
    field.options.splice(index, 1);
}

async function save() {
    if (!form.value.name) {
        toast.add({ severity: 'warn', summary: t('dataEntry.formName'), detail: t('dataEntry.formNamePlaceholder'), life: 3000 });
        return;
    }

    saving.value = true;
    try {
        form.value.schemaJson = JSON.stringify({ fields: fields.value });
        await createForm(form.value);
        toast.add({ severity: 'success', summary: t('dataEntry.saveForm'), life: 2000 });
        router.push('/data-entry');
    } catch (e) {
        toast.add({ severity: 'error', summary: t('common.error'), detail: e.message, life: 3000 });
    } finally {
        saving.value = false;
    }
}

function goBack() {
    router.push('/data-entry');
}
</script>

<template>
    <div>
        <div class="card">
            <Toolbar class="mb-4">
                <template #start>
                    <Button icon="pi pi-arrow-left" text rounded severity="secondary" @click="goBack" v-tooltip.right="t('dataEntry.title')" />
                    <h2 class="m-0 ml-3 text-lg font-semibold">{{ isEdit ? t('dataEntry.editForm') : t('dataEntry.createForm') }}</h2>
                </template>
                <template #end>
                    <div class="flex gap-2">
                        <Button :icon="previewMode ? 'pi pi-pencil' : 'pi pi-eye'" :label="previewMode ? t('dataEntry.formFields') : t('dataEntry.preview')" :severity="previewMode ? 'warn' : 'secondary'" text @click="previewMode = !previewMode" />
                        <Button icon="pi pi-save" :label="t('dataEntry.saveForm')" :loading="saving" @click="save" />
                    </div>
                </template>
            </Toolbar>

            <div class="grid grid-cols-12 gap-6">
                <div class="col-span-12 lg:col-span-8">
                    <div v-if="!previewMode">
                        <div class="p-fluid">
                            <div class="field mb-4">
                                <label class="block text-sm font-medium mb-1">{{ t('dataEntry.formName') }} *</label>
                                <InputText v-model="form.name" :placeholder="t('dataEntry.formNamePlaceholder')" />
                            </div>
                            <div class="field mb-4">
                                <label class="block text-sm font-medium mb-1">{{ t('dataEntry.description') }}</label>
                                <Textarea v-model="form.description" rows="2" />
                            </div>
                            <div class="grid grid-cols-2 gap-4 mb-4">
                                <div class="field">
                                    <label class="block text-sm font-medium mb-1">{{ t('dataEntry.targetDatasource') }}</label>
                                    <InputNumber v-model="form.datasourceId" :min="1" class="w-full" />
                                </div>
                                <div class="field">
                                    <label class="block text-sm font-medium mb-1">{{ t('dataEntry.targetTable') }}</label>
                                    <InputText v-model="form.targetTable" placeholder="table_name" />
                                </div>
                            </div>
                        </div>

                        <Divider />

                        <div class="flex items-center justify-between mb-3">
                            <h3 class="m-0">{{ t('dataEntry.formFields') }}</h3>
                            <Button :label="t('dataEntry.addField')" icon="pi pi-plus" size="small" @click="addField" />
                        </div>

                        <div v-if="fields.length === 0" class="text-center py-8 text-surface-400 border-2 border-dashed border-surface-200 border-round">
                            <i class="pi pi-inbox text-3xl mb-2 block"></i>
                            <p>{{ t('dataEntry.noFieldsYet') }}</p>
                        </div>

                        <div v-for="(field, i) in fields" :key="i" class="mb-3 p-3 border-round surface-ground">
                            <div class="flex gap-3 items-center mb-2">
                                <Button icon="pi pi-chevron-up" text rounded size="small" @click="moveField(i, -1)" :disabled="i === 0" />
                                <Button icon="pi pi-chevron-down" text rounded size="small" @click="moveField(i, 1)" :disabled="i === fields.length - 1" />
                                <InputText v-model="field.label" :placeholder="t('dataEntry.displayLabel')" class="flex-1" />
                                <InputText v-model="field.name" :placeholder="t('dataEntry.fieldName')" class="flex-1" />
                                <Select v-model="field.type" :options="fieldTypes" optionLabel="label" optionValue="value" class="w-7rem" />
                                <ToggleButton v-model="field.required" :onLabel="t('dataEntry.required')" :offLabel="t('dataEntry.optional')" />
                                <Button icon="pi pi-trash" text rounded severity="danger" @click="removeField(i)" />
                            </div>
                            <div v-if="field.type === 'select'" class="ml-8 mt-2">
                                <label class="block text-xs text-surface-500 mb-1">Options</label>
                                <div v-for="(opt, oi) in field.options" :key="oi" class="flex gap-2 mb-1">
                                    <InputText v-model="opt.label" placeholder="Label" class="flex-1" />
                                    <InputText v-model="opt.value" placeholder="Value" class="flex-1" />
                                    <Button icon="pi pi-times" text rounded size="small" severity="danger" @click="removeOption(field, oi)" />
                                </div>
                                <Button icon="pi pi-plus" label="Add Option" text size="small" @click="addOption(field)" />
                            </div>
                            <div v-if="field.type !== 'select' && field.type !== 'checkbox'" class="ml-8 mt-2">
                                <InputText v-model="field.defaultValue" placeholder="Default value" style="width: 200px" />
                            </div>
                        </div>
                    </div>

                    <div v-else>
                        <div class="mb-4">
                            <h3 class="mb-2">{{ t('dataEntry.preview') }}</h3>
                            <p class="text-sm text-surface-500">{{ form.name || t('dataEntry.formName') }}</p>
                        </div>
                        <div v-if="fields.length === 0" class="text-center py-8 text-surface-400">
                            <p>{{ t('dataEntry.noFieldsYet') }}</p>
                        </div>
                        <div v-else class="grid grid-cols-12 gap-4">
                            <div v-for="f in fields" :key="f.name" class="col-span-12 md:col-span-6">
                                <label class="block text-sm mb-1 font-medium">
                                    {{ f.label || f.name }}
                                    <span v-if="f.required" class="text-red-500">*</span>
                                </label>
                                <InputText v-if="f.type === 'text' || f.type === 'email'" class="w-full" disabled :placeholder="f.label || f.name" />
                                <InputNumber v-else-if="f.type === 'number'" class="w-full" disabled />
                                <Calendar v-else-if="f.type === 'date'" class="w-full" disabled />
                                <Textarea v-else-if="f.type === 'textarea'" class="w-full" disabled rows="2" />
                                <Select v-else-if="f.type === 'select'" :options="f.options || []" optionLabel="label" class="w-full" disabled />
                                <InputSwitch v-else-if="f.type === 'checkbox'" disabled />
                                <InputText v-else class="w-full" disabled />
                            </div>
                        </div>
                    </div>
                </div>

                <div class="col-span-12 lg:col-span-4">
                    <Panel :header="t('dataEntry.preview')">
                        <div v-if="fields.length === 0" class="text-center py-4 text-surface-400">
                            <p>{{ t('dataEntry.noFieldsYet') }}</p>
                        </div>
                        <div v-for="f in fields" :key="f.name" class="mb-3">
                            <label class="block text-sm mb-1">
                                {{ f.label || f.name }}
                                <span v-if="f.required" class="text-red-500">*</span>
                            </label>
                            <InputText v-if="f.type === 'text'" class="w-full" disabled :placeholder="f.label || f.name" />
                            <InputNumber v-else-if="f.type === 'number'" class="w-full" disabled />
                            <Calendar v-else-if="f.type === 'date'" class="w-full" disabled />
                            <Textarea v-else-if="f.type === 'textarea'" class="w-full" disabled rows="2" />
                            <Select v-else-if="f.type === 'select'" :options="f.options || []" optionLabel="label" class="w-full" disabled />
                            <InputSwitch v-else-if="f.type === 'checkbox'" disabled />
                            <InputText v-else class="w-full" disabled />
                        </div>
                        <Divider />
                        <div class="text-sm text-surface-500">
                            <p>
                                <strong>{{ t('dataEntry.formFields') }}:</strong> {{ fields.length }}
                            </p>
                            <p>
                                <strong>{{ t('dataEntry.required') }}:</strong> {{ fields.filter((f) => f.required).length }}
                            </p>
                        </div>
                    </Panel>
                </div>
            </div>
        </div>
    </div>
</template>
