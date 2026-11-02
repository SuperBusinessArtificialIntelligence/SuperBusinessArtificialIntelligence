<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const cases = ref([
    {
        id: 1,
        title: t('cases.items.finance.title'),
        industry: t('cases.items.finance.industry'),
        description: t('cases.items.finance.description'),
        icon: 'pi pi-chart-bar',
        color: '#4CAF50'
    },
    {
        id: 2,
        title: t('cases.items.manufacturing.title'),
        industry: t('cases.items.manufacturing.industry'),
        description: t('cases.items.manufacturing.description'),
        icon: 'pi pi-cog',
        color: '#2196F3'
    },
    {
        id: 3,
        title: t('cases.items.healthcare.title'),
        industry: t('cases.items.healthcare.industry'),
        description: t('cases.items.healthcare.description'),
        icon: 'pi pi-heart',
        color: '#FF9800'
    },
    {
        id: 4,
        title: t('cases.items.government.title'),
        industry: t('cases.items.government.industry'),
        description: t('cases.items.government.description'),
        icon: 'pi pi-building',
        color: '#9C27B0'
    },
    {
        id: 5,
        title: t('cases.items.telecom.title'),
        industry: t('cases.items.telecom.industry'),
        description: t('cases.items.telecom.description'),
        icon: 'pi pi-wifi',
        color: '#607D8B'
    },
    {
        id: 6,
        title: t('cases.items.education.title'),
        industry: t('cases.items.education.industry'),
        description: t('cases.items.education.description'),
        icon: 'pi pi-book',
        color: '#00BCD4'
    }
]);
</script>

<template>
    <div class="card p-6">
        <h2 class="text-2xl font-bold mb-2">{{ t('cases.title') }}</h2>
        <p class="text-color-secondary mb-6">{{ t('cases.subtitle') }}</p>

        <DataView :value="cases" layout="grid" :rows="3" :paginator="true">
            <template #grid="slotProps">
                <div class="col-12 sm:col-6 lg:col-4 p-3">
                    <div class="card h-full hover:shadow-2 transition-duration-300">
                        <div class="flex align-items-center gap-3 mb-3">
                            <div class="flex align-items-center justify-content-center border-round" :style="{ width: '3.5rem', height: '3.5rem', backgroundColor: slotProps.data.color + '20' }">
                                <i :class="slotProps.data.icon" :style="{ fontSize: '1.5rem', color: slotProps.data.color }"></i>
                            </div>
                            <div>
                                <div class="font-semibold text-lg">{{ slotProps.data.title }}</div>
                                <div class="text-sm text-color-secondary">{{ slotProps.data.industry }}</div>
                            </div>
                        </div>
                        <p class="text-color line-height-3">{{ slotProps.data.description }}</p>
                    </div>
                </div>
            </template>
        </DataView>
    </div>
</template>
