<script setup>
import { ref } from 'vue';
import { t } from '@/i18n';

const searchQuery = ref('');

const categories = ref([
    { title: 'help.catQuickStart', section: 'quick-start', icon: 'pi pi-rocket', desc: 'help.catQuickStartDesc', color: 'bg-primary-100 text-primary-700' },
    { title: 'help.catFeatureDocs', section: 'feature-docs', icon: 'pi pi-book', desc: 'help.catFeatureDocsDesc', color: 'bg-cyan-100 text-cyan-700' },
    { title: 'help.catApiDocs', section: 'api-docs', icon: 'pi pi-code', desc: 'help.catApiDocsDesc', color: 'bg-purple-100 text-purple-700' },
    { title: 'help.catFaq', section: 'faq', icon: 'pi pi-question-circle', desc: 'help.catFaqDesc', color: 'bg-amber-100 text-amber-700' },
    { title: 'help.catContactSupport', section: 'contact-support', icon: 'pi pi-headset', desc: 'help.catContactSupportDesc', color: 'bg-green-100 text-green-700' }
]);

const currentSection = ref('quick-start');

const featureModules = ref([
    { title: 'help.modDataSources', icon: 'pi pi-database', sections: ['help.secConnectingDatabases', 'help.secFileUploads', 'help.secApiIntegrations', 'help.secRealTimeStreams'] },
    { title: 'help.modEtlOrchestration', icon: 'pi pi-sync', sections: ['help.secPipelineCreation', 'help.secTransformFunctions', 'help.secScheduling', 'help.secMonitoring'] },
    { title: 'help.modOlapAnalysis', icon: 'pi pi-chart-bar', sections: ['help.secCubeDesign', 'help.secMdxQueries', 'help.secAggregations', 'help.secPerformanceTuning'] },
    { title: 'help.modAiSmartAnalysis', icon: 'pi pi-robot', sections: ['help.secNlQueries', 'help.secAutoInsights', 'help.secAnomalyDetection', 'help.secForecasting'] },
    { title: 'help.modDataVisualization', icon: 'pi pi-image', sections: ['help.secChartTypes', 'help.secDashboardDesign', 'help.secInteractivity', 'common.export'] },
    { title: 'help.modMetricsCenter', icon: 'pi pi-flag', sections: ['help.secMetricDefinition', 'help.secGoalTracking', 'help.secAlerts', 'help.secReports'] },
    { title: 'help.modDataGovernance', icon: 'pi pi-shield', sections: ['help.secDataCatalog', 'help.secQualityRules', 'help.secLineage', 'help.secSecurityPolicies'] },
    { title: 'help.modEmbeddedBi', icon: 'pi pi-window', sections: ['help.secIframeEmbedding', 'help.secJsSdk', 'help.secWhiteLabel', 'help.secSsoIntegration'] }
]);

const apiTabs = ref(0);

const faqCategories = ref([
    {
        name: 'help.faqCatDataSource',
        icon: 'pi pi-database',
        items: [
            { q: 'help.faqConnPgQ', a: 'help.faqConnPgA' },
            { q: 'help.faqFormatsQ', a: 'help.faqFormatsA' },
            { q: 'help.faqMultiDbQ', a: 'help.faqMultiDbA' }
        ]
    },
    {
        name: 'help.faqCatEtl',
        icon: 'pi pi-sync',
        items: [
            { q: 'help.faqScheduleEtlQ', a: 'help.faqScheduleEtlA' },
            { q: 'help.faqChainEtlQ', a: 'help.faqChainEtlA' }
        ]
    },
    {
        name: 'help.faqCatPerformance',
        icon: 'pi pi-chart-line',
        items: [
            { q: 'help.faqOptimizeQ', a: 'help.faqOptimizeA' },
            { q: 'help.faqClusterQ', a: 'help.faqClusterA' }
        ]
    },
    {
        name: 'help.faqCatPermission',
        icon: 'pi pi-lock',
        items: [
            { q: 'help.faqRowSecurityQ', a: 'help.faqRowSecurityA' },
            { q: 'help.faqSsoQ', a: 'help.faqSsoA' }
        ]
    }
]);

