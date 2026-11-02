<script setup>
import { ref, onMounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useToast } from 'primevue/usetoast';
import { FormService } from '@/service/FormService';
import FormPreviewRenderer from '@/components/forms/FormPreviewRenderer.vue';
import { t } from '@/i18n';

const route = useRoute();
const router = useRouter();
const toast = useToast();

const formSchema = ref(null);
const loading = ref(true);
const submitted = ref(false);
const previewRenderer = ref(null);
const submitResult = ref(null);
const viewData = ref(null);
const isViewMode = ref(false);

const dataFields = computed(() => {
    if (!formSchema.value) return [];
    return formSchema.value.fields.filter((f) => f.type !== 'table' && f.type !== 'subform');
});

onMounted(async () => {
    try {
        const id = route.params.id;
        const recordId = route.query.recordId;
        const [form, records] = await Promise.all([FormService.getFormById(id), FormService.getFormDataList(id)]);

        if (form) {
            formSchema.value = form;
            if (recordId && records.length > 0) {
                const record = records.find((r) => r.id === recordId);
                if (record) {
                    viewData.value = record;
                    isViewMode.value = true;
                }
            }
        } else {
            toast.add({ severity: 'error', summary: t('form.common.loadFailed'), detail: t('form.common.formNotFound'), life: 3000 });
        }
    } catch (e) {
        console.error('Failed to load form preview', e);
        toast.add({ severity: 'error', summary: t('form.common.loadFailed'), detail: t('form.common.loadFailedMsg'), life: 3000 });
    }
    loading.value = false;
});

async function handleSubmit() {
    if (previewRenderer.value) {
        try {
            const data = await previewRenderer.value.onSubmit();
            const record = { ...data, _submitter: t('form.preview.currentUser'), _createdAt: new Date().toISOString().slice(0, 19).replace('T', ' ') };
            await FormService.saveFormDataRecord(formSchema.value.id, record);
            submitted.value = true;
            submitResult.value = data;
            toast.add({ severity: 'success', summary: t('form.common.submitSuccess'), detail: t('form.preview.submitDetail'), life: 3000 });
        } catch {
            toast.add({ severity: 'error', summary: t('form.common.validateFailed'), detail: t('form.preview.validateDetail'), life: 3000 });
        }
    }
}

function resetForm() {
    submitted.value = false;
    submitResult.value = null;
}

function getOptionLabel(item, val) {
    if (!val) return '-';
    const options = item.options || item.props?.options || [];
    const opt = options.find((o) => o.value === val);
    return opt ? opt.label : val;
}

function getCheckboxLabels(item, val) {
    if (!val || !Array.isArray(val)) return '-';
    const options = item.options || item.props?.options || [];
    return val
        .map((v) => {
            const opt = options.find((o) => o.value === v);
            return opt ? opt.label : v;
        })
        .join(', ');
}

function formatDate(val) {
    if (!val) return '-';
    if (typeof val === 'string' && val.includes('T')) return val.split('T')[0];
    return val;
}

function formatDateTime(val) {
    if (!val) return '-';
    if (typeof val === 'string') {
        if (val.includes('T')) return val.replace('T', ' ').substring(0, 19);
        return val;
    }
    return val;
}
</script>

