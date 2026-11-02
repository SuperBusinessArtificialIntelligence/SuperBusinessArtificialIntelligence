<script setup>
import { ref, onMounted, computed, provide } from 'vue';
import { t } from '@/i18n';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { FormService } from '@/service/FormService';
import FormFieldPalette from '@/components/forms/FormFieldPalette.vue';
import FormCanvas from '@/components/forms/FormCanvas.vue';
import FormFieldConfig from '@/components/forms/FormFieldConfig.vue';
import FormPreviewRenderer from '@/components/forms/FormPreviewRenderer.vue';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const formSchema = ref(null);
const selectedFieldId = ref(null);
const loading = ref(true);
const saving = ref(false);
const previewMode = ref(false);
const previewRenderer = ref(null);

const formId = computed(() => route.params.id);

provide('updateFormField', (fieldId, updater) => {
    if (!formSchema.value) return;
    const field = findFieldById(formSchema.value.fields, fieldId);
    if (field) {
        updater(field);
        markDirty();
    }
});

function findFieldById(fields, id) {
    for (const f of fields) {
        if (f.id === id) return f;
        if (f.type === 'table' && f.props?.cells) {
            for (const row of f.props.cells) {
                for (const cell of row) {
                    if (cell.field && cell.field.id === id) return cell.field;
                }
            }
        }
        if ((f.type === 'grid' || f.type === 'subformDesigner') && f.props?.children) {
            const found = findFieldById(f.props.children, id);
            if (found) return found;
        }
    }
    return null;
}

const selectedField = computed(() => {
    if (!selectedFieldId.value || !formSchema.value) return null;
    return findFieldById(formSchema.value.fields, selectedFieldId.value);
});

const allFields = computed(() => {
    if (!formSchema.value) return [];
    const result = [...formSchema.value.fields];
    for (const f of formSchema.value.fields) {
        if (f.type === 'table' && f.props?.cells) {
            for (const row of f.props.cells) {
                for (const cell of row) {
                    if (cell.field) result.push(cell.field);
                }
            }
        }
        if ((f.type === 'grid' || f.type === 'subformDesigner') && f.props?.children) {
            result.push(...f.props.children);
        }
    }
    return result;
});

onMounted(async () => {
    try {
        if (formId.value) {
            let form = await FormService.getFormById(formId.value);
            if (!form) {
                form = FormService.createForm({
                    id: formId.value,
                    name: formId.value === 'form_demo' ? '示例表单' : t('form.common.unnamed'),
                    code: formId.value,
                    description: formId.value === 'form_demo' ? '这是一个示例表单，您可以在此体验表单设计器的全部功能' : ''
                });
                if (formId.value === 'form_demo') {
                    const demoFields = [FormService.createField('text'), FormService.createField('select'), FormService.createField('date'), FormService.createField('table'), FormService.createField('textarea')];
                    demoFields.forEach((f, i) => {
                        f.sort = i;
                        if (f.type === 'table') {
                            f.label = '';
                            f.props.headerRow = true;
                            f.props.bordered = true;
                            f.props.rows = 4;
                            f.props.cols = 3;
                            f.props.cells = [
                                [{ label: '产品名称' }, { label: '数量' }, { label: '单价' }],
                                [{ label: '产品A' }, { label: '2' }, { label: '¥1,200' }],
                                [{ label: '产品B' }, { label: '1' }, { label: '¥3,500' }],
                                [{ label: '产品C' }, { label: '5' }, { label: '¥800' }]
                            ];
                            return;
                        }
                        f.label = ['客户姓名', '意向产品', '联系日期', '备注'][i >= 4 ? i - 1 : i];
                        f.name = ['customer_name', 'product', 'contact_date', 'remark'][i >= 4 ? i - 1 : i];
                        f.placeholder = ['请输入客户姓名', '请选择产品', '请选择日期', '请输入备注'][i >= 4 ? i - 1 : i];
                        f.required = i < 2;
                        if (f.type === 'select')
                            f.props.options = [
                                { label: '产品A', value: 'A' },
                                { label: '产品B', value: 'B' },
                                { label: '产品C', value: 'C' }
                            ];
                        if (f.type === 'textarea') f.props.rows = 3;
                    });
                    form.fields = demoFields;
                    await FormService.saveForm(form);
                }
            }
            formSchema.value = form;
        }
    } catch (e) {
        console.error('Failed to load form', e);
        toast.add({ severity: 'error', summary: t('form.common.loadFailed'), detail: t('form.common.loadFailedMsg'), life: 3000 });
    }
    loading.value = false;
});

function addField(field) {
    if (!formSchema.value) return;
    field.sort = formSchema.value.fields.length;
    formSchema.value.fields.push(field);
    selectedFieldId.value = field.id;
    markDirty();
}

