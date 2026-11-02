<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const activeIndex = ref(0);
const items = ref([
    {
        label: t('pages.faqGeneral'),
        icon: 'pi pi-fw pi-info-circle',
        questions: [t('pages.qTrialPeriod'), t('pages.qCreditCard'), t('pages.qSubscription'), t('pages.qTiers')]
    },
    {
        label: t('pages.faqMailing'),
        icon: 'pi pi-fw pi-envelope',
        questions: [t('pages.qSetupAccount'), t('pages.qMailLimit'), t('pages.qInboxSize'), t('pages.qAttachments')]
    },
    {
        label: t('pages.faqSupport'),
        icon: 'pi pi-fw pi-question-circle',
        questions: [t('pages.qGetSupport'), t('pages.qResponseTime'), t('pages.qCommunityForum'), t('pages.qLiveChat')]
    },
    {
        label: t('pages.faqBilling'),
        icon: 'pi pi-fw pi-credit-card',
        questions: [t('pages.qInvoice'), t('pages.qBillingInfo'), t('pages.qVat'), t('pages.qPdfInvoices')]
    }
]);

const changeItem = (index) => {
    activeIndex.value = index;
};
</script>

<template>
    <div>
        <div class="card">
            <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('pages.faqTitle') }}</div>
            <p class="text-surface-600 dark:text-surface-200 leading-normal">{{ t('pages.faqSubtitle') }}</p>
        </div>

        <div class="flex flex-col md:flex-row gap-8">
            <div class="card mb-0 md:w-80">
                <div class="text-surface-900 dark:text-surface-0 block font-bold mb-4">{{ t('pages.faqCategories') }}</div>
                <ul class="list-none m-0 p-0">
                    <li v-for="(item, i) in items" :key="i" @click="changeItem(i)" class="mb-2">
                        <a
                            class="flex items-center cursor-pointer select-none p-4 transition-colors duration-150 rounded"
                            :class="{
                                'bg-primary text-primary-contrast': activeIndex === i,
                                'hover:bg-surface-100 dark:hover:bg-surface-800': activeIndex !== i
                            }"
                        >
                            <i class="mr-2 text-lg" :class="item.icon"></i>
                            <span>{{ item.label }}</span>
                        </a>
                    </li>
                </ul>
            </div>
            <div class="card flex-1">
                <Accordion>
                    <AccordionPanel v-for="(question, i) in items[activeIndex].questions" :key="i" :value="i">
                        <AccordionHeader>{{ question }}</AccordionHeader>
                        <AccordionContent>
                            <p class="leading-normal m-0 p-0">
                                {{ t('pages.faqAnswer') }}
                            </p>
                        </AccordionContent>
                    </AccordionPanel>
                </Accordion>
            </div>
        </div>
    </div>
</template>