<template>
    <div class="card mx-auto" style="max-width: 800px">
        <div v-if="loading" class="flex items-center justify-center py-8">
            <i class="pi pi-spin pi-spinner text-3xl text-primary-500"></i>
        </div>

        <div v-else-if="!formSchema" class="text-center py-8 text-surface-400">
            <i class="pi pi-exclamation-circle text-3xl mb-2"></i>
            <p>{{ t('form.common.formNotFound') }}</p>
        </div>

        <div v-else-if="isViewMode && viewData">
            <div class="flex items-center justify-between mb-4">
                <div>
                    <h2 class="m-0">{{ formSchema.name }} - {{ t('form.preview.detail') }}</h2>
                </div>
                <Button :label="t('form.preview.back')" icon="pi pi-arrow-left" severity="secondary" text @click="router.back()" />
            </div>

            <table class="w-full border-collapse">
                <tbody>
                    <template v-for="item in dataFields" :key="item.id">
                        <tr v-if="item.type === 'grid' && item.children" class="border-b border-surface-200">
                            <td v-for="child in item.children" :key="child.id" class="px-3 py-2 align-top" style="width: 50%">
                                <div class="text-sm font-medium text-surface-500 mb-1">{{ child.label || child.name }}</div>
                                <div class="text-sm">{{ viewData[child.id] || '-' }}</div>
                            </td>
                        </tr>
                        <tr v-else-if="item.type !== 'divider' && item.type !== 'heading' && item.type !== 'html'" class="border-b border-surface-200">
                            <td class="px-3 py-2 text-sm font-medium text-surface-500 align-top" style="width: 30%">
                                {{ item.label || item.name }}
                                <span v-if="item.required" class="text-red-500">*</span>
                            </td>
                            <td class="px-3 py-2 text-sm">
                                <template v-if="item.type === 'select'">{{ getOptionLabel(item, viewData[item.id]) }}</template>
                                <template v-else-if="item.type === 'radio'">{{ getOptionLabel(item, viewData[item.id]) }}</template>
                                <template v-else-if="item.type === 'checkbox'">{{ getCheckboxLabels(item, viewData[item.id]) }}</template>
                                <template v-else-if="item.type === 'switch'">{{ viewData[item.id] ? t('form.preview.yes') : t('form.preview.no') }}</template>
                                <template v-else-if="item.type === 'rating'">{{ viewData[item.id] || 0 }}{{ t('form.preview.star') }}</template>
                                <template v-else-if="item.type === 'date'">{{ formatDate(viewData[item.id]) }}</template>
                                <template v-else-if="item.type === 'datetime' || item.type === 'time'">{{ formatDateTime(viewData[item.id]) }}</template>
                                <template v-else-if="item.type === 'image'">
                                    <img v-if="viewData[item.id]" :src="viewData[item.id]" class="max-w-32 rounded" />
                                    <span v-else class="text-surface-400">-</span>
                                </template>
                                <template v-else-if="item.type === 'signature'">
                                    <div v-if="viewData[item.id]" class="border rounded p-2 inline-block">{{ viewData[item.id] }}</div>
                                    <span v-else class="text-surface-400">-</span>
                                </template>
                                <template v-else>{{ viewData[item.id] ?? '-' }}</template>
                            </td>
                        </tr>
                    </template>
                </tbody>
            </table>

            <div class="text-xs text-surface-400 mt-4">{{ t('form.common.submitter') }}: {{ viewData._submitter || '-' }} | {{ t('form.common.submitTime') }}: {{ viewData._createdAt || '-' }}</div>
        </div>

        <div v-else>
            <div class="flex items-center justify-between mb-4">
                <div>
                    <h2 class="m-0">{{ formSchema.name || t('form.common.unnamed') }}</h2>
                    <p v-if="formSchema.description" class="text-surface-500 text-sm mt-1">{{ formSchema.description }}</p>
                </div>
            </div>

            <div v-if="submitted && submitResult" class="bg-green-50 dark:bg-green-900/20 border border-green-200 dark:border-green-800 rounded p-4 mb-4">
                <div class="flex items-center gap-2 text-green-700 dark:text-green-300 mb-2">
                    <i class="pi pi-check-circle text-xl"></i>
                    <span class="font-semibold">{{ t('form.common.submitSuccess') }}</span>
                </div>
                <pre class="text-sm">{{ JSON.stringify(submitResult, null, 2) }}</pre>
                <Button :label="t('form.preview.refill')" icon="pi pi-replay" severity="secondary" size="small" class="mt-2" @click="resetForm" />
            </div>

            <div v-if="!submitted">
                <FormPreviewRenderer ref="previewRenderer" :formSchema="formSchema" />
                <div class="flex justify-end mt-4 pt-4 border-t border-surface-200 dark:border-surface-700">
                    <Button :label="t('form.preview.submit')" icon="pi pi-send" @click="handleSubmit" />
                </div>
            </div>
        </div>
    </div>
</template>
