<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { listForms, getForm, submitRecord, getRecords } from '@/api/dataEntry';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const forms = ref([]);
const selectedForm = ref(null);
const fields = ref([]);
const records = ref([]);
const formData = ref({});
const saving = ref(false);
const loading = ref(false);
const recordsLoading = ref(false);
const activeTab = ref(0);
const deleteDialogVisible = ref(false);
const recordToDelete = ref(null);

const formId = computed(() => route.params.id);

const editableColumns = computed(() =>
    fields.value.map((f) => ({
        field: f.name,
        header: f.label || f.name,
        type: f.type,
        required: f.required
    }))
);

onMounted(async () => {
    await loadForms();
    if (formId.value) {
        await loadForm(formId.value);
    }
});

async function loadForms() {
    loading.value = true;
    try {
        const r = await listForms();
        forms.value = r.data?.data || [];
    } finally {
        loading.value = false;
    }
}

async function loadForm(id) {
    if (!id) return;
    try {
        const r = await getForm(id);
        const form = r.data?.data;
        if (form) {
            selectedForm.value = form;
            if (form.schemaJson) {
                try {
                    const schema = JSON.parse(form.schemaJson);
                    fields.value = schema.fields || [];
                    resetFormData();
                } catch {
                    fields.value = [];
                }
            }
            await loadRecords(id);
        }
    } catch (e) {
        toast.add({ severity: 'error', summary: t('common.error'), detail: e.message, life: 3000 });
    }
}

function resetFormData() {
    const data = {};
    fields.value.forEach((f) => {
        data[f.name] = f.defaultValue || '';
    });
    formData.value = data;
}

async function loadRecords(id) {
    recordsLoading.value = true;
    try {
        const r = await getRecords(id || formId.value);
        records.value = r.data?.data || [];
    } finally {
        recordsLoading.value = false;
    }
}

function onFormSelect(e) {
    const id = e.value?.id;
    if (id) {
        router.push(`/data-entry/${id}`);
        loadForm(id);
    }
}

async function submitData() {
    if (!selectedForm.value) return;

    const emptyRequired = fields.value.filter((f) => f.required && !formData.value[f.name]);
    if (emptyRequired.length > 0) {
        toast.add({
            severity: 'warn',
            summary: t('dataEntry.required'),
            detail: emptyRequired.map((f) => f.label || f.name).join(', '),
            life: 3000
        });
        return;
    }

    saving.value = true;
    try {
        await submitRecord({
            formId: selectedForm.value.id,
            dataJson: JSON.stringify(formData.value)
        });
        toast.add({ severity: 'success', summary: t('dataEntry.submit'), life: 2000 });
        resetFormData();
        await loadRecords();
    } catch (e) {
        toast.add({ severity: 'error', summary: t('common.error'), detail: e.message, life: 3000 });
    } finally {
        saving.value = false;
    }
}

function confirmDeleteRecord(record) {
    recordToDelete.value = record;
    deleteDialogVisible.value = true;
}

function goToList() {
    router.push('/data-entry');
}
</script>

