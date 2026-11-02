<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const capabilities = ref([
    {
        name: t('competition.features.dataSource.name'),
        category: t('competition.features.dataSource.category'),
        sbai: '✓',
        competitor1: '✓',
        competitor2: '✓',
        competitor3: '✗'
    },
    {
        name: t('competition.features.etlPipeline.name'),
        category: t('competition.features.etlPipeline.category'),
        sbai: '✓',
        competitor1: '✓',
        competitor2: '✗',
        competitor3: '✓'
    },
    {
        name: t('competition.features.ocrProcessing.name'),
        category: t('competition.features.ocrProcessing.category'),
        sbai: '✓',
        competitor1: '✗',
        competitor2: '✗',
        competitor3: '✗'
    },
    {
        name: t('competition.features.aiAnalysis.name'),
        category: t('competition.features.aiAnalysis.category'),
        sbai: '✓',
        competitor1: '✓',
        competitor2: '✓',
        competitor3: '✗'
    },
    {
        name: t('competition.features.realtimeDashboard.name'),
        category: t('competition.features.realtimeDashboard.category'),
        sbai: '✓',
        competitor1: '✓',
        competitor2: '✗',
        competitor3: '✓'
    },
    {
        name: t('competition.features.multiTenant.name'),
        category: t('competition.features.multiTenant.category'),
        sbai: '✓',
        competitor1: '✓',
        competitor2: '✓',
        competitor3: '✓'
    },
    {
        name: t('competition.features.formBuilder.name'),
        category: t('competition.features.formBuilder.category'),
        sbai: '✓',
        competitor1: '✗',
        competitor2: '✗',
        competitor3: '✓'
    },
    {
        name: t('competition.features.embeddedBi.name'),
        category: t('competition.features.embeddedBi.category'),
        sbai: '✓',
        competitor1: '✗',
        competitor2: '✓',
        competitor3: '✗'
    }
]);

const columns = ref([
    { field: 'name', header: t('competition.column.feature') },
    { field: 'category', header: t('competition.column.category') },
    { field: 'sbai', header: t('competition.column.sbai') },
    { field: 'competitor1', header: t('competition.column.competitor1') },
    { field: 'competitor2', header: t('competition.column.competitor2') },
    { field: 'competitor3', header: t('competition.column.competitor3') }
]);

const selectedCategory = ref(null);
const categories = ref([
    t('competition.features.dataSource.category'),
    t('competition.features.etlPipeline.category'),
    t('competition.features.ocrProcessing.category'),
    t('competition.features.aiAnalysis.category'),
    t('competition.features.realtimeDashboard.category'),
    t('competition.features.multiTenant.category'),
    t('competition.features.formBuilder.category'),
    t('competition.features.embeddedBi.category')
]);

const filteredCapabilities = ref(capabilities.value);
function filterByCategory(event) {
    if (event.value) {
        filteredCapabilities.value = capabilities.value.filter((c) => c.category === event.value);
    } else {
        filteredCapabilities.value = capabilities.value;
    }
}
</script>

<template>
    <div class="card p-6">
        <div class="flex justify-between items-center mb-6">
            <div>
                <h2 class="text-2xl font-bold mb-1">{{ t('competition.title') }}</h2>
                <p class="text-color-secondary">{{ t('competition.subtitle') }}</p>
            </div>
            <div class="flex gap-2">
                <Dropdown v-model="selectedCategory" :options="categories" :placeholder="t('competition.filterPlaceholder')" showClear class="w-64" @change="filterByCategory" />
            </div>
        </div>

        <DataTable :value="filteredCapabilities" stripedRows :paginator="true" :rows="10" dataKey="name" class="p-datatable-sm">
            <Column v-for="col in columns" :key="col.field" :field="col.field" :header="col.header">
                <template #body="{ data }">
                    <Tag v-if="data[col.field] === '✓'" :value="t('competition.supported')" severity="success" />
                    <Tag v-else-if="data[col.field] === '✗'" :value="t('competition.notSupported')" severity="danger" />
                    <span v-else>{{ data[col.field] }}</span>
                </template>
            </Column>
        </DataTable>
    </div>
</template>