function selectField(fieldId) {
    selectedFieldId.value = fieldId;
}

function updateFieldInCells(fields, id, updated) {
    for (const f of fields) {
        if (f.type === 'table' && f.props?.cells) {
            for (const row of f.props.cells) {
                for (const cell of row) {
                    if (cell.field && cell.field.id === id) {
                        cell.field = updated;
                        return true;
                    }
                }
            }
        }
        if ((f.type === 'grid' || f.type === 'subformDesigner') && f.props?.children) {
            const idx = f.props.children.findIndex((c) => c.id === id);
            if (idx >= 0) {
                f.props.children[idx] = updated;
                return true;
            }
        }
    }
    return false;
}

function updateField(updatedField) {
    if (!formSchema.value) return;
    const index = formSchema.value.fields.findIndex((f) => f.id === updatedField.id);
    if (index >= 0) {
        formSchema.value.fields[index] = updatedField;
        markDirty();
    } else if (updateFieldInCells(formSchema.value.fields, updatedField.id, updatedField)) {
        markDirty();
    }
}

function deleteFieldFromCells(fields, id) {
    for (const f of fields) {
        if (f.type === 'table' && f.props?.cells) {
            for (const row of f.props.cells) {
                for (const cell of row) {
                    if (cell.field && cell.field.id === id) {
                        cell.field = null;
                        return true;
                    }
                }
            }
        }
        if ((f.type === 'grid' || f.type === 'subformDesigner') && f.props?.children) {
            const idx = f.props.children.findIndex((c) => c.id === id);
            if (idx >= 0) {
                f.props.children.splice(idx, 1);
                return true;
            }
        }
    }
    return false;
}

function deleteField(fieldId) {
    if (!formSchema.value) return;
    const isTopLevel = formSchema.value.fields.some((f) => f.id === fieldId);
    if (isTopLevel) {
        formSchema.value.fields = formSchema.value.fields.filter((f) => f.id !== fieldId);
    } else {
        deleteFieldFromCells(formSchema.value.fields, fieldId);
    }
    if (selectedFieldId.value === fieldId) {
        selectedFieldId.value = null;
    }
    markDirty();
}

function updateFields(fields) {
    formSchema.value.fields = fields;
    markDirty();
}

function reorderFields({ dragId, dropIndex }) {
    const fields = [...formSchema.value.fields];
    const dragIndex = fields.findIndex((f) => f.id === dragId);
    if (dragIndex < 0) return;
    const [moved] = fields.splice(dragIndex, 1);
    fields.splice(dropIndex, 0, moved);
    fields.forEach((f, i) => (f.sort = i));
    formSchema.value.fields = fields;
    markDirty();
}

const isDirty = ref(false);
function markDirty() {
    isDirty.value = true;
}

const importDialogVisible = ref(false);
const importJsonText = ref('');

