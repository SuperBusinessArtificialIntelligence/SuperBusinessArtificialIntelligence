<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { FormService } from '@/service/FormService';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const formSchema = ref(null);
const loading = ref(true);
const dataLoading = ref(false);
const records = ref([]);
const totalRecords = ref(0);
const currentPage = ref(1);
const pageSize = ref(20);
const keyword = ref('');
const dialogVisible = ref(false);
const dialogTitle = ref('');
const viewMode = ref(false);
const isEdit = ref(false);
const formData = ref({});
const currentRecordId = ref(null);

function toSnakeCase(str) {
    if (!str) return str;
    return str.replace(/([a-z])([A-Z])/g, '$1_$2').toLowerCase();
}

function getDbFieldName(field) {
    const raw = field.name || field.id;
    return toSnakeCase(raw);
}

const columns = computed(() => {
    if (!formSchema.value) return [];
    const cols = [];
    const fields = formSchema.value.fields.filter((f) => !['divider', 'heading', 'html', 'table', 'subform'].includes(f.type));
    fields.slice(0, 6).forEach((f) => {
        cols.push({ field: getDbFieldName(f), header: f.label || f.name || f.type, type: f.type });
    });
    if (records.value.length > 0) {
        const sampleKeys = Object.keys(records.value[0]);
        if (sampleKeys.includes('create_by')) cols.push({ field: 'create_by', header: t('form.common.submitter'), type: 'text' });
        if (sampleKeys.includes('create_time')) cols.push({ field: 'create_time', header: t('form.common.submitTime'), type: 'text' });
    }
    return cols;
});

const mainFields = computed(() => {
    if (!formSchema.value) return [];
    return formSchema.value.fields.filter((f) => f.type !== 'table' && f.type !== 'subform');
});

function getCellValue(row, field) {
    const val = row[field];
    if (val === undefined || val === null) return '-';
    if (Array.isArray(val)) return val.join(', ');
    return String(val);
}

onMounted(async () => {
    const id = route.params.id;
    console.log('[FormDataList] onMounted, route id =', id);
    try {
        const form = await FormService.getFormById(id);
        console.log('[FormDataList] getFormById result:', form);
        if (form) {
            formSchema.value = form;
        }
    } catch (e) {
        console.error('[FormDataList] Failed to load form', e);
        toast.add({ severity: 'error', summary: t('form.common.loadFailed'), detail: t('form.common.loadFailedMsg'), life: 3000 });
    }
    loading.value = false;
    loadData();
});

async function loadData() {
    if (!formSchema.value) {
        console.warn('[FormDataList] loadData: formSchema is null, skip');
        return;
    }
    dataLoading.value = true;
    try {
        const { list, total } = await FormService.getFormDataList(formSchema.value.id, currentPage.value, pageSize.value);
        records.value = list;
        totalRecords.value = total;
    } catch (e) {
        console.error('[FormDataList] loadData failed', e);
    } finally {
        dataLoading.value = false;
    }
}

function onPage(event) {
    currentPage.value = event.page + 1;
    pageSize.value = event.rows;
    loadData();
}

function onSort() {
    loadData();
}

function handleSearch() {
    currentPage.value = 1;
    loadData();
}

function resetFormData() {
    const data = {};
    for (const f of mainFields.value) {
        const dbKey = getDbFieldName(f);
        if (f.type === 'checkbox') data[dbKey] = [];
        else if (f.type === 'switch') data[dbKey] = false;
        else if (f.type === 'rating') data[dbKey] = 0;
        else if (f.type === 'number') data[dbKey] = null;
        else if (f.type === 'date' || f.type === 'datetime' || f.type === 'time') data[dbKey] = null;
        else data[dbKey] = '';
    }
    return data;
}

function handleAdd() {
    isEdit.value = false;
    viewMode.value = false;
    currentRecordId.value = null;
    dialogTitle.value = t('form.data.newData');
    formData.value = resetFormData();
    dialogVisible.value = true;
}

