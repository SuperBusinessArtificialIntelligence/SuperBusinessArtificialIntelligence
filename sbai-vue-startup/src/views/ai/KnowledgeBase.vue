<script setup>
import { ref, onMounted } from 'vue';

import Button from 'primevue/button';
import TabView from 'primevue/tabview';
import TabPanel from 'primevue/tabpanel';
import DataTable from 'primevue/datatable';
import Column from 'primevue/column';
import InputText from 'primevue/inputtext';
import InputNumber from 'primevue/inputnumber';
import Dropdown from 'primevue/dropdown';
import Tag from 'primevue/tag';
import Card from 'primevue/card';
import Divider from 'primevue/divider';
import IconField from 'primevue/iconfield';
import InputIcon from 'primevue/inputicon';
import Message from 'primevue/message';
import { useToast } from 'primevue/usetoast';
import { listDocuments, uploadDocument as uploadApi, deleteDocument as deleteApi, reindexDocument as reindexApi, searchKnowledge, getSettings, saveSettings as saveSettingsApi } from '@/api/knowledge';
import { t } from '@/i18n';

const toast = useToast();

const searchQuery = ref('');
const retrievalResults = ref([]);
const hasSearched = ref(false);
const loading = ref(false);
const uploading = ref(false);
const searching = ref(false);
const fileInput = ref(null);

const chunkSize = ref(512);
const chunkOverlap = ref(64);
const embeddingModel = ref(null);

const embeddingModels = ref([
    { label: 'text-embedding-3-small', value: 'text-embedding-3-small' },
    { label: 'text-embedding-3-large', value: 'text-embedding-3-large' },
    { label: 'text-embedding-ada-002', value: 'text-embedding-ada-002' },
    { label: 'bge-large-en-v1.5', value: 'bge-large-en-v1.5' }
]);

const documents = ref([]);

const statusSeverity = {
    indexed: 'success',
    processing: 'info',
    failed: 'danger'
};

function formatSize(bytes) {
    if (!bytes) return '0 B';
    const units = ['B', 'KB', 'MB', 'GB'];
    let i = 0;
    let size = bytes;
    while (size >= 1024 && i < units.length - 1) {
        size /= 1024;
        i++;
    }
    return size.toFixed(i > 0 ? 1 : 0) + ' ' + units[i];
}

function formatDate(dt) {
    if (!dt) return '';
    const d = new Date(dt);
    return d.toISOString().slice(0, 10);
}

async function loadDocuments() {
    loading.value = true;
    try {
        const res = await listDocuments();
        documents.value = res.data || [];
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ai.loadFailed'), detail: t('ai.loadDocsFailed'), life: 3000 });
    } finally {
        loading.value = false;
    }
}

async function loadSettings() {
    try {
        const res = await getSettings();
        if (res.data) {
            chunkSize.value = res.data.chunkSize || 512;
            chunkOverlap.value = res.data.chunkOverlap || 64;
            embeddingModel.value = res.data.embeddingModel || null;
        }
    } catch (e) {
        console.warn('Failed to load settings', e);
    }
}

onMounted(async () => {
    await Promise.all([loadDocuments(), loadSettings()]);
});

async function performSearch() {
    if (!searchQuery.value.trim()) return;
    hasSearched.value = true;
    searching.value = true;
    try {
        const res = await searchKnowledge(searchQuery.value);
        retrievalResults.value = res.data || [];
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ai.searchFailed'), detail: e.message || t('ai.couldNotSearch'), life: 3000 });
        retrievalResults.value = [];
    } finally {
        searching.value = false;
    }
}

function triggerUpload() {
    if (fileInput.value) {
        fileInput.value.click();
    }
}

async function onFileSelected(event) {
    const files = event.target.files;
    if (files.length === 0) return;
    const file = files[0];
    uploading.value = true;
    try {
        await uploadApi(file);
        toast.add({
            severity: 'success',
            summary: t('ai.uploadComplete'),
            detail: t('ai.uploaded', { name: file.name }),
            life: 3000
        });
        await loadDocuments();
    } catch (e) {
        toast.add({
            severity: 'error',
            summary: t('ai.uploadFailed'),
            detail: e.message || t('ai.couldNotUpload', { name: file.name }),
            life: 3000
        });
    } finally {
        uploading.value = false;
        event.target.value = '';
    }
}

async function handleDelete(doc) {
    try {
        await deleteApi(doc.id);
        toast.add({ severity: 'success', summary: t('ai.deleted'), detail: t('ai.documentRemoved', { name: doc.name }), life: 2000 });
        await loadDocuments();
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ai.deleteFailed'), detail: e.message || t('ai.couldNotDeleteDoc'), life: 3000 });
    }
}