function exportJson() {
    if (!formSchema.value) return;
    const clone = JSON.parse(JSON.stringify(formSchema.value));
    const blob = new Blob([JSON.stringify(clone, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = (clone.code || clone.name || 'form') + '_schema.json';
    a.click();
    URL.revokeObjectURL(url);
    toast.add({ severity: 'success', summary: t('form.designer.exportSuccess'), detail: t('form.designer.exportDetail'), life: 2000 });
}

async function importJson() {
    if (!formSchema.value) return;
    try {
        const parsed = JSON.parse(importJsonText.value);
        if (parsed.fields && Array.isArray(parsed.fields)) {
            formSchema.value.fields = parsed.fields.map((f, i) => ({ ...f, sort: i }));
            formSchema.value.layout = parsed.layout || formSchema.value.layout;
            formSchema.value.conditions = parsed.conditions || [];
            importDialogVisible.value = false;
            importJsonText.value = '';
            markDirty();
            toast.add({ severity: 'success', summary: t('form.designer.importSuccess'), detail: t('form.designer.importDetail', { count: parsed.fields.length }), life: 2000 });
        } else {
            const fields = [];
            for (const key of Object.keys(parsed)) {
                const val = parsed[key];
                let type = 'text';
                let options = [];
                if (typeof val === 'number') {
                    type = 'number';
                } else if (typeof val === 'boolean') {
                    type = 'switch';
                } else if (Array.isArray(val)) {
                    type = 'select';
                    const unique = [...new Set(val.filter((v) => v != null))];
                    options = unique.map((v) => ({ label: String(v), value: v }));
                }
                const field = FormService.createField(type);
                field.name = key;
                field.label = key;
                if (options.length > 0) field.options = options;
                if (type === 'select') field.props.multiple = true;
                fields.push(field);
            }
            formSchema.value.fields = fields.map((f, i) => ({ ...f, sort: i }));
            importDialogVisible.value = false;
            importJsonText.value = '';
            markDirty();
            toast.add({ severity: 'success', summary: t('form.designer.importSuccess'), detail: t('form.designer.importDetail', { count: fields.length }), life: 2000 });
        }
    } catch (e) {
        toast.add({ severity: 'error', summary: t('form.designer.importFailed'), detail: t('form.designer.importFailedDetail', { msg: e.message }), life: 3000 });
    }
}

function clearFields() {
    formSchema.value.fields = [];
    selectedFieldId.value = null;
    markDirty();
    toast.add({ severity: 'info', summary: t('form.designer.clearSuccess'), detail: t('form.designer.clearDetail'), life: 2000 });
}

async function saveForm() {
    if (!formSchema.value) return;
    saving.value = true;
    try {
        await FormService.saveForm(formSchema.value);
        isDirty.value = false;
        toast.add({ severity: 'success', summary: t('form.designer.saveSuccess'), detail: t('form.designer.saveDetail'), life: 2000 });
    } catch (e) {
        toast.add({ severity: 'error', summary: t('form.designer.saveFailed'), detail: e.message, life: 3000 });
    }
    saving.value = false;
}

async function saveAndBack() {
    await saveForm();
    router.push({ name: 'form-list' });
}

function togglePreview() {
    previewMode.value = !previewMode.value;
    selectedFieldId.value = null;
}

async function testSubmit() {
    if (previewRenderer.value) {
        try {
            const data = await previewRenderer.value.onSubmit();
            toast.add({ severity: 'success', summary: t('form.common.submitSuccess'), detail: t('form.designer.submitDetail', { data: JSON.stringify(data) }), life: 5000 });
        } catch (e) {
            toast.add({ severity: 'error', summary: t('form.common.validateFailed'), detail: t('form.designer.validateDetail'), life: 3000 });
        }
    }
}

function onPaletteAddField(field) {
    addField(field);
}

function onCellDrop({ tableFieldId, row, col, fieldType, containerType }) {
    if (!formSchema.value) return;
    const containerField = formSchema.value.fields.find((f) => f.id === tableFieldId);
    if (!containerField) return;

    if (containerType === 'grid') {
        const newField = FormService.createField(fieldType);
        newField.label = fieldType;
        newField.name = '';
        if (!containerField.props) containerField.props = {};
        if (!containerField.props.children) containerField.props.children = [];
        containerField.props.children.push(newField);
        selectedFieldId.value = newField.id;
        markDirty();
        return;
    }

    if (!containerField.props?.cells?.[row]?.[col]) return;
    const newField = FormService.createField(fieldType);
    newField.label = '';
    newField.name = '';
    containerField.props.cells[row][col].field = newField;
    selectedFieldId.value = newField.id;
    markDirty();
}

function onUpdateFormSchema(updated) {
    formSchema.value = updated;
    markDirty();
}

const statusSeverityMap = { draft: 'info', developing: 'warn', testing: 'warn', published: 'success', archived: 'contrast' };
const statusOptions = [
    { label: t('form.common.draft'), value: 'draft' },
    { label: t('form.common.developing'), value: 'developing' },
    { label: t('form.common.testing'), value: 'testing' },
    { label: t('form.common.published'), value: 'published' },
    { label: t('form.common.archived'), value: 'archived' }
];
</script>

<template>
    <div v-if="loading" class="flex items-center justify-center py-8">
        <i class="pi pi-spin pi-spinner text-3xl text-primary-500"></i>
    </div>

    <div v-else-if="!formSchema" class="flex flex-col items-center justify-center py-8 text-surface-400">
        <i class="pi pi-exclamation-circle text-3xl mb-2"></i>
        <p>{{ t('form.designer.loadFailed') }}</p>
        <Button :label="t('form.designer.backList')" icon="pi pi-arrow-left" severity="secondary" text class="mt-2" @click="router.push({ name: 'form-list' })" />
    </div>

    <div v-else-if="formSchema" class="form-designer">
        <div class="designer-toolbar flex items-center justify-between px-4 py-2 bg-surface-card border-b border-surface-200 dark:border-surface-700">
            <div class="flex items-center gap-3">
                <Button icon="pi pi-arrow-left" text rounded severity="secondary" @click="router.push({ name: 'form-list' })" v-tooltip.right="t('form.designer.backList')" />
                <div class="flex flex-col">
                    <div class="flex items-center gap-2">
                        <InputText v-model="formSchema.name" :placeholder="t('form.designer.formName')" class="font-semibold text-lg" style="width: 250px" @input="markDirty" />
                        <Select v-model="formSchema.status" :options="statusOptions" optionLabel="label" optionValue="value" size="small" style="width: 100px" @change="markDirty">
                            <template #value="slotProps">
                                <Tag v-if="slotProps.value" :value="slotProps.value" :severity="statusSeverityMap[slotProps.value]" />
                            </template>
                        </Select>
                    </div>
                    <span class="text-xs text-surface-400">{{ formSchema.code }} | {{ formSchema.fields?.length || 0 }} {{ t('form.designer.fieldCountSuffix') }}</span>
                </div>
            </div>

            <div class="flex items-center gap-2">
                <Button icon="pi pi-upload" severity="secondary" text v-tooltip.bottom="t('form.designer.importJson')" @click="importDialogVisible = true" />
                <Button icon="pi pi-download" severity="secondary" text v-tooltip.bottom="t('form.designer.exportJson')" @click="exportJson" />
                <Button icon="pi pi-trash" severity="danger" text v-tooltip.bottom="t('form.designer.clearFields')" @click="clearFields" />
                <Button :icon="previewMode ? 'pi pi-pencil' : 'pi pi-eye'" :label="previewMode ? t('form.designer.editMode') : t('form.designer.previewMode')" :severity="previewMode ? 'warn' : 'secondary'" text @click="togglePreview" />
                <Button icon="pi pi-save" :label="t('form.common.save')" severity="primary" :loading="saving" @click="saveForm" />
                <Button icon="pi pi-check" :label="t('form.designer.saveAndBack')" severity="secondary" text @click="saveAndBack" />
            </div>

            <Dialog v-model:visible="importDialogVisible" :header="t('form.designer.importJson')" :modal="true" :style="{ width: '600px' }" :closable="true">
                <div class="flex flex-col gap-3">
                    <p class="text-sm text-surface-500">{{ t('form.designer.importJsonMsg') }}</p>
                    <Textarea v-model="importJsonText" rows="12" placeholder='{&#10;  "fields": [...],&#10;  "layout": {...},&#10;  "conditions": [...]&#10;}' fluid />
                </div>
                <template #footer>
                    <Button :label="t('form.common.cancel')" severity="secondary" text @click="importDialogVisible = false" />
                    <Button :label="t('form.designer.import')" icon="pi pi-upload" @click="importJson" />
                </template>
            </Dialog>
        </div>

        <div class="designer-body" v-if="!previewMode">
            <div class="designer-left">
                <FormFieldPalette @add-field="onPaletteAddField" />
            </div>

            <div class="designer-center">
                <FormCanvas :formSchema="formSchema" :selectedFieldId="selectedFieldId" @add-field="addField" @select-field="selectField" @update-fields="updateFields" @reorder-fields="reorderFields" @cell-drop="onCellDrop" />
            </div>

            <div class="designer-right">
                <FormFieldConfig :field="selectedField" :allFields="allFields" :formSchema="formSchema" @update-field="updateField" @delete-field="deleteField" @update-form-schema="onUpdateFormSchema" />
            </div>
        </div>

        <div class="designer-body preview-body" v-else>
            <div class="preview-container mx-auto" style="max-width: 800px">
                <div class="card">
                    <div class="flex items-center justify-between mb-4">
                        <h2 class="m-0">{{ formSchema.name || t('form.common.unnamed') }}</h2>
                        <Button :label="t('form.designer.testSubmit')" icon="pi pi-send" @click="testSubmit" />
                    </div>
                    <FormPreviewRenderer ref="previewRenderer" :formSchema="formSchema" />
                </div>
            </div>
        </div>
    </div>
</template>

<style scoped>
.form-designer {
    display: flex;
    flex-direction: column;
    height: calc(100vh - 120px);
}
.designer-toolbar {
    flex-shrink: 0;
}
.designer-body {
    display: flex;
    flex: 1;
    overflow: hidden;
}
.designer-left {
    width: 260px;
    flex-shrink: 0;
    border-right: 1px solid var(--surface-border);
    background: var(--surface-card);
    overflow-y: auto;
}
.designer-center {
    flex: 1;
    overflow-y: auto;
    background: var(--surface-ground);
}
.designer-right {
    width: 320px;
    flex-shrink: 0;
    border-left: 1px solid var(--surface-border);
    background: var(--surface-card);
    overflow-y: auto;
}
.preview-body {
    background: var(--surface-ground);
    padding: 2rem;
    overflow-y: auto;
}
.preview-container {
    width: 100%;
}

@media (max-width: 1024px) {
    .designer-left {
        width: 200px;
    }
    .designer-right {
        width: 260px;
    }
}
@media (max-width: 768px) {
    .designer-left,
    .designer-right {
        display: none;
    }
}
</style>
