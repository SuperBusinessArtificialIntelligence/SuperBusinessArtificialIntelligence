<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { t } from '@/i18n';

const router = useRouter();

router.replace('/profile');

const favorites = ref([
    { name: 'Sales Dashboard Q2', type: 'Dashboard', date: '2026-07-20' },
    { name: 'Revenue Analysis', type: 'Analysis', date: '2026-07-18' },
    { name: 'Monthly Executive Report', type: 'Report', date: '2026-07-15' },
    { name: 'Customer Segmentation', type: 'Analysis', date: '2026-07-10' },
    { name: 'Inventory Overview', type: 'Dashboard', date: '2026-07-05' }
]);

const typeSeverity = { Dashboard: 'info', Analysis: 'success', Report: 'warn' };

function removeFavorite(item) {
    favorites.value = favorites.value.filter((f) => f !== item);
}
</script>

<template>
    <div class="card">
        <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('profile.favorites') }}</div>
        <DataTable :value="favorites" stripedRows>
            <Column field="name" :header="t('profile.name')" sortable></Column>
            <Column field="type" :header="t('profile.type')" sortable>
                <template #body="{ data }">
                    <Tag :value="data.type" :severity="typeSeverity[data.type] || 'info'"></Tag>
                </template>
            </Column>
            <Column field="date" :header="t('profile.favoritedDate')" sortable></Column>
            <Column :header="t('profile.actions')" :exportable="false" style="width: 160px">
                <template #body="{ data }">
                    <Button icon="pi pi-external-link" text rounded severity="info" v-tooltip.left="t('profile.open')"></Button>
                    <Button icon="pi pi-trash" text rounded severity="danger" v-tooltip.left="t('profile.remove')" @click="removeFavorite(data)"></Button>
                </template>
            </Column>
        </DataTable>
    </div>
</template>

<style lang="scss" scoped></style>
