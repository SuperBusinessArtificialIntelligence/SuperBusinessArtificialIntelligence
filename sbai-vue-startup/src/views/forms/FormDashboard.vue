<script setup>
import { ref, onMounted, computed } from 'vue';
import { FilterMatchMode, FilterOperator } from '@primevue/core/api';
import { FormService } from '@/service/FormService';
import { t } from '@/i18n';

const forms = ref([]);
const loading = ref(true);
const formTypeMap = ref({});
const filters = ref({
    global: { value: null, matchMode: FilterMatchMode.CONTAINS },
    name: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
    status: { operator: FilterOperator.OR, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
    'fields.length': { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
    updatedAt: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.DATE_IS }] }
});

const statuses = ref([
    { label: t('form.common.all'), value: 'all' },
    { label: t('form.common.draft'), value: 'draft' },
    { label: t('form.common.developing'), value: 'developing' },
    { label: t('form.common.testing'), value: 'testing' },
    { label: t('form.common.published'), value: 'published' },
    { label: t('form.common.archived'), value: 'archived' }
]);
const statusOptions = computed(() => statuses.value.filter((s) => s.value !== 'all'));

onMounted(async () => {
    const [types] = await Promise.all([FormService.getFormTypes(), loadForms()]);
    const map = {};
    (types || []).forEach((t) => {
        map[t.id] = t.name;
    });
    formTypeMap.value = map;
});

async function loadForms() {
    forms.value = await FormService.getForms();
    loading.value = false;
}

const totalForms = computed(() => forms.value.length);
const totalFields = computed(() => forms.value.reduce((sum, f) => sum + (f.fields?.length || 0), 0));
const publishedForms = computed(() => forms.value.filter((f) => f.status === 'published').length);
const draftForms = computed(() => forms.value.filter((f) => f.status === 'draft').length);

const statusDistribution = computed(() => {
    const map = {};
    forms.value.forEach((f) => {
        map[f.status] = (map[f.status] || 0) + 1;
    });
    return Object.entries(map).map(([status, count]) => ({ status, count }));
});

const categoryDistribution = computed(() => {
    const map = {};
    forms.value.forEach((f) => {
        const label = formTypeMap.value[f.category] || t('form.common.uncategorized');
        map[label] = (map[label] || 0) + 1;
    });
    return Object.entries(map).map(([label, count]) => ({ label, count }));
});

function clearFilter() {
    filters.value = {
        global: { value: null, matchMode: FilterMatchMode.CONTAINS },
        name: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.CONTAINS }] },
        status: { operator: FilterOperator.OR, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
        'fields.length': { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.EQUALS }] },
        updatedAt: { operator: FilterOperator.AND, constraints: [{ value: null, matchMode: FilterMatchMode.DATE_IS }] }
    };
}

const recentForms = computed(() => {
    return [...forms.value].sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt)).slice(0, 5);
});
</script>

