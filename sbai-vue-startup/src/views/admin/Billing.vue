<script setup>
import { ref, onMounted } from 'vue';
import Skeleton from 'primevue/skeleton';
import { useToast } from 'primevue/usetoast';
import { getUsage } from '@/api/system';
import { t } from '@/i18n';

const toast = useToast();
const loading = ref(false);
const usage = ref({});

const tiers = [
    {
        name: 'tier.personal',
        price: '¥0',
        priceUnit: 'tier.priceUnitFree',
        features: ['tier.personalFeature1', 'tier.personalFeature2', 'tier.personalFeature3'],
        buttonLabel: 'tier.currentPlan',
        disabled: true
    },
    {
        name: 'tier.enterprise',
        price: '¥2,999',
        priceUnit: 'tier.priceUnitMonth',
        features: ['tier.enterpriseFeature1', 'tier.enterpriseFeature2', 'tier.enterpriseFeature3', 'tier.enterpriseFeature4'],
        buttonLabel: 'tier.upgradeTo',
        disabled: false
    },
    {
        name: 'tier.flagship',
        price: '¥9,999',
        priceUnit: 'tier.priceUnitMonth',
        features: ['tier.flagshipFeature1', 'tier.flagshipFeature2', 'tier.flagshipFeature3', 'tier.flagshipFeature4', 'tier.flagshipFeature5'],
        buttonLabel: 'tier.upgradeTo',
        disabled: false
    }
];

onMounted(async () => {
    loading.value = true;
    try {
        const res = await getUsage();
        usage.value = res.data || {};
    } catch (e) {
        console.error('Failed to load usage:', e);
    } finally {
        loading.value = false;
    }
});

function handleUpgrade(tier) {
    toast.add({ severity: 'info', summary: t('tier.upgradeTo'), detail: t(tier.name), life: 3000 });
}
</script>

<template>
    <div class="card p-6">
        <h2 class="text-2xl font-bold mb-6">{{ t('billing.title') }}</h2>

        <div class="mb-6">
            <h3 class="text-lg font-semibold mb-3">{{ t('billing.currentPlan') }}</h3>
            <div class="flex items-center gap-4 p-4 border rounded-lg bg-primary/5">
                <i class="pi pi-building text-3xl text-primary"></i>
                <div>
                    <div class="text-lg font-semibold">{{ t('tier.enterprise') }}</div>
                    <div class="text-sm text-color-secondary">{{ t('billing.planDesc') }}</div>
                </div>
            </div>
        </div>

        <div class="mb-6">
            <h3 class="text-lg font-semibold mb-3">{{ t('billing.usageStats') }}</h3>
            <div v-if="loading" class="space-y-3">
                <Skeleton class="h-10" v-for="i in 4" :key="i" />
            </div>
            <DataTable v-else :value="Object.entries(usage).map(([key, val]) => ({ metric: t('billing.metric.' + key), value: val }))" stripedRows class="p-datatable-sm">
                <Column field="metric" :header="t('billing.metricHeader')" />
                <Column field="value" :header="t('billing.valueHeader')" />
            </DataTable>
        </div>

        <div>
            <h3 class="text-lg font-semibold mb-4">{{ t('billing.plans') }}</h3>
            <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div v-for="tier in tiers" :key="tier.name" class="border rounded-lg p-5 flex flex-col">
                    <div class="text-lg font-bold mb-2">{{ t(tier.name) }}</div>
                    <div class="text-3xl font-bold text-primary mb-1">{{ tier.price }}</div>
                    <div class="text-sm text-color-secondary mb-4">{{ t(tier.priceUnit) }}</div>
                    <ul class="flex-1 mb-4 space-y-2">
                        <li v-for="f in tier.features" :key="f" class="flex items-center gap-2 text-sm">
                            <i class="pi pi-check text-green-500"></i>
                            {{ t(f) }}
                        </li>
                    </ul>
                    <Button :label="t(tier.buttonLabel)" :disabled="tier.disabled" class="w-full" :severity="tier.disabled ? 'secondary' : 'primary'" @click="handleUpgrade(tier)" />
                </div>
            </div>
        </div>
    </div>
</template>