function handleEdit(row) {
    isEdit.value = true;
    viewMode.value = false;
    currentRecordId.value = row.id;
    dialogTitle.value = t('form.data.editData');
    formData.value = {};
    const fields = mainFields.value;
    for (const f of fields) {
        const dbKey = getDbFieldName(f);
        const val = row[dbKey];
        if (f.type === 'checkbox') {
            formData.value[dbKey] = val ? (Array.isArray(val) ? val : String(val).split(',').filter(Boolean)) : [];
        } else {
            formData.value[dbKey] = val !== undefined ? val : '';
        }
    }
    dialogVisible.value = true;
}

function handleView(row) {
    router.push({ name: 'form-preview', params: { id: formSchema.value.id }, query: { recordId: row.id } });
}

async function handleSave() {
    let record;
    if (isEdit.value && currentRecordId.value) {
        record = { ...formData.value, id: currentRecordId.value };
    } else {
        record = { ...formData.value };
    }
    if (!viewMode.value) {
        await FormService.saveFormDataRecord(formSchema.value.id, record);
    }
    dialogVisible.value = false;
    loadData();
}

async function handleDelete(row) {
    if (!confirm(t('form.data.deleteConfirm'))) return;
    await FormService.deleteFormDataRecord(formSchema.value.id, row.id);
    toast.add({ severity: 'success', summary: t('form.common.deletedSuccess'), detail: t('form.data.deletedDetail'), life: 2000 });
    loadData();
}
</script>