<template>
    <div>
        <div class="font-semibold text-xl mb-4">{{ t('form.dashboard.title') }}</div>

        <div v-if="loading" class="flex items-center justify-center py-8">
            <i class="pi pi-spin pi-spinner text-3xl text-primary-500"></i>
        </div>

        <template v-else>
            <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6 mb-6">
                <div class="card">
                    <div class="flex items-center justify-between">
                        <div>
                            <span class="text-surface-500 text-sm">{{ t('form.dashboard.totalForms') }}</span>
                            <div class="text-3xl font-bold mt-1">{{ totalForms }}</div>
                        </div>
                        <div class="w-12 h-12 rounded-full bg-primary-100 dark:bg-primary-900/30 flex items-center justify-center">
                            <i class="pi pi-file text-primary-500 text-xl"></i>
                        </div>
                    </div>
                </div>

                <div class="card">
                    <div class="flex items-center justify-between">
                        <div>
                            <span class="text-surface-500 text-sm">{{ t('form.dashboard.totalFields') }}</span>
                            <div class="text-3xl font-bold mt-1">{{ totalFields }}</div>
                        </div>
                        <div class="w-12 h-12 rounded-full bg-green-100 dark:bg-green-900/30 flex items-center justify-center">
                            <i class="pi pi-th-large text-green-500 text-xl"></i>
                        </div>
                    </div>
                </div>

                <div class="card">
                    <div class="flex items-center justify-between">
                        <div>
                            <span class="text-surface-500 text-sm">{{ t('form.common.published') }}</span>
                            <div class="text-3xl font-bold mt-1">{{ publishedForms }}</div>
                        </div>
                        <div class="w-12 h-12 rounded-full bg-cyan-100 dark:bg-cyan-900/30 flex items-center justify-center">
                            <i class="pi pi-check-circle text-cyan-500 text-xl"></i>
                        </div>
                    </div>
                </div>

                <div class="card">
                    <div class="flex items-center justify-between">
                        <div>
                            <span class="text-surface-500 text-sm">{{ t('form.common.draft') }}</span>
                            <div class="text-3xl font-bold mt-1">{{ draftForms }}</div>
                        </div>
                        <div class="w-12 h-12 rounded-full bg-amber-100 dark:bg-amber-900/30 flex items-center justify-center">
                            <i class="pi pi-pencil text-amber-500 text-xl"></i>
                        </div>
                    </div>
                </div>
            </div>

            <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
                <div class="card">
                    <h4 class="font-semibold mb-4">{{ t('form.dashboard.statusDist') }}</h4>
                    <div class="flex flex-col gap-3">
                        <div v-for="item in statusDistribution" :key="item.status" class="flex items-center gap-3">
                            <Tag :value="item.status" :severity="item.status === 'published' ? 'success' : item.status === 'draft' ? 'info' : item.status === 'testing' ? 'warn' : 'contrast'" />
                            <div class="flex-1 bg-surface-100 dark:bg-surface-700 rounded-full h-3">
                                <div class="h-full rounded-full bg-primary-500" :style="{ width: (item.count / totalForms) * 100 + '%' }"></div>
                            </div>
                            <span class="text-sm font-medium">{{ item.count }}</span>
                        </div>
                    </div>
                </div>

                <div class="card">
                    <h4 class="font-semibold mb-4">{{ t('form.dashboard.categoryDist') }}</h4>
                    <div class="flex flex-col gap-3">
                        <div v-for="item in categoryDistribution" :key="item.label" class="flex items-center gap-3">
                            <span class="text-sm w-20">{{ item.label }}</span>
                            <div class="flex-1 bg-surface-100 dark:bg-surface-700 rounded-full h-3">
                                <div class="h-full rounded-full bg-cyan-500" :style="{ width: (item.count / totalForms) * 100 + '%' }"></div>
                            </div>
                            <span class="text-sm font-medium">{{ item.count }}</span>
                        </div>
                    </div>
                </div>
            </div>

            <div class="card">
                <h4 class="font-semibold mb-4">{{ t('form.dashboard.recentUpdated') }}</h4>
                <DataTable :value="recentForms" dataKey="id" :rows="5" v-model:filters="filters" :globalFilterFields="['name', 'status']" filterDisplay="menu" scrollable scrollHeight="flex">
                    <template #header>
                        <div class="flex justify-between">
                            <Button type="button" icon="pi pi-filter-slash" :label="t('form.common.clear')" outlined size="small" @click="clearFilter()" />
                            <IconField>
                                <InputIcon><i class="pi pi-search" /></InputIcon>
                                <InputText v-model="filters['global'].value" :placeholder="t('form.common.globalSearch')" />
                            </IconField>
                        </div>
                    </template>
                    <Column field="name" :header="t('form.dashboard.name')" sortable style="min-width: 12rem">
                        <template #filter="{ filterModel }">
                            <InputText v-model="filterModel.value" type="text" placeholder="Search..." />
                        </template>
                    </Column>
                    <Column field="status" :header="t('form.common.status')" sortable style="min-width: 8rem" :showFilterMatchModes="false">
                        <template #body="slotProps">
                            <Tag :value="slotProps.data.status" :severity="slotProps.data.status === 'published' ? 'success' : 'info'" />
                        </template>
                        <template #filter="{ filterModel }">
                            <Select v-model="filterModel.value" :options="statusOptions" optionLabel="label" optionValue="value" placeholder="Select..." showClear />
                        </template>
                    </Column>
                    <Column field="fields.length" :header="t('form.common.fieldCount')" style="min-width: 6rem" dataType="numeric">
                        <template #body="slotProps">{{ slotProps.data.fields?.length || 0 }}</template>
                        <template #filter="{ filterModel }">
                            <InputNumber v-model="filterModel.value" placeholder="Enter value" />
                        </template>
                    </Column>
                    <Column field="updatedAt" :header="t('form.common.updateTime')" sortable style="min-width: 12rem" dataType="date">
                        <template #body="slotProps">{{ new Date(slotProps.data.updatedAt).toLocaleString() }}</template>
                        <template #filter="{ filterModel }">
                            <DatePicker v-model="filterModel.value" dateFormat="yy-mm-dd" placeholder="Select date" />
                        </template>
                    </Column>
                </DataTable>
            </div>
        </template>
    </div>
</template>