<template>
    <div>
        <div class="card">
            <Toolbar class="mb-4">
                <template #start>
                    <Button icon="pi pi-arrow-left" text rounded severity="secondary" @click="goToList" v-tooltip.right="t('dataEntry.title')" />
                    <div class="ml-3">
                        <h2 class="m-0 text-lg font-semibold">{{ selectedForm?.name || t('dataEntry.title') }}</h2>
                        <span v-if="selectedForm" class="text-sm text-surface-500">{{ selectedForm.description }}</span>
                    </div>
                </template>
                <template #end>
                    <div class="flex align-items-center gap-2">
                        <label class="text-sm text-surface-500">{{ t('dataEntry.formName') }}:</label>
                        <Select :modelValue="selectedForm" @update:modelValue="onFormSelect" :options="forms" optionLabel="name" placeholder="Select form..." style="width: 240px" :loading="loading" />
                    </div>
                </template>
            </Toolbar>

            <div v-if="!selectedForm" class="text-center py-12 text-surface-400">
                <i class="pi pi-inbox text-5xl mb-3 block"></i>
                <p class="text-lg mb-2">{{ t('dataEntry.noFields') }}</p>
                <p class="text-sm">{{ t('dataEntry.subtitle') }}</p>
            </div>

            <div v-else>
                <TabView v-model:activeIndex="activeTab">
                    <TabPanel :header="t('dataEntry.enterData')">
                        <div v-if="fields.length === 0" class="text-center py-8 text-surface-400">
                            <i class="pi pi-exclamation-circle text-3xl mb-2 block"></i>
                            <p>{{ t('dataEntry.noFields') }}</p>
                        </div>
                        <div v-else>
                            <div class="grid grid-cols-12 gap-4 mb-4">
                                <div v-for="f in fields" :key="f.name" class="col-span-12 md:col-span-6 lg:col-span-4">
                                    <label class="block text-sm mb-1 font-medium">
                                        {{ f.label || f.name }}
                                        <span v-if="f.required" class="text-red-500">*</span>
                                    </label>
                                    <InputText v-if="f.type === 'text' || f.type === 'email'" v-model="formData[f.name]" class="w-full" :placeholder="t('dataEntry.enter') + ' ' + (f.label || f.name)" />
                                    <InputNumber v-else-if="f.type === 'number'" v-model="formData[f.name]" class="w-full" :placeholder="f.label" />
                                    <Calendar v-else-if="f.type === 'date'" v-model="formData[f.name]" class="w-full" dateFormat="yy-mm-dd" />
                                    <Textarea v-else-if="f.type === 'textarea'" v-model="formData[f.name]" class="w-full" rows="3" />
                                    <Select v-else-if="f.type === 'select'" v-model="formData[f.name]" :options="f.options || []" optionLabel="label" optionValue="value" class="w-full" />
                                    <InputSwitch v-else-if="f.type === 'checkbox'" v-model="formData[f.name]" />
                                    <InputText v-else v-model="formData[f.name]" class="w-full" />
                                </div>
                            </div>
                            <div class="flex gap-2">
                                <Button :label="t('dataEntry.submit')" icon="pi pi-check" :loading="saving" :disabled="fields.length === 0" @click="submitData" />
                                <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" text @click="resetFormData" />
                            </div>
                        </div>
                    </TabPanel>

                    <TabPanel :header="t('dataEntry.submittedRecords') + ' (' + records.length + ')'">
                        <DataTable :value="records" :loading="recordsLoading" stripedRows paginator :rows="10" :rowsPerPageOptions="[10, 25, 50]" scrollable scrollHeight="flex">
                            <template #empty>{{ t('dataEntry.noFields') }}</template>
                            <Column field="id" header="ID" sortable style="width: 80px" />
                            <Column v-for="col in editableColumns" :key="col.field" :field="col.field" :header="col.header" sortable>
                                <template #body="{ data }">
                                    <span v-if="data.dataJson">
                                        {{ JSON.parse(data.dataJson)[col.field] ?? '-' }}
                                    </span>
                                    <span v-else>-</span>
                                </template>
                            </Column>
                            <Column field="createdBy" :header="t('dataEntry.submittedBy')" style="width: 120px" />
                            <Column field="createdAt" :header="t('dataEntry.time')" sortable style="width: 160px" />
                            <Column :exportable="false" style="width: 80px" frozen alignFrozen="right">
                                <template #body="{ data }">
                                    <Button icon="pi pi-trash" text rounded severity="danger" @click="confirmDeleteRecord(data)" v-tooltip.left="t('common.delete')" />
                                </template>
                            </Column>
                        </DataTable>
                    </TabPanel>
                </TabView>
            </div>
        </div>

        <Dialog v-model:visible="deleteDialogVisible" :header="t('dataEntry.confirmDelete')" :modal="true" :style="{ width: '400px' }">
            <div class="flex items-center gap-4">
                <i class="pi pi-exclamation-triangle !text-3xl text-red-500"></i>
                <span>{{ t('dataEntry.confirmDelete') }}</span>
            </div>
            <template #footer>
                <Button :label="t('common.cancel')" icon="pi pi-times" text @click="deleteDialogVisible = false" />
                <Button :label="t('common.delete')" icon="pi pi-trash" severity="danger" @click="deleteDialogVisible = false" />
            </template>
        </Dialog>
    </div>
</template>