const contactForm = ref({ name: '', email: '', subject: '', message: '' });

function submitContact() {
    alert(t('help.messageSubmitted'));
    contactForm.value = { name: '', email: '', subject: '', message: '' };
}

const featureAccordion = ref(null);

function replayGuide() {
    localStorage.removeItem('sbai_guide_done');
    window.location.reload();
}
</script>

<template>
    <div>
        <div class="card relative overflow-hidden mb-6">
            <div class="relative z-10 py-10 px-6 text-center">
                <div class="font-bold text-3xl text-surface-900 dark:text-surface-0 mb-3">{{ t('help.howCanWeHelp') }}</div>
                <p class="text-surface-600 dark:text-surface-300 mb-6">{{ t('help.heroSubtitle') }}</p>
                <IconField class="w-full md:w-1/2 mx-auto">
                    <InputIcon class="pi pi-search" />
                    <InputText v-model="searchQuery" :placeholder="t('help.searchPlaceholder')" class="w-full" :style="{ borderRadius: '2rem' }" />
                </IconField>
            </div>
        </div>

        <div class="grid grid-cols-12 gap-4 mb-6">
            <div v-for="cat in categories" :key="cat.title" class="col-span-12 md:col-span-4 lg:col-span-3 xl:col-span-2">
                <Card class="cursor-pointer hover:shadow-lg transition-shadow duration-200" @click="currentSection = cat.section">
                    <template #content>
                        <div class="text-center p-2">
                            <span class="inline-flex items-center justify-center w-12 h-12 rounded-full mb-3" :class="cat.color">
                                <i :class="[cat.icon, 'text-xl']"></i>
                            </span>
                            <div class="font-medium text-surface-900 dark:text-surface-0">{{ t(cat.title) }}</div>
                            <p class="text-sm text-surface-500 mt-1">{{ t(cat.desc) }}</p>
                        </div>
                    </template>
                </Card>
            </div>
        </div>

        <div v-if="currentSection === 'quick-start'" class="card">
            <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('help.catQuickStart') }}</div>
            <Panel :header="t('help.introduction')" toggleable class="mb-4">
                <p class="leading-relaxed text-surface-700 dark:text-surface-200 m-0">
                    {{ t('help.introductionText') }}
                </p>
                <Button :label="t('guide.replay')" icon="pi pi-replay" severity="secondary" outlined class="mt-3" @click="replayGuide"></Button>
            </Panel>
            <Panel :header="t('help.quickStartGuide')" toggleable class="mb-4">
                <ol class="text-surface-700 dark:text-surface-200 space-y-2">
                    <li>{{ t('help.guideStep1') }}</li>
                    <li>{{ t('help.guideStep2') }}</li>
                    <li>{{ t('help.guideStep3') }}</li>
                    <li>{{ t('help.guideStep4') }}</li>
                    <li>{{ t('help.guideStep5') }}</li>
                </ol>
            </Panel>
            <Panel :header="t('help.videoTutorials')" toggleable>
                <div class="grid grid-cols-12 gap-4">
                    <div v-for="i in 4" :key="i" class="col-span-12 md:col-span-6 lg:col-span-3">
                        <div class="bg-surface-100 dark:bg-surface-800 rounded-lg aspect-video flex items-center justify-center cursor-pointer hover:bg-surface-200 dark:hover:bg-surface-700 transition-colors">
                            <i class="pi pi-play-circle text-4xl text-surface-400"></i>
                        </div>
                        <p class="text-sm text-center mt-2 text-surface-600 dark:text-surface-300">{{ t('help.tutorialLabel', { n: i }) }}</p>
                    </div>
                </div>
            </Panel>
        </div>

        <div v-if="currentSection === 'feature-docs'" class="card">
            <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('help.featureDocsTitle') }}</div>
            <Accordion :value="featureAccordion" @update:value="featureAccordion = $event">
                <AccordionPanel v-for="mod in featureModules" :key="mod.title" :value="mod.title">
                    <AccordionHeader>
                        <div class="flex items-center gap-2">
                            <i :class="mod.icon"></i>
                            <span>{{ t(mod.title) }}</span>
                        </div>
                    </AccordionHeader>
                    <AccordionContent>
                        <ul class="list-none p-0 m-0">
                            <li v-for="section in mod.sections" :key="section" class="py-2 px-4 border-b border-surface-100 dark:border-surface-800 last:border-none hover:bg-surface-50 dark:hover:bg-surface-800 rounded cursor-pointer">
                                <div class="flex items-center gap-2">
                                    <i class="pi pi-chevron-right text-sm text-surface-400"></i>
                                    <span class="text-surface-700 dark:text-surface-200">{{ t(section) }}</span>
                                </div>
                            </li>
                        </ul>
                    </AccordionContent>
                </AccordionPanel>
            </Accordion>
        </div>

        <div v-if="currentSection === 'api-docs'" class="card">
            <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('help.apiDocsTitle') }}</div>
            <TabView v-model:activeIndex="apiTabs">
                <TabPanel :header="t('help.tabRestApi')">
                    <div class="mb-4">
                        <Tag value="GET" severity="info" class="mr-2"></Tag>
                        <code class="bg-surface-100 dark:bg-surface-800 px-3 py-1 rounded text-sm">/api/v2/dashboards</code>
                        <p class="text-surface-600 dark:text-surface-300 mt-2 text-sm">{{ t('help.restApiDashboardsDesc') }}</p>
                        <pre class="bg-surface-900 text-surface-0 p-4 rounded mt-2 text-sm overflow-x-auto"><code>{
  "data": [
    {
      "id": "dsh-123",
      "name": "Sales Overview",
      "createdAt": "2026-07-01T00:00:00Z"
    }
  ],
  "total": 42,
  "page": 1,
  "pageSize": 20
}</code></pre>
                    </div>
                    <div>
                        <Tag value="POST" severity="success" class="mr-2"></Tag>
                        <code class="bg-surface-100 dark:bg-surface-800 px-3 py-1 rounded text-sm">/api/v2/queries</code>
                        <p class="text-surface-600 dark:text-surface-300 mt-2 text-sm">{{ t('help.restApiQueriesDesc') }}</p>
                        <pre class="bg-surface-900 text-surface-0 p-4 rounded mt-2 text-sm overflow-x-auto"><code>{
  "datasourceId": "ds-456",
  "query": "SELECT region, SUM(revenue) FROM sales GROUP BY region",
  "format": "json"
}</code></pre>
                    </div>
                </TabPanel>
                <TabPanel :header="t('help.tabSdk')">
                    <div class="mb-4">
                        <div class="font-medium text-surface-900 dark:text-surface-0 mb-2">{{ t('help.pythonSdk') }}</div>
                        <pre class="bg-surface-900 text-surface-0 p-4 rounded text-sm overflow-x-auto"><code>from superbi import SuperBI

