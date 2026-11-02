<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const milestones = ref([
    {
        status: t('roadmap.milestones.phase1.title'),
        date: t('roadmap.milestones.phase1.date'),
        icon: 'pi pi-verified',
        color: '#4CAF50',
        content: t('roadmap.milestones.phase1.detail')
    },
    {
        status: t('roadmap.milestones.phase2.title'),
        date: t('roadmap.milestones.phase2.date'),
        icon: 'pi pi-chart-line',
        color: '#2196F3',
        content: t('roadmap.milestones.phase2.detail')
    },
    {
        status: t('roadmap.milestones.phase3.title'),
        date: t('roadmap.milestones.phase3.date'),
        icon: 'pi pi-bolt',
        color: '#FF9800',
        content: t('roadmap.milestones.phase3.detail')
    },
    {
        status: t('roadmap.milestones.phase4.title'),
        date: t('roadmap.milestones.phase4.date'),
        icon: 'pi pi-star',
        color: '#9C27B0',
        content: t('roadmap.milestones.phase4.detail')
    }
]);
</script>

<template>
    <div class="card p-6">
        <h2 class="text-2xl font-bold mb-6">{{ t('roadmap.title') }}</h2>
        <p class="text-color-secondary mb-6">{{ t('roadmap.subtitle') }}</p>

        <Timeline :value="milestones" align="alternate" class="customized-timeline">
            <template #content="slotProps">
                <div class="card shadow-1 p-4">
                    <div class="font-semibold text-lg mb-2">{{ slotProps.item.status }}</div>
                    <div class="text-sm text-color-secondary mb-2">{{ slotProps.item.date }}</div>
                    <div class="text-color">{{ slotProps.item.content }}</div>
                </div>
            </template>
            <template #opposite="slotProps">
                <small class="text-color-secondary">{{ slotProps.item.date }}</small>
            </template>
        </Timeline>
    </div>
</template>

<style lang="scss" scoped>
.customized-timeline :deep(.p-timeline-event-separator) {
    flex-direction: row;
}
</style>
