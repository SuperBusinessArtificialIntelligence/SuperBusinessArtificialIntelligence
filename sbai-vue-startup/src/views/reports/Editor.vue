<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { useConfirm } from 'primevue/useconfirm';
import Dialog from 'primevue/dialog';
import PrimeEditor from 'primevue/editor';
import { getById, create, update, exportReport } from '@/api/reports';
import { list as listTemplates, create as createTemplate, deleteTemplate as deleteTemplateApi } from '@/api/reportTemplates';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();
const confirm = useConfirm();
const previewVisible = ref(false);
const previewContent = ref('');

const loading = ref(false);
const saving = ref(false);
const reportId = route.params.id ? Number(route.params.id) : null;

const reportTitle = ref(t('reports.untitled'));

const CATEGORIES = ['finance', 'sales', 'marketing', 'hr', 'ops', 'general'];
const categoryLabel = (c) => t(`reports.tplCategory${c.charAt(0).toUpperCase()}${c.slice(1)}`);

const templates = ref([]);
const templateLoading = ref(false);
const templateTab = ref('system');
const templateCategory = ref('all');
const templateSearch = ref('');
const selectedTemplateId = ref(null);
const saveAsVisible = ref(false);
const newTemplateName = ref('');
const newTemplateCategory = ref('finance');

const pageSize = ref('A4');
const pageSizes = ref(['A4', 'A3', 'Letter', 'Legal']);
const orientation = ref('Portrait');
const orientations = ref(['Portrait', 'Landscape']);
const marginTop = ref(25);
const marginBottom = ref(25);
const marginLeft = ref(20);
const marginRight = ref(20);
const headerText = ref('');
const footerText = ref('');
const styleTemplate = ref('Professional');

const content = ref('');

const templateNameOf = (tpl) => (tpl.nameKey ? t(`reports.${tpl.nameKey}`) : tpl.name);

const filteredTemplates = computed(() => {
    const q = templateSearch.value.trim().toLowerCase();
    return templates.value.filter((tpl) => {
        if (templateTab.value === 'system' ? !tpl.isSystem : tpl.isSystem) return false;
        if (templateCategory.value !== 'all' && tpl.category !== templateCategory.value) return false;
        const name = templateNameOf(tpl).toLowerCase();
        if (q && !name.includes(q)) return false;
        return true;
    });
});

async function loadTemplates() {
    templateLoading.value = true;
    try {
        const res = await listTemplates();
        templates.value = res.data || [];
        const selected = templates.value.find((x) => x.id === selectedTemplateId.value);
        if (selectedTemplateId.value && !selected) selectedTemplateId.value = null;
    } catch (e) {
        console.error('Failed to load templates', e);
        toast.add({ severity: 'error', summary: t('reports.templateLoadFailed'), detail: t('reports.templateLoadFailedMsg'), life: 3000 });
    } finally {
        templateLoading.value = false;
    }
}

onMounted(async () => {
    if (reportId) {
        loading.value = true;
        try {
            const res = await getById(reportId);
            const report = res.data;
            reportTitle.value = report.name || report.title || t('reports.untitled');
            let config = report.templateConfigJson;
            if (typeof config === 'string') {
                try {
                    config = JSON.parse(config);
                } catch (e) {
                    config = {};
                }
            }
            content.value = config?.content || report.content || '';
            if (config) {
                pageSize.value = config.pageSize || 'A4';
                orientation.value = config.orientation || 'Portrait';
                marginTop.value = config.marginTop ?? 25;
                marginBottom.value = config.marginBottom ?? 25;
                marginLeft.value = config.marginLeft ?? 20;
                marginRight.value = config.marginRight ?? 20;
                headerText.value = config.headerText || '';
                footerText.value = config.footerText || '';
                styleTemplate.value = config.styleTemplate || 'Professional';
            }
        } catch (err) {
            console.error('Failed to load report:', err);
        } finally {
            loading.value = false;
        }
    }
    loadTemplates();
});

