<script setup>
import { ref, onMounted, computed } from 'vue';
import { useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { FilterMatchMode, FilterOperator } from '@primevue/core/api';
import { FormService } from '@/service/FormService';
import { t } from '@/i18n';

const router = useRouter();
const toast = useToast();

const forms = ref([]);
const loading = ref(true);
const searchQuery = ref('');
const statusFilter = ref('all');
const categoryFilter = ref('all');
const deleteDialogVisible = ref(false);
const formToDelete = ref(null);
const selectedForms = ref([]);
const generateDialogVisible = ref(false);
const formToGenerate = ref(null);
const generating = ref(false);
const generateResult = ref('');
const formTypeMap = ref({});

const filters = ref({
    global: { value: null, matchMode: FilterMatchMode.CONTAINS },
    name: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
    code: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
    category: { operator: FilterOperator.OR, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
    status: { operator: FilterOperator.OR, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
    version: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
    'fields.length': { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
    updatedAt: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.DATE_IS }] }
});

const categories = ref([{ label: t('form.common.all'), value: 'all' }]);

const statuses = [
    { label: t('form.common.all'), value: 'all' },
    { label: t('form.common.draft'), value: 'draft' },
    { label: t('form.common.developing'), value: 'developing' },
    { label: t('form.common.testing'), value: 'testing' },
    { label: t('form.common.published'), value: 'published' },
    { label: t('form.common.archived'), value: 'archived' }
];

const categoryOptions = computed(() => categories.value.filter((c) => c.value !== 'all'));
const statusOptions = computed(() => statuses.filter((s) => s.value !== 'all'));

const statusSeverity = { draft: 'info', developing: 'warn', testing: 'warn', published: 'success', archived: 'contrast' };

const filteredForms = computed(() => {
    return forms.value.filter((f) => {
        if (searchQuery.value) {
            const q = searchQuery.value.toLowerCase();
            if (!f.name.toLowerCase().includes(q) && !f.code?.toLowerCase().includes(q)) return false;
        }
        if (statusFilter.value !== 'all' && f.status !== statusFilter.value) return false;
        if (categoryFilter.value !== 'all' && Number(f.category) !== Number(categoryFilter.value)) return false;
        return true;
    });
});

onMounted(async () => {
    const [types] = await Promise.all([FormService.getFormTypes(), loadForms()]);
    const map = {};
    (types || []).forEach((t) => {
        map[t.id] = t.name;
    });
    formTypeMap.value = map;
    categories.value = [{ label: t('form.common.all'), value: 'all' }, ...types.map((t) => ({ label: t.name, value: t.id }))];
});

async function loadForms() {
    loading.value = true;
    forms.value = await FormService.getForms();
    loading.value = false;
}

function createNewForm() {
    const form = FormService.createForm({
        name: t('form.common.newForm'),
        code: 'form_' + Date.now()
    });
    FormService.saveForm(form).then(() => {
        router.push({ name: 'form-designer', params: { id: form.id } });
    });
}

function openDesigner(id) {
    router.push({ name: 'form-designer', params: { id } });
}

function openDataList(id) {
    router.push({ name: 'form-data', params: { id } });
}

function openPreview(id) {
    window.open(router.resolve({ name: 'form-preview', params: { id } }).href, '_blank');
}

function confirmDelete(form) {
    formToDelete.value = form;
    deleteDialogVisible.value = true;
}

async function doDelete() {
    if (formToDelete.value) {
        await FormService.deleteForm(formToDelete.value.id);
        toast.add({ severity: 'success', summary: t('form.common.deletedSuccess'), detail: t('form.list.deletedDetail', { name: formToDelete.value.name }), life: 3000 });
        deleteDialogVisible.value = false;
        formToDelete.value = null;
        await loadForms();
    }
}

async function duplicateForm(form) {
    await FormService.duplicateForm(form.id);
    toast.add({ severity: 'success', summary: t('form.list.copiedTitle'), detail: t('form.list.copiedDetail'), life: 3000 });
    await loadForms();
}

function handleGenerateTable(form) {
    formToGenerate.value = form;
    generateResult.value = '';
    generateDialogVisible.value = true;
}

async function confirmGenerateTable() {
    if (!formToGenerate.value) return;
    generating.value = true;
    try {
        const res = await FormService.generateTables(formToGenerate.value.id);
        if (res.code === 200) {
            generateResult.value = res.data || t('form.list.genSuccess');
            toast.add({ severity: 'success', summary: t('form.list.genSuccess'), detail: t('form.list.genSuccessDetail'), life: 3000 });
        } else {
            toast.add({ severity: 'error', summary: t('form.list.genFailed'), detail: res.message || t('form.list.genFailedDetail'), life: 3000 });
        }
    } catch (e) {
        toast.add({ severity: 'error', summary: t('form.list.genFailed'), detail: e.message || t('form.list.genFailedDetail'), life: 3000 });
    } finally {
        generating.value = false;
    }
}

async function handleGenerateFromTable(form) {
    try {
        const res = await FormService.generateConfigFromTable(form.code, form.formTypeId);
        if (res.code === 200) {
            const config = res.data || {};
            const formData = {
                formCode: form.code,
                formName: form.name,
                formDesc: form.description || '',
                formTypeId: form.formTypeId || form.category || null,
                menuCode: form.menuCode || form.code,
                menuName: form.menuName || form.name,
                formSchema: JSON.stringify(config.formSchema || []),
                formConfig: JSON.stringify(config.formConfig || {})
            };
            await FormService.saveForm(formData);
            toast.add({ severity: 'success', summary: t('form.list.genSuccess'), detail: t('form.list.genConfigSuccessDetail'), life: 3000 });
            await loadForms();
        } else {
            toast.add({ severity: 'error', summary: t('form.list.genFailed'), detail: res.message || t('form.list.genConfigFailedDetail'), life: 3000 });
        }
    } catch (e) {
        toast.add({ severity: 'error', summary: t('form.list.genFailed'), detail: e.message || t('form.list.genConfigFailedDetail'), life: 3000 });
    }
}

function clearFilter() {
    filters.value = {
        global: { value: null, matchMode: FilterMatchMode.CONTAINS },
        name: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
        code: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
        category: { operator: FilterOperator.OR, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
        status: { operator: FilterOperator.OR, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
        version: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
        'fields.length': { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
        updatedAt: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.DATE_IS }] }
    };
}

function getStatusSeverity(status) {
    return statusSeverity[status] || 'info';
}

function getCategoryLabel(cat) {
    if (cat === null || cat === undefined) return '-';
    return formTypeMap.value[Number(cat)] || t('form.list.categoryValue', { name: cat });
}
</script>

<template>
    <div>
        <div class="card">
            <Toolbar class="mb-6">
                <template #start>
                    <Button :label="t('form.list.createNew')" icon="pi pi-plus" severity="secondary" class="mr-2" @click="createNewForm" />
                    <Button :label="t('form.list.fromTemplate')" icon="pi pi-copy" severity="secondary" @click="router.push({ name: 'form-templates' })" />
                </template>
                <template #end>
                    <IconField>
                        <InputIcon><i class="pi pi-search" /></InputIcon>
                        <InputText v-model="searchQuery" :placeholder="t('form.list.searchPlaceholder')" />
                    </IconField>
                </template>
            </Toolbar>

            <div class="flex gap-3 mb-4 flex-wrap">
                <div class="flex items-center gap-2">
                    <label class="text-sm text-surface-500">{{ t('form.common.status') }}:</label>
                    <Select v-model="statusFilter" :options="statuses" optionLabel="label" optionValue="value" size="small" style="width: 120px" />
                </div>
                <div class="flex items-center gap-2">
                    <label class="text-sm text-surface-500">{{ t('form.common.category') }}:</label>
                    <Select v-model="categoryFilter" :options="categories" optionLabel="label" optionValue="value" size="small" style="width: 120px" />
                </div>
            </div>

            <DataTable
                :value="filteredForms"
                v-model:selection="selectedForms"
                dataKey="id"
                :loading="loading"
                :paginator="true"
                :rows="10"
                paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
                :rowsPerPageOptions="[10, 25, 50]"
                :currentPageReportTemplate="t('form.common.total', { count: '{totalRecords}' })"
                selectionMode="multiple"
                v-model:filters="filters"
                :globalFilterFields="['name', 'code', 'category', 'status']"
                filterDisplay="menu"
                scrollable
                scrollHeight="flex"
            >
                <template #header>
                    <div class="flex justify-between">
                        <Button type="button" icon="pi pi-filter-slash" :label="t('form.common.clear')" outlined size="small" @click="clearFilter()" />
                        <IconField>
                            <InputIcon><i class="pi pi-search" /></InputIcon>
                            <InputText v-model="filters['global'].value" :placeholder="t('form.common.globalSearch')" />
                        </IconField>
                    </div>
                </template>
                <Column selectionMode="multiple" style="width: 3rem"></Column>
                <Column field="name" :header="t('form.common.formName')" sortable style="min-width: 16rem">
                    <template #body="slotProps">
                        <a class="font-medium cursor-pointer hover:text-primary-500" @click="openDesigner(slotProps.data.id)">
                            {{ slotProps.data.name }}
                        </a>
                    </template>
                    <template #filter="{ filterModel }">
                        <InputText v-model="filterModel.value" type="text" placeholder="Search..." />
                    </template>
                </Column>
                <Column field="code" :header="t('form.common.formCode')" sortable style="min-width: 10rem">
                    <template #filter="{ filterModel }">
                        <InputText v-model="filterModel.value" type="text" placeholder="Search..." />
                    </template>
                </Column>
                <Column field="category" :header="t('form.common.category')" sortable style="min-width: 8rem" :showFilterMatchModes="false">
                    <template #body="slotProps">
                        <Tag :value="getCategoryLabel(slotProps.data.category)" severity="info" />
                    </template>
                    <template #filter="{ filterModel }">
                        <Select v-model="filterModel.value" :options="categoryOptions" optionLabel="label" optionValue="value" placeholder="Select..." showClear />
                    </template>
                </Column>
                <Column field="status" :header="t('form.common.status')" sortable style="min-width: 8rem" :showFilterMatchModes="false">
                    <template #body="slotProps">
                        <Tag :value="slotProps.data.status" :severity="getStatusSeverity(slotProps.data.status)" />
                    </template>
                    <template #filter="{ filterModel }">
                        <Select v-model="filterModel.value" :options="statusOptions" optionLabel="label" optionValue="value" placeholder="Select..." showClear />
                    </template>
                </Column>
                <Column field="version" :header="t('form.common.version')" sortable style="min-width: 6rem">
                    <template #filter="{ filterModel }">
                        <InputText v-model="filterModel.value" type="text" placeholder="Search..." />
                    </template>
                </Column>
                <Column field="fields.length" :header="t('form.common.fieldCount')" sortable style="min-width: 6rem" dataType="numeric">
                    <template #body="slotProps">
                        {{ slotProps.data.fields?.length || 0 }}
                    </template>
                    <template #filter="{ filterModel }">
                        <InputNumber v-model="filterModel.value" placeholder="Enter value" />
                    </template>
                </Column>
                <Column field="updatedAt" :header="t('form.common.updateTime')" sortable style="min-width: 12rem" dataType="date">
                    <template #body="slotProps">
                        {{ new Date(slotProps.data.updatedAt).toLocaleString() }}
                    </template>
                    <template #filter="{ filterModel }">
                        <DatePicker v-model="filterModel.value" dateFormat="yy-mm-dd" placeholder="Select date" />
                    </template>
                </Column>
                <Column :exportable="false" style="min-width: 12rem" :header="t('form.common.actions')" frozen alignFrozen="right">
                    <template #body="slotProps">
                        <Button icon="pi pi-pencil" text rounded class="mr-1" @click="openDesigner(slotProps.data.id)" v-tooltip.left="t('form.common.design')" />
                        <Button icon="pi pi-table" text rounded class="mr-1" @click="openDataList(slotProps.data.id)" v-tooltip.left="t('form.common.data')" />
                        <Button icon="pi pi-eye" text rounded class="mr-1" @click="openPreview(slotProps.data.id)" v-tooltip.left="t('form.common.preview')" />
                        <Button icon="pi pi-server" text rounded class="mr-1" @click="handleGenerateTable(slotProps.data)" v-tooltip.left="t('form.common.generateTable')" />
                        <Button icon="pi pi-database" text rounded class="mr-1" @click="handleGenerateFromTable(slotProps.data)" v-tooltip.left="t('form.common.fromTable')" />
                        <Button icon="pi pi-copy" text rounded class="mr-1" @click="duplicateForm(slotProps.data)" v-tooltip.left="t('form.common.copy')" />
                        <Button icon="pi pi-trash" text rounded severity="danger" @click="confirmDelete(slotProps.data)" v-tooltip.left="t('form.common.delete')" />
                    </template>
                </Column>
            </DataTable>
        </div>

        <Dialog v-model:visible="deleteDialogVisible" :header="t('form.common.confirmDeleteTitle')" :modal="true" :style="{ width: '450px' }">
            <div class="flex items-center gap-4">
                <i class="pi pi-exclamation-triangle !text-3xl text-red-500" />
                <span>{{ t('form.common.confirmDeleteMsg', { name: formToDelete?.name }) }}</span>
            </div>
            <template #footer>
                <Button :label="t('form.common.cancel')" icon="pi pi-times" text @click="deleteDialogVisible = false" />
                <Button :label="t('form.common.delete')" icon="pi pi-trash" severity="danger" @click="doDelete" />
            </template>
        </Dialog>

        <Dialog v-model:visible="generateDialogVisible" :header="t('form.list.genTableTitle')" :modal="true" :style="{ width: '700px' }">
            <div class="flex flex-col gap-4">
                <p>{{ t('form.list.genTableConfirm', { name: formToGenerate?.name }) }}</p>
                <template v-if="generateResult">
                    <Divider />
                    <pre class="bg-gray-900 text-gray-100 p-4 rounded overflow-auto text-sm" style="max-height: 400px">{{ generateResult }}</pre>
                </template>
            </div>
            <template #footer>
                <Button :label="t('form.common.cancel')" icon="pi pi-times" text @click="generateDialogVisible = false" :disabled="generating" />
                <Button :label="t('form.list.genTableTitle')" icon="pi pi-server" severity="success" :loading="generating" @click="confirmGenerateTable" />
            </template>
        </Dialog>
    </div>
</template>
