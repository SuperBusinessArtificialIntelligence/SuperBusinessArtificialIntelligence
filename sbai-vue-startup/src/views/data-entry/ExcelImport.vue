<script setup>
import { ref, onMounted } from 'vue';
import { importExcel, listImports, exportQueryResult, fusionQuery } from '@/api/excel';
import { t } from '@/i18n';

const imports = ref([]);
const loading = ref(false);
const uploading = ref(false);
const selectedFile = ref(null);
const uploadResult = ref(null);
const toast = ref({ show: false, message: '', type: 'success' });

const exportSql = ref('');
const exportDatasourceId = ref(1);
const exportFileName = ref('export.xlsx');
const exporting = ref(false);

const fusionPanel = ref(false);
const fusionImportId = ref(null);
const fusionDbSql = ref('');
const fusionDatasourceId = ref(1);
const fusionJoinType = ref('INNER');
const fusionResults = ref([]);
const fusionLoading = ref(false);

function showToast(message, type = 'success') {
    toast.value = { show: true, message, type };
    setTimeout(() => {
        toast.value.show = false;
    }, 3000);
}

function loadImports() {
    loading.value = true;
    listImports()
        .then((r) => {
            imports.value = r.data?.data || [];
        })
        .finally(() => {
            loading.value = false;
        });
}

function onFileSelect(event) {
    selectedFile.value = event.files ? event.files[0] : null;
}

async function doUpload() {
    if (!selectedFile.value) {
        showToast(t('excelImport.selectFile'), 'warn');
        return;
    }
    uploading.value = true;
    try {
        const formData = new FormData();
        formData.append('file', selectedFile.value);
        const r = await importExcel(formData);
        uploadResult.value = r.data?.data;
        showToast(t('excelImport.uploadSuccess'));
        selectedFile.value = null;
        loadImports();
    } catch (err) {
        showToast(t('excelImport.uploadFailed'), 'error');
    } finally {
        uploading.value = false;
    }
}

function statusLabel(status) {
    if (status === 'success') return t('excelImport.statusSuccess');
    if (status === 'failed') return t('excelImport.statusFailed');
    return status;
}

function statusSeverity(status) {
    return status === 'success' ? 'success' : 'danger';
}

async function doExport() {
    if (!exportSql.value) {
        showToast('Please enter SQL', 'warn');
        return;
    }
    exporting.value = true;
    try {
        const r = await exportQueryResult({
            sql: exportSql.value,
            datasourceId: exportDatasourceId.value,
            fileName: exportFileName.value
        });
        const url = window.URL.createObjectURL(new Blob([r.data]));
        const a = document.createElement('a');
        a.href = url;
        a.download = exportFileName.value;
        a.click();
        window.URL.revokeObjectURL(url);
        showToast('Export successful');
    } catch (err) {
        showToast('Export failed', 'error');
    } finally {
        exporting.value = false;
    }
}

async function doFusion() {
    if (!fusionImportId.value || !fusionDbSql.value) {
        showToast('Please select import and enter SQL', 'warn');
        return;
    }
    fusionLoading.value = true;
    try {
        const r = await fusionQuery({
            excelImportId: fusionImportId.value,
            dbSql: fusionDbSql.value,
            datasourceId: fusionDatasourceId.value,
            joinType: fusionJoinType.value
        });
        fusionResults.value = r.data?.data || [];
        showToast('Fusion query completed');
    } catch (err) {
        showToast('Fusion query failed', 'error');
    } finally {
        fusionLoading.value = false;
    }
}

onMounted(loadImports);
</script>

<template>
    <div class="card p-6">
        <div v-if="toast.show" :class="['fixed top-4 right-4 px-4 py-2 rounded shadow-lg z-50 text-white text-sm', toast.type === 'success' ? 'bg-green-500' : toast.type === 'error' ? 'bg-red-500' : 'bg-yellow-500']">
            {{ toast.message }}
        </div>

        <div class="mb-6">
            <h1 class="text-2xl font-bold">{{ t('excelImport.title') }}</h1>
            <p class="text-muted-color mt-1">{{ t('excelImport.subtitle') }}</p>
        </div>

        <div class="mb-6">
            <FileUpload
                mode="basic"
                name="file"
                accept=".xlsx,.xls"
                :maxFileSize="10000000"
                :chooseLabel="t('excelImport.chooseFile')"
                :uploadLabel="t('excelImport.upload')"
                :cancelLabel="t('excelImport.cancel')"
                :disabled="uploading"
                @select="onFileSelect"
                @clear="selectedFile = null"
            />
            <Button :label="t('excelImport.upload')" icon="pi pi-upload" class="mt-2" :loading="uploading" :disabled="!selectedFile" @click="doUpload" />
        </div>

        <DataTable :value="imports" :loading="loading" stripedRows responsiveLayout="scroll">
            <Column field="id" header="ID" sortable style="width: 80px" />
            <Column field="originalFileName" :header="t('excelImport.fileName')" sortable />
            <Column field="rowCount" :header="t('excelImport.rowCount')" sortable style="width: 120px" />
            <Column field="status" :header="t('excelImport.status')" sortable style="width: 120px">
                <template #body="{ data }">
                    <Tag :value="statusLabel(data.status)" :severity="statusSeverity(data.status)" />
                </template>
            </Column>
            <Column field="errorMessage" :header="t('excelImport.errorMessage')">
                <template #body="{ data }">
                    <span class="text-red-500 text-sm">{{ data.errorMessage || '-' }}</span>
                </template>
            </Column>
            <Column field="createdBy" :header="t('excelImport.createdBy')" style="width: 100px" />
            <Column field="createdAt" :header="t('excelImport.createdAt')" sortable />
        </DataTable>

        <Divider />

        <div class="mb-6">
            <h2 class="text-lg font-bold mb-3">Export Query Result</h2>
            <div class="flex gap-2 mb-2">
                <InputText v-model="exportSql" placeholder="SELECT * FROM table" class="flex-1" />
                <InputNumber v-model="exportDatasourceId" :min="1" style="width: 120px" />
                <InputText v-model="exportFileName" placeholder="export.xlsx" style="width: 160px" />
                <Button label="Export" icon="pi pi-download" :loading="exporting" @click="doExport" />
            </div>
        </div>

        <Divider />

        <div>
            <div class="flex align-items-center justify-content-between mb-3">
                <h2 class="text-lg font-bold">Fusion Analysis</h2>
                <Button :label="fusionPanel ? 'Hide Panel' : 'Show Panel'" @click="fusionPanel = !fusionPanel" class="p-button-text" />
            </div>
            <div v-if="fusionPanel">
                <div class="flex gap-2 mb-2">
                    <InputNumber v-model="fusionImportId" :min="1" placeholder="Import ID" style="width: 140px" />
                    <InputText v-model="fusionDbSql" placeholder="SELECT * FROM orders" class="flex-1" />
                    <InputNumber v-model="fusionDatasourceId" :min="1" style="width: 120px" />
                    <SelectButton v-model="fusionJoinType" :options="['INNER', 'LEFT']" />
                    <Button label="Run Fusion" icon="pi pi-play" :loading="fusionLoading" @click="doFusion" />
                </div>
                <DataTable v-if="fusionResults.length" :value="fusionResults" stripedRows responsiveLayout="scroll" class="mt-3">
                    <Column v-for="col in Object.keys(fusionResults[0] || {})" :key="col" :field="col" :header="col" sortable />
                </DataTable>
            </div>
        </div>
    </div>
</template>