function applyTemplate(tpl) {
    const doApply = () => {
        content.value = tpl.contentHtml || '';
        styleTemplate.value = tpl.styleTemplate || 'Professional';
        pageSize.value = tpl.pageSize || 'A4';
        orientation.value = tpl.orientation || 'Portrait';
        marginTop.value = tpl.marginTop ?? 25;
        marginBottom.value = tpl.marginBottom ?? 25;
        marginLeft.value = tpl.marginLeft ?? 20;
        marginRight.value = tpl.marginRight ?? 20;
        headerText.value = tpl.headerText || '';
        footerText.value = tpl.footerText || '';
        reportTitle.value = templateNameOf(tpl);
        selectedTemplateId.value = tpl.id;
    };
    if (content.value && tpl.contentHtml !== content.value) {
        confirm.require({
            message: t('reports.applyTemplateConfirm'),
            header: t('common.confirm'),
            icon: 'pi pi-exclamation-triangle',
            acceptLabel: t('common.yes'),
            rejectLabel: t('common.no'),
            accept: doApply
        });
    } else {
        doApply();
    }
}

function confirmDeleteTemplate(tpl) {
    confirm.require({
        message: t('reports.templateDeleteConfirm'),
        header: t('common.confirm'),
        icon: 'pi pi-exclamation-triangle',
        acceptLabel: t('common.delete'),
        rejectLabel: t('common.cancel'),
        accept: async () => {
            try {
                await deleteTemplateApi(tpl.id);
                await loadTemplates();
                toast.add({ severity: 'success', summary: t('reports.templateDeleted'), detail: t('reports.templateDeletedMsg'), life: 2500 });
            } catch (e) {
                console.error('Failed to delete template', e);
                toast.add({ severity: 'error', summary: t('reports.templateDeleteFailed'), detail: e?.response?.data?.message || t('reports.templateDeleteFailedMsg'), life: 3000 });
            }
        }
    });
}

async function handleSaveAsTemplate() {
    const name = newTemplateName.value.trim();
    if (!name) {
        toast.add({ severity: 'warn', summary: t('reports.saveAsTemplate'), detail: t('reports.templateName'), life: 2500 });
        return;
    }
    try {
        const payload = {
            name,
            category: newTemplateCategory.value,
            contentHtml: content.value,
            styleTemplate: styleTemplate.value,
            pageSize: pageSize.value,
            orientation: orientation.value,
            marginTop: marginTop.value,
            marginBottom: marginBottom.value,
            marginLeft: marginLeft.value,
            marginRight: marginRight.value,
            headerText: headerText.value,
            footerText: footerText.value
        };
        const res = await createTemplate(payload);
        if (res?.data?.id) {
            toast.add({ severity: 'success', summary: t('reports.templateSaved'), detail: t('reports.templateSavedMsg'), life: 2500 });
            saveAsVisible.value = false;
            newTemplateName.value = '';
            templateTab.value = 'mine';
            await loadTemplates();
        } else {
            toast.add({ severity: 'error', summary: t('reports.templateSaveFailed'), detail: t('reports.templateSaveFailedMsg'), life: 3000 });
        }
    } catch (e) {
        console.error('Failed to save template', e);
        toast.add({ severity: 'error', summary: t('reports.templateSaveFailed'), detail: e?.response?.data?.message || t('reports.templateSaveFailedMsg'), life: 3000 });
    }
}

async function handleSave() {
    saving.value = true;
    try {
        const config = {
            pageSize: pageSize.value,
            orientation: orientation.value,
            marginTop: marginTop.value,
            marginBottom: marginBottom.value,
            marginLeft: marginLeft.value,
            marginRight: marginRight.value,
            headerText: headerText.value,
            footerText: footerText.value,
            styleTemplate: styleTemplate.value,
            content: content.value
        };
        const data = {
            name: reportTitle.value,
            description: reportTitle.value,
            reportType: 'PDF',
            templateConfigJson: JSON.stringify(config)
        };
        if (reportId) {
            await update(reportId, data);
        } else {
            const res = await create(data);
            if (res && res.data && res.data.id) {
                router.replace(`/reports/edit/${res.data.id}`);
            }
        }
        toast.add({ severity: 'success', summary: t('reports.saved'), detail: t('reports.savedMsg'), life: 3000 });
    } catch (err) {
        console.error('Failed to save report:', err);
        toast.add({ severity: 'error', summary: t('reports.saveFailed'), detail: err.message || t('reports.saveFailedMsg'), life: 3000 });
    } finally {
        saving.value = false;
    }
}

