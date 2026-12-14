<script setup>
import { computed } from 'vue';
import AppMenuItem from './AppMenuItem.vue';
import { t } from '@/i18n';

const model = computed(() => [
    {
        label: t('menu.home'),
        icon: 'pi pi-home',
        items: [{ label: t('menu.dashboard'), icon: 'pi pi-fw pi-home', to: '/' }]
    },
    { separator: true },
    {
        // Superset 对标：Data > Databases
        label: t('menu.data'),
        icon: 'pi pi-database',
        items: [{ label: t('menu.dataSources'), icon: 'pi pi-fw pi-database', to: '/datasource' }]
    },
    { separator: true },
    {
        // Superset 对标：Dashboards / Charts / Datasets / SQL Lab / Alerts & Reports
        label: t('menu.analytics'),
        icon: 'pi pi-chart-line',
        items: [
            { label: t('menu.dashboards'), icon: 'pi pi-fw pi-th-large', to: '/visualize' },
            { label: t('menu.explore'), icon: 'pi pi-fw pi-chart-pie', to: '/explore' },
            { label: '虚拟数据集', icon: 'pi pi-fw pi-sitemap', to: '/datasets' },
            { label: t('menu.sqlLab'), icon: 'pi pi-fw pi-database', to: '/sql-lab' },
            { label: t('menu.reportCenter'), icon: 'pi pi-fw pi-file', to: '/reports' }
        ]
    },
    { separator: true },
    {
        // 扩展模块：Superset 不存在的差异化功能，统一收纳于此
        label: t('menu.superGroup'),
        icon: 'pi pi-sparkles',
        items: [
            { label: t('menu.etlPipelines'), icon: 'pi pi-fw pi-sync', to: '/etl' },
            { label: t('menu.olapAnalysis'), icon: 'pi pi-fw pi-chart-bar', to: '/olap' },
            { label: t('menu.dataGovernance'), icon: 'pi pi-fw pi-shield', to: '/governance' },
            { label: t('menu.dataMap'), icon: 'pi pi-fw pi-sitemap', to: '/data-map' },
            { label: t('menu.dataEntry'), icon: 'pi pi-fw pi-pencil', to: '/data-entry' },
            { label: t('menu.excelImport'), icon: 'pi pi-fw pi-file-excel', to: '/data-entry/excel' },
            { label: t('menu.formList'), icon: 'pi pi-fw pi-list', to: '/forms' },
            { label: t('menu.formTemplates'), icon: 'pi pi-fw pi-copy', to: '/forms/templates' },
            { label: t('menu.formDashboard'), icon: 'pi pi-fw pi-th-large', to: '/forms/dashboard' },
            { label: t('menu.aiSmartAnalysis'), icon: 'pi pi-fw pi-bolt', to: '/ai/chat' },
            { label: t('menu.aiModels'), icon: 'pi pi-fw pi-cog', to: '/ai/models' },
            { label: t('menu.dataScreen'), icon: 'pi pi-fw pi-desktop', to: '/visualize/screen' },
            { label: t('menu.dashboardRuntime'), icon: 'pi pi-fw pi-eye', to: '/visualize/runtime' },
            { label: t('menu.realtimeDashboard'), icon: 'pi pi-fw pi-bolt', to: '/realtime' },
            { label: t('menu.chartGallery'), icon: 'pi pi-fw pi-chart-line', to: '/charts/echarts' },
            { label: t('menu.metricsCenter'), icon: 'pi pi-fw pi-flag', to: '/metrics' },
            { label: t('menu.embeddedBI'), icon: 'pi pi-fw pi-code', to: '/embed' },
            { label: t('menu.imIntegration'), icon: 'pi pi-fw pi-comments', to: '/integration/im' },
            { label: t('menu.templateMarket'), icon: 'pi pi-fw pi-bookmark', to: '/templates' },
            { label: t('menu.messageCenter'), icon: 'pi pi-fw pi-bell', to: '/messages' },
            { label: t('menu.billing'), icon: 'pi pi-fw pi-wallet', to: '/admin/billing' },
            { label: t('menu.cluster'), icon: 'pi pi-fw pi-server', to: '/admin/cluster' },
            { label: t('menu.roadmap'), icon: 'pi pi-fw pi-map', to: '/admin/roadmap' },
            { label: t('menu.competition'), icon: 'pi pi-fw pi-chart-bar', to: '/admin/competition' },
            { label: t('menu.cases'), icon: 'pi pi-fw pi-briefcase', to: '/admin/cases' }
        ]
    },
    { separator: true },
    {
        // Superset 对标：Settings / About
        label: t('menu.system'),
        icon: 'pi pi-cog',
        items: [
            { label: t('menu.systemAdmin'), icon: 'pi pi-fw pi-cog', to: '/admin' },
            { label: t('menu.about'), icon: 'pi pi-fw pi-info-circle', to: '/admin/about' }
        ]
    },
    { separator: true },
    {
        label: t('menu.support'),
        icon: 'pi pi-question-circle',
        items: [
            { label: t('menu.personalCenter'), icon: 'pi pi-fw pi-user', to: '/profile' },
            { label: t('menu.helpCenter'), icon: 'pi pi-fw pi-question-circle', to: '/help' },
            { label: t('menu.documentation'), icon: 'pi pi-fw pi-book', to: '/documentation' }
        ]
    },
    { separator: true },
    {
        label: t('menu.authPages'),
        icon: 'pi pi-fw pi-user',
        items: [
            { label: t('menu.login'), icon: 'pi pi-fw pi-sign-in', to: '/auth/login' },
            { label: t('menu.register'), icon: 'pi pi-fw pi-user-plus', to: '/auth/register' },
            { label: t('menu.forgotPassword'), icon: 'pi pi-fw pi-question', to: '/auth/forgotpassword' },
            { label: t('menu.error'), icon: 'pi pi-fw pi-times-circle', to: '/auth/error' },
            { label: t('menu.accessDenied'), icon: 'pi pi-fw pi-lock', to: '/auth/access' }
        ]
    }
]);
</script>

<template>
    <ul class="layout-menu">
        <template v-for="(item, i) in model" :key="item.label || i">
            <AppMenuItem v-if="!item.separator" :item="item" root :index="i" />
            <li v-else class="menu-separator"></li>
        </template>
    </ul>
</template>
