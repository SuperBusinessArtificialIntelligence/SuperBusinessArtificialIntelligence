<script setup>
import { ref, onMounted } from 'vue';
import { t } from '@/i18n';

const visible = ref(false);
const currentStep = ref(0);

const steps = [
    { key: 'welcome', icon: 'pi pi-star', color: 'bg-primary-100 text-primary-700' },
    { key: 'dashboard', icon: 'pi pi-home', color: 'bg-blue-100 text-blue-700' },
    { key: 'charts', icon: 'pi pi-chart-bar', color: 'bg-green-100 text-green-700' },
    { key: 'ai', icon: 'pi pi-bolt', color: 'bg-purple-100 text-purple-700' }
];

onMounted(() => {
    const done = localStorage.getItem('sbai_guide_done');
    if (!done) {
        visible.value = true;
    }
});

function skip() {
    localStorage.setItem('sbai_guide_done', '1');
    visible.value = false;
}

function prev() {
    if (currentStep.value > 0) currentStep.value--;
}

function next() {
    if (currentStep.value < steps.length - 1) {
        currentStep.value++;
    } else {
        done();
    }
}

function done() {
    localStorage.setItem('sbai_guide_done', '1');
    visible.value = false;
    currentStep.value = 0;
}
</script>

<template>
    <Dialog v-model:visible="visible" :modal="true" :closable="false" :showHeader="false" :style="{ width: '28rem' }" contentClass="border-round-xl overflow-hidden" :pt="{ mask: { style: 'backdrop-filter: blur(4px)' } }">
        <div class="text-center">
            <div class="flex justify-center mb-4 mt-2">
                <span class="inline-flex items-center justify-center w-16 h-16 rounded-full text-3xl" :class="steps[currentStep].color">
                    <i :class="steps[currentStep].icon"></i>
                </span>
            </div>
            <div class="text-xl font-bold text-surface-900 dark:text-surface-0 mb-2">
                {{ t(`guide.step${currentStep}.title`) }}
            </div>
            <p class="text-surface-600 dark:text-surface-300 text-sm leading-relaxed mb-6">
                {{ t(`guide.step${currentStep}.desc`) }}
            </p>

            <div class="flex justify-center gap-2 mb-4">
                <span v-for="(_, i) in steps" :key="i" class="w-2 h-2 rounded-full transition-colors" :class="i === currentStep ? 'bg-primary' : 'bg-surface-300 dark:bg-surface-600'"></span>
            </div>

            <div class="flex gap-2 justify-center">
                <Button :label="t('guide.skip')" severity="secondary" text class="flex-1" @click="skip"></Button>
                <Button v-if="currentStep > 0" :label="t('guide.prev')" severity="secondary" outlined class="flex-1" @click="prev"></Button>
                <Button :label="currentStep < steps.length - 1 ? t('guide.next') : t('guide.done')" class="flex-1" @click="next"></Button>
            </div>
        </div>
    </Dialog>
</template>