function handlePreview() {
    previewContent.value = content.value || t('reports.noContent');
    previewVisible.value = true;
}

async function handleExport(format) {
    if (!reportId) {
        toast.add({ severity: 'warn', summary: t('reports.saveFirst'), detail: t('reports.saveFirstExport'), life: 3000 });
        return;
    }
    try {
        const blob = await exportReport(reportId, format);
        const url = window.URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.setAttribute('download', `report.${format.toLowerCase()}`);
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        window.URL.revokeObjectURL(url);
        toast.add({ severity: 'success', summary: t('reports.exported'), detail: t('reports.exportedAs', { format }), life: 3000 });
    } catch (err) {
        console.error('Failed to export report:', err);
        toast.add({ severity: 'error', summary: t('reports.exportFailed'), detail: err.message || t('reports.exportFailedMsg'), life: 3000 });
    }
}
</script>

<template>
    <div class="card">
        <ConfirmDialog />
        <Toolbar class="mb-4">
            <template #start>
                <div class="flex items-center gap-3">
                    <i class="pi pi-file-edit text-primary text-xl"></i>
                    <InputText v-model="reportTitle" class="w-64" />
                </div>
            </template>
            <template #end>
                <div class="flex flex-wrap gap-2">
                    <Button :label="t('common.save')" icon="pi pi-check" severity="primary" @click="handleSave" />
                    <Button :label="t('common.preview')" icon="pi pi-eye" severity="secondary" outlined @click="handlePreview" />
                    <Divider layout="vertical" />
                    <Button label="PDF" icon="pi pi-file-pdf" severity="danger" outlined @click="handleExport('PDF')" />
                    <Button label="Word" icon="pi pi-file-word" severity="info" outlined @click="handleExport('Word')" />
                    <Button label="PPT" icon="pi pi-file-powerpoint" severity="warn" outlined @click="handleExport('PPT')" />
                    <Button :label="t('reports.print')" icon="pi pi-print" severity="contrast" outlined @click="handleExport('PDF')" />
                </div>
            </template>
        </Toolbar>

        <div class="grid grid-cols-12 gap-4" style="height: 600px">
            <div class="col-span-12 lg:col-span-3 flex flex-col gap-3 border border-surface-200 dark:border-surface-700 rounded-lg p-3 overflow-y-auto">
                <div class="flex items-center justify-between gap-2">
                    <span class="text-sm font-medium text-surface-600">{{ t('reports.templateLibrary') }}</span>
                    <Button :label="t('reports.saveAsTemplate')" icon="pi pi-save" size="small" text severity="secondary" @click="saveAsVisible = true" />
                </div>
                <SelectButton
                    v-model="templateTab"
                    :options="[
                        { label: t('reports.systemTemplates'), value: 'system' },
                        { label: t('reports.myTemplates'), value: 'mine' }
                    ]"
                    optionLabel="label"
                    optionValue="value"
                    class="w-full"
                />
                <InputText v-model="templateSearch" :placeholder="t('reports.searchTemplates')" class="w-full" size="small" />
                <div class="flex flex-wrap gap-1">
                    <Button :label="t('reports.tplCategoryAll')" size="small" text rounded :class="templateCategory === 'all' ? 'text-primary font-medium' : 'text-surface-500'" @click="templateCategory = 'all'" />
                    <Button v-for="c in CATEGORIES" :key="c" :label="categoryLabel(c)" size="small" text rounded :class="templateCategory === c ? 'text-primary font-medium' : 'text-surface-500'" @click="templateCategory = c" />
                </div>
                <div v-if="templateLoading" class="text-sm text-surface-400 p-3 text-center">{{ t('common.loading') }}</div>
                <div v-else-if="!filteredTemplates.length" class="text-sm text-surface-400 p-3 text-center">{{ t('reports.templateEmpty') }}</div>
                <div v-else class="grid grid-cols-2 gap-3">
                    <div v-for="tpl in filteredTemplates" :key="tpl.id" class="cursor-pointer group" @click="applyTemplate(tpl)">
                        <div class="relative rounded-lg border overflow-hidden" :class="selectedTemplateId === tpl.id ? 'border-primary' : 'border-surface-200 dark:border-surface-700'">
                            <div class="w-[150px] h-[212px] mx-auto bg-white overflow-hidden">
                                <div class="a4-preview" v-html="tpl.contentHtml || ''"></div>
                            </div>
                            <i v-if="selectedTemplateId === tpl.id" class="pi pi-check absolute top-1 right-1 text-primary bg-white rounded-full text-xs p-0.5"></i>
                            <Button v-if="!tpl.isSystem" icon="pi pi-times" rounded text severity="danger" size="small" class="absolute top-1 left-1 opacity-0 group-hover:opacity-100" @click.stop="confirmDeleteTemplate(tpl)" />
                        </div>
                        <div class="text-xs text-center mt-1 truncate">{{ templateNameOf(tpl) }}</div>
                    </div>
                </div>
            </div>

            <div class="col-span-12 lg:col-span-6 flex flex-col border border-surface-200 dark:border-surface-700 rounded-lg overflow-hidden">
                <div class="flex items-center gap-2 p-2 border-b border-surface-200 dark:border-surface-700 bg-surface-50 dark:bg-surface-800">
                    <Button icon="pi pi-bold" severity="secondary" text rounded size="small" @click="document.execCommand('bold')" />
                    <Button icon="pi pi-italic" severity="secondary" text rounded size="small" @click="document.execCommand('italic')" />
                    <Button icon="pi pi-underline" severity="secondary" text rounded size="small" @click="document.execCommand('underline')" />
                    <Divider layout="vertical" />
                    <Button icon="pi pi-align-left" severity="secondary" text rounded size="small" @click="document.execCommand('justifyLeft')" />
                    <Button icon="pi pi-align-center" severity="secondary" text rounded size="small" @click="document.execCommand('justifyCenter')" />
                    <Button icon="pi pi-align-right" severity="secondary" text rounded size="small" @click="document.execCommand('justifyRight')" />
                    <Divider layout="vertical" />
                    <Button icon="pi pi-chart-bar" severity="secondary" text rounded size="small" v-tooltip.top="t('reports.insertChart')" @click="document.execCommand('insertHTML', false, '<p>[Chart placeholder]</p>')" />
                    <Button icon="pi pi-table" severity="secondary" text rounded size="small" v-tooltip.top="t('reports.insertTable')" @click="document.execCommand('insertHTML', false, '<table border=1><tr><td>Data</td></tr></table>')" />
                    <Button
                        icon="pi pi-image"
                        severity="secondary"
                        text
                        rounded
                        size="small"
                        v-tooltip.top="t('reports.insertImage')"
                        @click="document.execCommand('insertHTML', false, '<img src=\'https://placehold.co/400x200\' alt=\'placeholder\' />')"
                    />
                </div>
                <div class="flex-1 p-4 overflow-y-auto">
                    <div style="height: 100%">
                        <PrimeEditor v-model="content" :placeholder="t('reports.editorPlaceholder')" />
                    </div>
                </div>
            </div>

            <div class="col-span-12 lg:col-span-3 border border-surface-200 dark:border-surface-700 rounded-lg p-4 overflow-y-auto">
                <div class="text-sm font-medium text-surface-600 mb-3">{{ t('reports.pageSettings') }}</div>
                <div class="flex flex-col gap-3">
                    <div>
                        <label class="text-xs text-surface-500 block mb-1">{{ t('reports.pageSize') }}</label>
                        <Dropdown v-model="pageSize" :options="pageSizes" class="w-full" />
                    </div>
                    <div>
                        <label class="text-xs text-surface-500 block mb-1">{{ t('reports.orientation') }}</label>
                        <SelectButton v-model="orientation" :options="orientations" class="w-full" />
                    </div>
                    <Divider />
                    <div>
                        <label class="text-xs text-surface-500 block mb-1">{{ t('reports.marginTop') }}</label>
                        <InputNumber v-model="marginTop" :min="0" :max="100" class="w-full" />
                    </div>
                    <div>
                        <label class="text-xs text-surface-500 block mb-1">{{ t('reports.marginBottom') }}</label>
                        <InputNumber v-model="marginBottom" :min="0" :max="100" class="w-full" />
                    </div>
                    <div class="grid grid-cols-2 gap-2">
                        <div>
                            <label class="text-xs text-surface-500 block mb-1">{{ t('reports.marginLeft') }}</label>
                            <InputNumber v-model="marginLeft" :min="0" :max="100" class="w-full" />
                        </div>
                        <div>
                            <label class="text-xs text-surface-500 block mb-1">{{ t('reports.marginRight') }}</label>
                            <InputNumber v-model="marginRight" :min="0" :max="100" class="w-full" />
                        </div>
                    </div>
                    <Divider />
                    <div>
                        <label class="text-xs text-surface-500 block mb-1">{{ t('reports.header') }}</label>
                        <InputText v-model="headerText" class="w-full" :placeholder="t('reports.headerPlaceholder')" />
                    </div>
                    <div>
                        <label class="text-xs text-surface-500 block mb-1">{{ t('reports.footer') }}</label>
                        <InputText v-model="footerText" class="w-full" :placeholder="t('reports.footerPlaceholder')" />
                    </div>
                    <Divider />
                    <div>
                        <label class="text-xs text-surface-500 block mb-1">{{ t('reports.styleTemplate') }}</label>
                        <Dropdown v-model="styleTemplate" :options="['Professional', 'Modern', 'Minimal', 'Bold', 'Elegant']" class="w-full" />
                    </div>
                </div>
            </div>
        </div>
    </div>

    <Dialog v-model:visible="saveAsVisible" :header="t('reports.saveAsTemplate')" :modal="true" :style="{ width: '420px' }">
        <div class="flex flex-col gap-3">
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('reports.templateName') }}</label>
                <InputText v-model="newTemplateName" class="w-full" />
            </div>
            <div>
                <label class="text-xs text-surface-500 block mb-1">{{ t('reports.selectCategory') }}</label>
                <Dropdown v-model="newTemplateCategory" :options="CATEGORIES" class="w-full">
                    <template #option="{ option }">
                        <span>{{ categoryLabel(option) }}</span>
                    </template>
                </Dropdown>
            </div>
        </div>
        <template #footer>
            <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" @click="saveAsVisible = false" />
            <Button :label="t('reports.saveAsTemplate')" icon="pi pi-save" severity="primary" @click="handleSaveAsTemplate" />
        </template>
    </Dialog>

    <Dialog v-model:visible="previewVisible" :header="t('reports.previewTitle')" :modal="true" :style="{ width: '800px' }">
        <div class="p-4 border border-surface-200 dark:border-surface-700 rounded" v-html="previewContent"></div>
        <template #footer>
            <Button :label="t('common.cancel')" icon="pi pi-times" severity="secondary" @click="previewVisible = false" />
        </template>
    </Dialog>
</template>

<style lang="scss" scoped>
.a4-preview {
    width: 420px;
    height: 594px;
    transform: scale(0.357);
    transform-origin: top left;
    padding: 24px 20px;
    overflow: hidden;
    font-size: 12px;
    color: #1e1e2e;
    background: #fff;
}

.a4-preview h1 {
    font-size: 20px;
    margin: 0 0 8px;
}
.a4-preview h2 {
    font-size: 16px;
    margin: 8px 0 4px;
}
.a4-preview h3 {
    font-size: 14px;
    margin: 8px 0 4px;
}
.a4-preview p {
    margin: 4px 0;
}
.a4-preview ul {
    margin: 4px 0;
    padding-left: 18px;
}
.a4-preview table {
    border-collapse: collapse;
    width: 100%;
    margin: 4px 0;
    font-size: 11px;
}
.a4-preview th,
.a4-preview td {
    border: 1px solid #d1d5db;
    padding: 3px 6px;
    text-align: left;
}
.a4-preview th {
    background: #f3f4f6;
}
</style>
