<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { listForms, deleteForm } from '@/api/dataEntry';
import { t } from '@/i18n';

const router = useRouter();
const forms = ref([]);
const loading = ref(false);

function loadForms() {
    loading.value = true;
    listForms()
        .then((r) => {
            forms.value = r.data?.data || [];
        })
        .finally(() => {
            loading.value = false;
        });
}

function viewForm(id) {
    router.push(`/data-entry/${id}`);
}
function editForm(id) {
    router.push(`/data-entry/edit/${id}`);
}
function deleteFormById(id) {
    if (confirm(t('dataEntry.confirmDelete'))) {
        deleteForm(id).then(() => loadForms());
    }
}

onMounted(loadForms);
</script>

<template>
    <div class="card p-6">
        <div class="flex justify-between items-center mb-6">
            <div>
                <h1 class="text-2xl font-bold">{{ t('dataEntry.title') }}</h1>
                <p class="text-muted-color mt-1">{{ t('dataEntry.subtitle') }}</p>
            </div>
            <Button :label="t('dataEntry.newForm')" icon="pi pi-plus" @click="router.push('/data-entry/new')" />
        </div>
        <DataTable :value="forms" :loading="loading" stripedRows responsiveLayout="scroll">
            <Column field="id" header="ID" sortable style="width: 80px" />
            <Column field="name" :header="t('dataEntry.formName')" sortable />
            <Column field="description" :header="t('dataEntry.description')" />
            <Column field="targetTable" :header="t('dataEntry.targetTable')" />
            <Column field="createdAt" :header="t('dataEntry.created')" sortable />
            <Column :header="t('dataEntry.actions')" style="width: 200px">
                <template #body="{ data }">
                    <Button icon="pi pi-eye" class="p-button-text p-button-sm" @click="viewForm(data.id)" v-tooltip="t('dataEntry.viewEnterData')" />
                    <Button icon="pi pi-pencil" class="p-button-text p-button-sm" @click="editForm(data.id)" v-tooltip="t('dataEntry.editForm')" />
                    <Button icon="pi pi-trash" class="p-button-text p-button-sm p-button-danger" @click="deleteFormById(data.id)" v-tooltip="t('common.delete')" />
                </template>
            </Column>
        </DataTable>
    </div>
</template>