async function handleReindex(doc) {
    try {
        await reindexApi(doc.id);
        toast.add({ severity: 'info', summary: t('ai.reindexStarted'), detail: t('ai.reindexing', { name: doc.name }), life: 2000 });
        await loadDocuments();
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ai.reindexFailed'), detail: e.message || t('ai.couldNotReindex'), life: 3000 });
    }
}

async function saveSettings() {
    try {
        await saveSettingsApi({
            tenantId: 1,
            chunkSize: chunkSize.value,
            chunkOverlap: chunkOverlap.value,
            embeddingModel: embeddingModel.value
        });
        toast.add({ severity: 'success', summary: t('ai.settingsSaved'), detail: t('ai.settingsSavedMsg'), life: 2000 });
    } catch (e) {
        toast.add({ severity: 'error', summary: t('ai.saveFailed'), detail: e.message || t('ai.couldNotSaveSettings'), life: 3000 });
    }
}
</script>

<template>
    <div>
        <div class="flex items-center justify-between mb-6">
            <h2 class="text-xl font-semibold text-surface-900 dark:text-surface-0">{{ t('ai.kbTitle') }}</h2>
            <Button :label="t('ai.uploadDocument')" icon="pi pi-upload" @click="triggerUpload" :loading="uploading" />
            <input type="file" ref="fileInput" class="hidden" @change="onFileSelected" accept=".pdf,.docx,.xlsx,.pptx,.md,.html,.txt,.csv,.json" />
        </div>

        <div class="card">
            <TabView>
                <TabPanel :header="t('ai.kbDocuments')" leftIcon="pi pi-file">
                    <DataTable
                        :value="documents"
                        :rows="10"
                        :paginator="true"
                        :loading="loading"
                        stripedRows
                        :pt="{
                            th: { class: 'text-xs uppercase tracking-wider text-surface-500 bg-surface-50 dark:bg-surface-800' }
                        }"
                    >
                        <Column field="name" :header="t('ai.kbName')" sortable :style="{ minWidth: '16rem' }">
                            <template #body="{ data }">
                                <div class="flex items-center gap-2">
                                    <i
                                        class="text-lg"
                                        :class="{
                                            'pi pi-file-pdf text-red-500': data.type === 'PDF',
                                            'pi pi-file-excel text-green-600': data.type === 'Excel',
                                            'pi pi-file-word text-blue-500': data.type === 'Word',
                                            'pi pi-file text-surface-400': !['PDF', 'Excel', 'Word'].includes(data.type)
                                        }"
                                    ></i>
                                    <span class="text-sm font-medium">{{ data.name }}</span>
                                </div>
                            </template>
                        </Column>

                        <Column field="type" :header="t('ai.kbType')" :style="{ width: '8rem' }">
                            <template #body="{ data }">
                                <span class="text-sm">{{ data.type }}</span>
                            </template>
                        </Column>

                        <Column field="size" :header="t('ai.kbSize')" sortable :style="{ width: '8rem' }">
                            <template #body="{ data }">
                                <span class="text-sm">{{ formatSize(data.size) }}</span>
                            </template>
                        </Column>

                        <Column field="status" :header="t('ai.kbStatus')" :style="{ width: '9rem' }">
                            <template #body="{ data }">
                                <Tag :value="data.status === 'indexed' ? t('ai.statusIndexed') : data.status === 'processing' ? t('ai.statusProcessing') : t('ai.statusFailed')" :severity="statusSeverity[data.status]" :rounded="true" />
                            </template>
                        </Column>

                        <Column field="createdAt" :header="t('ai.uploadDate')" sortable :style="{ width: '10rem' }">
                            <template #body="{ data }">
                                <span class="text-sm text-surface-600 dark:text-surface-300">{{ formatDate(data.createdAt) }}</span>
                            </template>
                        </Column>

                        <Column :header="t('ai.actions')" :style="{ width: '10rem' }">
                            <template #body="{ data }">
                                <div class="flex items-center gap-1">
                                    <Button icon="pi pi-refresh" severity="secondary" text size="small" v-tooltip.top="t('ai.reindex')" @click="handleReindex(data)" />
                                    <Button icon="pi pi-trash" severity="danger" text size="small" v-tooltip.top="t('common.delete')" @click="handleDelete(data)" />
                                </div>
                            </template>
                        </Column>

                        <template #empty>
                            <div class="flex flex-col items-center justify-center py-16 text-surface-400">
                                <i class="pi pi-cloud-upload text-5xl mb-4 opacity-50"></i>
                                <p class="text-lg font-medium mb-1">{{ t('ai.noDocuments') }}</p>
                                <p class="text-sm">{{ t('ai.noDocumentsHint') }}</p>
                            </div>
                        </template>
                    </DataTable>
                </TabPanel>

                <TabPanel :header="t('ai.kbRetrieval')" leftIcon="pi pi-search">
                    <div class="mb-6">
                        <IconField class="w-full">
                            <InputIcon class="pi pi-search" />
                            <InputText v-model="searchQuery" :placeholder="t('ai.searchAllDocs')" class="w-full" @keydown.enter="performSearch" />
                        </IconField>
                        <div class="mt-2">
                            <Button :label="t('ai.search')" icon="pi pi-search" @click="performSearch" :disabled="!searchQuery.trim()" :loading="searching" />
                        </div>
                    </div>

                    <div v-if="!hasSearched" class="flex flex-col items-center justify-center py-16 text-surface-400">
                        <i class="pi pi-book text-5xl mb-4 opacity-50"></i>
                        <p class="text-lg font-medium mb-1">{{ t('ai.searchKbTitle') }}</p>
                        <p class="text-sm">{{ t('ai.searchKbHint') }}</p>
                    </div>

                    <div v-else-if="retrievalResults.length === 0" class="flex flex-col items-center justify-center py-16 text-surface-400">
                        <i class="pi pi-search-minus text-5xl mb-4 opacity-50"></i>
                        <p class="text-lg font-medium mb-1">{{ t('ai.noResults') }}</p>
                        <p class="text-sm">{{ t('ai.noResultsHint') }}</p>
                    </div>

                    <div v-else class="space-y-4">
                        <p class="text-sm text-surface-500">{{ t('ai.foundResults', { count: retrievalResults.length }) }}</p>
                        <Card v-for="result in retrievalResults" :key="result.id" class="mb-4">
                            <template #content>
                                <div class="flex items-start gap-3">
                                    <div class="flex-1">
                                        <p class="text-sm leading-relaxed text-surface-800 dark:text-surface-100 mb-3">
                                            {{ result.content }}
                                        </p>
                                        <div class="flex items-center gap-4 text-xs text-surface-400">
                                            <span class="flex items-center gap-1">
                                                <i class="pi pi-file"></i>
                                                {{ result.source }}
                                            </span>
                                            <span class="flex items-center gap-1">
                                                <i class="pi pi-bookmark"></i>
                                                {{ t('ai.page', { page: result.page }) }}
                                            </span>
                                            <span class="flex items-center gap-1">
                                                <i class="pi pi-chart-line"></i>
                                                {{ t('ai.score', { score: (result.score * 100).toFixed(0) }) }}
                                            </span>
                                        </div>
                                    </div>
                                </div>
                            </template>
                        </Card>
                    </div>
                </TabPanel>

                <TabPanel :header="t('ai.kbSettings')" leftIcon="pi pi-cog">
                    <div class="max-w-xl space-y-6">
                        <div>
                            <label class="block text-sm font-medium text-surface-700 dark:text-surface-200 mb-2"> {{ t('ai.chunkSize') }} </label>
                            <p class="text-xs text-surface-400 mb-2">{{ t('ai.chunkSizeHint') }}</p>
                            <InputNumber v-model="chunkSize" :min="128" :max="2048" :step="64" class="w-full" />
                        </div>

                        <Divider />

                        <div>
                            <label class="block text-sm font-medium text-surface-700 dark:text-surface-200 mb-2"> {{ t('ai.chunkOverlap') }} </label>
                            <p class="text-xs text-surface-400 mb-2">{{ t('ai.chunkOverlapHint') }}</p>
                            <InputNumber v-model="chunkOverlap" :min="0" :max="512" :step="16" class="w-full" />
                        </div>

                        <Divider />

                        <div>
                            <label class="block text-sm font-medium text-surface-700 dark:text-surface-200 mb-2"> {{ t('ai.embeddingModel') }} </label>
                            <p class="text-xs text-surface-400 mb-2">{{ t('ai.embeddingModelHint') }}</p>
                            <Dropdown v-model="embeddingModel" :options="embeddingModels" optionLabel="label" :placeholder="t('ai.selectEmbeddingModel')" class="w-full" />
                        </div>

                        <Divider />

                        <Message severity="info" :closable="false">
                            <span class="text-sm">{{ t('ai.reindexNote') }}</span>
                        </Message>

                        <Button :label="t('ai.saveSettings')" icon="pi pi-check" @click="saveSettings" />
                    </div>
                </TabPanel>
            </TabView>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