<template>
    <div>
        <div class="card">
            <div v-if="loading" class="flex items-center justify-center py-8">
                <i class="pi pi-spin pi-spinner text-3xl text-primary-500"></i>
            </div>

            <div v-else-if="!formSchema" class="text-center py-8 text-surface-400">
                <p>{{ t('form.common.formNotFound') }}</p>
            </div>

            <template v-else>
                <div class="flex items-center justify-between mb-4">
                    <div>
                        <h2 class="m-0">{{ formSchema.name }} - {{ t('form.data.title') }}</h2>
                        <p class="text-surface-500 text-sm mt-1">{{ t('form.data.subtitle', { count: totalRecords }) }}</p>
                    </div>
                    <div class="flex gap-2">
                        <span class="p-input-icon-left">
                            <i class="pi pi-search" />
                            <InputText v-model="keyword" :placeholder="t('form.common.search') + '...'" @keyup.enter="handleSearch" />
                        </span>
                        <Button :label="t('form.common.add')" icon="pi pi-plus" severity="primary" @click="handleAdd" />
                        <Button :label="t('form.common.export')" icon="pi pi-download" severity="secondary" @click="$refs.dt.exportCSV()" />
                        <Button :label="t('form.common.backDesigner')" icon="pi pi-arrow-left" severity="secondary" text @click="router.push({ name: 'form-designer', params: { id: formSchema.id } })" />
                    </div>
                </div>

                <DataTable
                    ref="dt"
                    :value="records"
                    dataKey="id"
                    :loading="dataLoading"
                    :lazy="true"
                    :paginator="true"
                    :rows="pageSize"
                    :totalRecords="totalRecords"
                    :rowsPerPageOptions="[10, 20, 50]"
                    paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
                    :currentPageReportTemplate="t('form.common.total', { count: '{totalRecords}' })"
                    @page="onPage"
                    @sort="onSort"
                    :first="(currentPage - 1) * pageSize"
                    scrollable
                    scrollHeight="flex"
                >
                    <Column v-for="col in columns" :key="col.field" :field="col.field" :header="col.header" style="min-width: 8rem">
                        <template #body="slotProps">
                            {{ getCellValue(slotProps.data, col.field) }}
                        </template>
                    </Column>
                    <Column :header="t('form.common.actions')" style="min-width: 10rem" frozen alignFrozen="right">
                        <template #body="slotProps">
                            <Button icon="pi pi-eye" text rounded class="mr-1" v-tooltip.left="t('form.common.view')" @click="handleView(slotProps.data)" />
                            <Button icon="pi pi-pencil" text rounded class="mr-1" v-tooltip.left="t('form.common.edit')" @click="handleEdit(slotProps.data)" />
                            <Button icon="pi pi-trash" text rounded severity="danger" v-tooltip.left="t('form.common.delete')" @click="handleDelete(slotProps.data)" />
                        </template>
                    </Column>
                </DataTable>
            </template>
        </div>

        <Dialog v-model:visible="dialogVisible" :header="dialogTitle" :modal="true" :style="{ width: '700px' }" :closable="true">
            <div class="flex flex-col gap-4">
                <template v-for="item in mainFields" :key="item.id">
                    <div v-if="item.type === 'divider'" class="my-1">
                        <Divider v-if="item.props?.dashed" type="dashed" />
                        <Divider v-else />
                        <span v-if="item.label" class="text-sm text-surface-500">{{ item.label }}</span>
                    </div>

                    <div v-else-if="item.type === 'heading'">
                        <component :is="'h' + (item.props?.level || 3)" class="mt-0 mb-1">{{ item.props?.content || item.label || t('form.data.recordTitle') }}</component>
                    </div>

                    <div v-else-if="item.type === 'html'" v-html="item.props?.content || ''" class="html-block"></div>

                    <div v-else-if="item.type === 'grid'" :style="{ display: 'grid', gridTemplateColumns: 'repeat(' + (item.props?.columns || 2) + ', 1fr)', gap: '10px' }">
                        <template v-for="child in item.children || []" :key="child.id">
                            <div class="flex flex-col gap-1">
                                <label v-if="child.label && child.type !== 'switch' && child.type !== 'checkbox'" class="text-sm font-medium">{{ child.label }}</label>
                                <template v-if="viewMode">
                                    <span class="text-sm p-2 bg-surface-50 rounded">{{ formData[child.id] ?? '-' }}</span>
                                </template>
                                <InputText v-else-if="child.type === 'text'" v-model="formData[child.id]" :placeholder="child.placeholder" fluid />
                                <Textarea v-else-if="child.type === 'textarea'" v-model="formData[child.id]" :placeholder="child.placeholder" :rows="child.props?.rows || 3" fluid />
                                <InputNumber v-else-if="child.type === 'number'" v-model="formData[child.id]" :min="child.props?.min" :max="child.props?.max" fluid />
                                <Select
                                    v-else-if="child.type === 'select'"
                                    v-model="formData[child.id]"
                                    :options="child.options || child.props?.options || []"
                                    optionLabel="label"
                                    optionValue="value"
                                    :placeholder="child.placeholder || t('form.common.selectPlaceholderDefault')"
                                    fluid
                                />
                                <div v-else-if="child.type === 'radio'" class="flex flex-wrap gap-3">
                                    <div v-for="opt in child.options || child.props?.options || []" :key="opt.value" class="flex items-center gap-2">
                                        <RadioButton v-model="formData[child.id]" :value="opt.value" />
                                        <label>{{ opt.label }}</label>
                                    </div>
                                </div>
                                <div v-else-if="child.type === 'checkbox'" class="flex flex-wrap gap-3">
                                    <div v-for="opt in child.options || child.props?.options || []" :key="opt.value" class="flex items-center gap-2">
                                        <Checkbox v-model="formData[child.id]" :value="opt.value" />
                                        <label>{{ opt.label }}</label>
                                    </div>
                                </div>
                                <DatePicker v-else-if="child.type === 'date' || child.type === 'datetime'" v-model="formData[child.id]" :showTime="child.type === 'datetime'" dateFormat="yy-mm-dd" fluid />
                                <DatePicker v-else-if="child.type === 'time'" v-model="formData[child.id]" timeOnly showTime hourFormat="24" fluid />
                                <ToggleSwitch v-else-if="child.type === 'switch'" v-model="formData[child.id]" />
                                <InputSlider v-else-if="child.type === 'slider'" v-model="formData[child.id]" :min="child.props?.min || 0" :max="child.props?.max || 100" />
                                <Rating v-else-if="child.type === 'rating'" v-model="formData[child.id]" :stars="child.props?.stars || 5" />
                            </div>
                        </template>
                    </div>

                    <div v-else class="flex flex-col gap-1">
                        <label v-if="item.label && item.type !== 'switch' && item.type !== 'checkbox' && item.type !== 'rating'" class="text-sm font-medium">
                            {{ item.label }}
                            <span v-if="item.required" class="text-red-500">*</span>
                        </label>

                        <template v-if="viewMode">
                            <span class="text-sm p-2 bg-surface-50 rounded">{{ formData[item.id] ?? '-' }}</span>
                        </template>

                        <InputText v-else-if="item.type === 'text'" v-model="formData[item.id]" :placeholder="item.placeholder" fluid />
                        <Textarea v-else-if="item.type === 'textarea'" v-model="formData[item.id]" :placeholder="item.placeholder" :rows="item.props?.rows || 3" fluid />
                        <InputNumber v-else-if="item.type === 'number'" v-model="formData[item.id]" :min="item.props?.min" :max="item.props?.max" fluid />
                        <InputMask v-else-if="item.type === 'phone'" v-model="formData[item.id]" mask="999-9999-9999" placeholder="___-____-____" fluid />
                        <InputText v-else-if="item.type === 'email'" v-model="formData[item.id]" placeholder="example@email.com" type="email" fluid />
                        <Select
                            v-else-if="item.type === 'select'"
                            v-model="formData[item.id]"
                            :options="item.options || item.props?.options || []"
                            optionLabel="label"
                            optionValue="value"
                            :placeholder="item.placeholder || '请选择'"
                            :filter="item.props?.filterable"
                            fluid
                        />
                        <div v-else-if="item.type === 'radio'" class="flex flex-wrap gap-3">
                            <div v-for="opt in item.options || item.props?.options || []" :key="opt.value" class="flex items-center gap-2">
                                <RadioButton v-model="formData[item.id]" :value="opt.value" />
                                <label>{{ opt.label }}</label>
                            </div>
                        </div>
                        <div v-else-if="item.type === 'checkbox'" class="flex flex-wrap gap-3">
                            <div v-for="opt in item.options || item.props?.options || []" :key="opt.value" class="flex items-center gap-2">
                                <Checkbox v-model="formData[item.id]" :value="opt.value" />
                                <label>{{ opt.label }}</label>
                            </div>
                        </div>
                        <DatePicker v-else-if="item.type === 'date'" v-model="formData[item.id]" dateFormat="yy-mm-dd" :placeholder="item.placeholder || t('form.common.selectDate')" fluid />
                        <DatePicker v-else-if="item.type === 'datetime'" v-model="formData[item.id]" showTime dateFormat="yy-mm-dd HH:mm" hourFormat="24" :placeholder="item.placeholder || t('form.common.selectDateTime')" fluid />
                        <DatePicker v-else-if="item.type === 'time'" v-model="formData[item.id]" timeOnly showTime hourFormat="24" fluid />
                        <ToggleSwitch v-else-if="item.type === 'switch'" v-model="formData[item.id]" />
                        <InputSlider v-else-if="item.type === 'slider'" v-model="formData[item.id]" :min="item.props?.min || 0" :max="item.props?.max || 100" />
                        <Rating v-else-if="item.type === 'rating'" v-model="formData[item.id]" :stars="item.props?.stars || 5" />
                        <FileUpload v-else-if="item.type === 'file'" mode="basic" :name="item.id" :chooseLabel="t('form.common.uploadFile')" />
                        <FileUpload v-else-if="item.type === 'image'" mode="basic" name="item.id" :chooseLabel="t('form.common.uploadImage')" accept="image/*" />
                        <div v-else-if="item.type === 'signature'" class="border rounded p-2" :style="{ width: (item.props?.width || 400) + 'px', height: (item.props?.height || 200) + 'px' }">
                            <div class="flex items-center justify-center h-full text-surface-400 text-sm">{{ t('form.common.signatureArea') }}</div>
                        </div>
                        <Textarea v-else-if="item.type === 'richText'" v-model="formData[item.id]" :placeholder="item.placeholder || t('form.common.enterContent')" :rows="item.props?.height ? Math.floor(item.props.height / 30) : 6" fluid />
                    </div>
                </template>
            </div>

            <template #footer>
                <Button :label="viewMode ? t('form.data.close') : t('form.common.cancel')" severity="secondary" text @click="dialogVisible = false" />
                <Button v-if="!viewMode" :label="t('form.common.save')" icon="pi pi-check" @click="handleSave" />
            </template>
        </Dialog>
    </div>
</template>