client = SuperBI(api_key="your-api-key")
dashboards = client.dashboards.list()
print(dashboards)</code></pre>
                    </div>
                    <div>
                        <div class="font-medium text-surface-900 dark:text-surface-0 mb-2">{{ t('help.javascriptSdk') }}</div>
                        <pre class="bg-surface-900 text-surface-0 p-4 rounded text-sm overflow-x-auto"><code>import SuperBI from '@superbi/sdk'

const client = new SuperBI({ apiKey: 'your-api-key' })
const dashboards = await client.dashboards.list()
console.log(dashboards)</code></pre>
                    </div>
                </TabPanel>
                <TabPanel :header="t('help.tabCodeExamples')">
                    <div class="mb-4">
                        <Chip label="Python" class="mr-2"></Chip>
                        <Chip label="JavaScript" class="mr-2"></Chip>
                        <Chip label="Java" class="mr-2"></Chip>
                        <Chip label="Go"></Chip>
                    </div>
                    <pre class="bg-surface-900 text-surface-0 p-4 rounded text-sm overflow-x-auto"><code>// Create a new dashboard
const dashboard = await client.dashboards.create({
  name: "My Dashboard",
  widgets: [
    { type: "chart", config: { ... } }
  ]
})</code></pre>
                </TabPanel>
            </TabView>
        </div>

        <div v-if="currentSection === 'faq'" class="card">
            <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('help.faqTitle') }}</div>
            <Accordion multiple>
                <AccordionPanel v-for="cat in faqCategories" :key="cat.name" :value="cat.name">
                    <AccordionHeader>
                        <div class="flex items-center gap-2">
                            <i :class="cat.icon"></i>
                            <span>{{ t(cat.name) }}</span>
                        </div>
                    </AccordionHeader>
                    <AccordionContent>
                        <Accordion>
                            <AccordionPanel v-for="(item, i) in cat.items" :key="i" :value="item.q">
                                <AccordionHeader class="text-sm">{{ t(item.q) }}</AccordionHeader>
                                <AccordionContent>
                                    <p class="text-surface-700 dark:text-surface-200 m-0">{{ t(item.a) }}</p>
                                </AccordionContent>
                            </AccordionPanel>
                        </Accordion>
                    </AccordionContent>
                </AccordionPanel>
            </Accordion>
        </div>

        <div v-if="currentSection === 'contact-support'" class="card">
            <div class="text-surface-900 dark:text-surface-0 font-bold text-xl mb-4">{{ t('help.catContactSupport') }}</div>
            <div class="grid grid-cols-12 gap-6">
                <div class="col-span-12 md:col-span-7">
                    <Fieldset :legend="t('help.sendUsAMessage')">
                        <div class="flex flex-col gap-4">
                            <div class="flex flex-col gap-1">
                                <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('help.name') }}</label>
                                <InputText v-model="contactForm.name" :placeholder="t('help.phYourName')"></InputText>
                            </div>
                            <div class="flex flex-col gap-1">
                                <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('help.email') }}</label>
                                <InputText v-model="contactForm.email" :placeholder="t('help.phEmail')" type="email"></InputText>
                            </div>
                            <div class="flex flex-col gap-1">
                                <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('help.subject') }}</label>
                                <InputText v-model="contactForm.subject" :placeholder="t('help.phSubject')"></InputText>
                            </div>
                            <div class="flex flex-col gap-1">
                                <label class="text-sm text-surface-700 dark:text-surface-200">{{ t('help.message') }}</label>
                                <InputTextarea v-model="contactForm.message" rows="5" :placeholder="t('help.phDescribeIssue')"></InputTextarea>
                            </div>
                            <Button :label="t('help.submit')" icon="pi pi-send" @click="submitContact" class="w-fit"></Button>
                        </div>
                    </Fieldset>
                </div>
                <div class="col-span-12 md:col-span-5">
                    <Panel :header="t('help.otherWaysToReachUs')">
                        <div class="flex flex-col gap-4">
                            <div class="flex items-center gap-3">
                                <span class="inline-flex items-center justify-center w-10 h-10 rounded-full bg-primary-100 text-primary-700">
                                    <i class="pi pi-comments"></i>
                                </span>
                                <div>
                                    <div class="font-medium text-surface-900 dark:text-surface-0">{{ t('help.communityForum') }}</div>
                                    <a class="text-sm text-primary cursor-pointer hover:underline">https://forum.superbi.com</a>
                                </div>
                            </div>
                            <Divider></Divider>
                            <div class="flex items-center gap-3">
                                <span class="inline-flex items-center justify-center w-10 h-10 rounded-full bg-primary-100 text-primary-700">
                                    <i class="pi pi-ticket"></i>
                                </span>
                                <div>
                                    <div class="font-medium text-surface-900 dark:text-surface-0">{{ t('help.ticketSystem') }}</div>
                                    <a class="text-sm text-primary cursor-pointer hover:underline">https://support.superbi.com</a>
                                </div>
                            </div>
                            <Divider></Divider>
                            <div class="flex items-center gap-3">
                                <span class="inline-flex items-center justify-center w-10 h-10 rounded-full bg-primary-100 text-primary-700">
                                    <i class="pi pi-envelope"></i>
                                </span>
                                <div>
                                    <div class="font-medium text-surface-900 dark:text-surface-0">{{ t('help.email') }}</div>
                                    <span class="text-sm text-surface-500">support@superbi.com</span>
                                </div>
                            </div>
                        </div>
                    </Panel>
                </div>
            </div>
        </div>
    </div>
</template>

<style lang="scss" scoped></style>
