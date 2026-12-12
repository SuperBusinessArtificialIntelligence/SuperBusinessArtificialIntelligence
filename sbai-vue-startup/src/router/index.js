import AppLayout from '@/layout/AppLayout.vue';
import { createRouter, createWebHistory } from 'vue-router';

const routes = [
    {
        path: '/',
        component: AppLayout,
        children: [
            {
                path: '/',
                name: 'dashboard',
                meta: { breadcrumb: ['Home Dashboard'] },
                component: () => import('@/views/dashboard/Home.vue')
            },
            {
                path: '/datasource',
                name: 'datasource',
                meta: { breadcrumb: ['Data Source Management'] },
                component: () => import('@/views/datasource/List.vue')
            },
            {
                path: '/datasource/new/:id?',
                name: 'datasource-new',
                meta: { breadcrumb: ['Data Source Management', 'New Data Source'] },
                component: () => import('@/views/datasource/New.vue')
            },
            {
                path: '/datasource/:id',
                name: 'datasource-detail',
                meta: { breadcrumb: ['Data Source Management', 'Detail'] },
                component: () => import('@/views/datasource/Detail.vue')
            },
            {
                path: '/etl',
                name: 'etl',
                meta: { breadcrumb: ['ETL Orchestration'] },
                component: () => import('@/views/etl/List.vue')
            },
            {
                path: '/etl/new',
                name: 'etl-new',
                meta: { breadcrumb: ['ETL Orchestration', 'New Pipeline'] },
                component: () => import('@/views/etl/Editor.vue')
            },
            {
                path: '/etl/:id',
                name: 'etl-edit',
                meta: { breadcrumb: ['ETL Orchestration', 'Edit Pipeline'] },
                component: () => import('@/views/etl/Editor.vue')
            },
            {
                path: '/olap',
                name: 'olap',
                meta: { breadcrumb: ['OLAP Analysis'] },
                component: () => import('@/views/olap/Workbench.vue')
            },
            {
                path: '/ai/chat',
                name: 'ai-chat',
                meta: { breadcrumb: ['AI Smart Analysis', 'Chat'] },
                component: () => import('@/views/ai/Chat.vue')
            },
            {
                path: '/ai/chat/:sessionId',
                name: 'ai-chat-session',
                meta: { breadcrumb: ['AI Smart Analysis', 'Chat'] },
                component: () => import('@/views/ai/Chat.vue')
            },
            {
                path: '/ai/history',
                name: 'ai-history',
                meta: { breadcrumb: ['AI Smart Analysis', 'History'] },
                component: () => import('@/views/ai/History.vue')
            },
            {
                path: '/ai/knowledge-base',
                name: 'ai-knowledge',
                meta: { breadcrumb: ['AI Smart Analysis', 'Knowledge Base'] },
                component: () => import('@/views/ai/KnowledgeBase.vue')
            },
            {
                path: '/ai/models',
                name: 'ai-models',
                meta: { breadcrumb: ['AI Smart Analysis', 'Models'] },
                component: () => import('@/views/ai/Models.vue')
            },
            {
                path: '/visualize',
                name: 'visualize',
                meta: { breadcrumb: ['Dashboard List'] },
                component: () => import('@/views/visualize/List.vue')
            },
            {
                path: '/visualize/screen',
                name: 'visualize-screen',
                meta: { breadcrumb: ['Visualization', 'Data Screen'] },
                component: () => import('@/views/visualize/Screen.vue')
            },
            {
                path: '/realtime',
                name: 'realtime-dashboard',
                meta: { breadcrumb: ['Analytics', 'Realtime Dashboard'] },
                component: () => import('@/views/realtime/RealtimeDashboard.vue')
            },
            {
                path: '/visualize/edit/:id',
                name: 'visualize-edit',
                meta: { breadcrumb: ['Dashboard', 'Editor'] },
                component: () => import('@/views/visualize/Editor.vue')
            },
            {
                path: '/visualize/view/:id',
                name: 'visualize-view',
                meta: { breadcrumb: ['Dashboard', 'View'] },
                component: () => import('@/views/visualize/Viewer.vue')
            },
            {
                path: '/visualize/runtime',
                name: 'visualize-runtime',
                meta: { breadcrumb: ['Dashboard', 'Runtime'] },
                component: () => import('@/views/visualize/RuntimeList.vue')
            },
            {
                path: '/explore',
                name: 'explore',
                component: () => import('@/views/explore/Explore.vue'),
                meta: { breadcrumb: ['Explore'] }
            },
            {
                path: '/datasets',
                name: 'datasets',
                component: () => import('@/views/datasets/Index.vue'),
                meta: { breadcrumb: ['Datasets'] }
            },
            {
                path: '/sql-lab',
                name: 'sql-lab',
                component: () => import('@/views/olap/SqlLab.vue'),
                meta: { breadcrumb: ['SQL Lab'] }
            },
            {
                path: '/metrics',
                name: 'metrics',
                meta: { breadcrumb: ['Metrics Center'] },
                component: () => import('@/views/metrics/Index.vue')
            },
            {
                path: '/metrics/:id',
                name: 'metrics-detail',
                meta: { breadcrumb: ['Metrics Center', 'Detail'] },
                component: () => import('@/views/metrics/Detail.vue')
            },
            {
                path: '/governance',
                name: 'governance',
                meta: { breadcrumb: ['Data Governance'] },
                component: () => import('@/views/governance/Index.vue')
            },
            {
                path: '/governance/quality',
                name: 'governance-quality',
                meta: { breadcrumb: ['Data Governance', 'Data Quality'] },
                component: () => import('@/views/governance/Quality.vue')
            },
            {
                path: '/governance/metadata',
                name: 'governance-metadata',
                meta: { breadcrumb: ['Data Governance', 'Metadata'] },
                component: () => import('@/views/governance/Metadata.vue')
            },
            {
                path: '/governance/standards',
                name: 'governance-standards',
                meta: { breadcrumb: ['Data Governance', 'Standards'] },
                component: () => import('@/views/governance/Standards.vue')
            },
            {
                path: '/governance/security',
                name: 'governance-security',
                meta: { breadcrumb: ['Data Governance', 'Security'] },
                component: () => import('@/views/governance/Security.vue')
            },
            {
                path: '/data-map',
                name: 'data-map',
                meta: { breadcrumb: ['Data Map'] },
                component: () => import('@/views/data-map/Index.vue')
            },
            {
                path: '/reports',
                name: 'reports',
                meta: { breadcrumb: ['Report Center'] },
                component: () => import('@/views/reports/List.vue')
            },
            {
                path: '/reports/edit/:id',
                name: 'report-edit',
                meta: { breadcrumb: ['Report Center', 'Editor'] },
                component: () => import('@/views/reports/Editor.vue')
            },
            {
                path: '/embed',
                name: 'embed',
                meta: { breadcrumb: ['Embedded BI'] },
                component: () => import('@/views/embed/Index.vue')
            },
            {
                path: '/admin',
                redirect: '/admin/users'
            },
            {
                path: '/admin/about',
                name: 'admin-about',
                meta: { breadcrumb: ['System Management', 'About'] },
                component: () => import('@/views/admin/About.vue')
            },
            {
                path: '/admin/users',
                name: 'admin-users',
                meta: { breadcrumb: ['System Admin', 'User Management'] },
                component: () => import('@/views/admin/Users.vue')
            },
            {
                path: '/admin/roles',
                name: 'admin-roles',
                meta: { breadcrumb: ['System Admin', 'Role & Permissions'] },
                component: () => import('@/views/admin/Roles.vue')
            },
            {
                path: '/admin/config',
                name: 'admin-config',
                meta: { breadcrumb: ['System Admin', 'System Config'] },
                component: () => import('@/views/admin/Config.vue')
            },
            {
                path: '/admin/logs',
                name: 'admin-logs',
                meta: { breadcrumb: ['System Admin', 'Operation Logs'] },
                component: () => import('@/views/admin/Logs.vue')
            },
            {
                path: '/admin/billing',
                name: 'admin-billing',
                meta: { breadcrumb: ['System Admin', 'Billing'] },
                component: () => import('@/views/admin/Billing.vue')
            },
            {
                path: '/admin/sso',
                name: 'admin-sso',
                meta: { breadcrumb: ['System Admin', 'SSO Management'] },
                component: () => import('@/views/admin/Sso.vue')
            },
            {
                path: '/admin/cluster',
                name: 'admin-cluster',
                meta: { breadcrumb: ['System Admin', 'Cluster Status'] },
                component: () => import('@/views/admin/Cluster.vue')
            },
            {
                path: '/admin/roadmap',
                name: 'admin-roadmap',
                meta: { breadcrumb: ['System Admin', 'Roadmap'] },
                component: () => import('@/views/admin/Roadmap.vue')
            },
            {
                path: '/admin/competition',
                name: 'admin-competition',
                meta: { breadcrumb: ['System Admin', 'Competition'] },
                component: () => import('@/views/admin/Competition.vue')
            },
            {
                path: '/admin/cases',
                name: 'admin-cases',
                meta: { breadcrumb: ['System Admin', 'Cases'] },
                component: () => import('@/views/admin/Cases.vue')
            },
            {
                path: '/messages',
                name: 'messages',
                meta: { breadcrumb: ['Message Center'] },
                component: () => import('@/views/messages/Index.vue')
            },
            {
                path: '/help',
                name: 'help',
                meta: { breadcrumb: ['Help Center'] },
                component: () => import('@/views/help/Index.vue')
            },
            {
                path: '/profile',
                name: 'profile',
                meta: { breadcrumb: ['Personal Center'] },
                component: () => import('@/views/profile/Index.vue')
            },
            {
                path: '/profile/preferences',
                name: 'profile-preferences',
                meta: { breadcrumb: ['Personal Center', 'Preferences'] },
                component: () => import('@/views/profile/Preferences.vue')
            },
            {
                path: '/profile/favorites',
                name: 'profile-favorites',
                meta: { breadcrumb: ['Personal Center', 'Favorites'] },
                component: () => import('@/views/profile/Favorites.vue')
            },
            {
                path: '/pages/empty',
                name: 'empty',
                component: () => import('@/views/pages/Empty.vue')
            },
            {
                path: '/pages/notfound',
                name: 'notfound',
                component: () => import('@/views/pages/NotFound.vue')
            },
            {
                path: '/documentation',
                name: 'documentation',
                component: () => import('@/views/utilities/Documentation.vue')
            },
            {
                path: '/charts/echarts',
                name: 'echarts',
                meta: { breadcrumb: ['Chart Gallery', 'ECharts Demos'] },
                component: () => import('@/views/charts/EChartsDemo.vue')
            },
            {
                path: '/data-entry',
                name: 'data-entry',
                meta: { breadcrumb: ['Data Entry'] },
                component: () => import('@/views/data-entry/List.vue')
            },
            {
                path: '/data-entry/new',
                name: 'data-entry-new',
                meta: { breadcrumb: ['Data Entry', 'New Form'] },
                component: () => import('@/views/data-entry/FormEditor.vue')
            },
            {
                path: '/data-entry/:id',
                name: 'data-entry-detail',
                meta: { breadcrumb: ['Data Entry', 'Enter Data'] },
                component: () => import('@/views/data-entry/DataEntry.vue')
            },
            {
                path: '/data-entry/edit/:id',
                name: 'data-entry-edit',
                meta: { breadcrumb: ['Data Entry', 'Edit Form'] },
                component: () => import('@/views/data-entry/FormEditor.vue')
            },
            {
                path: '/data-entry/excel',
                name: 'data-entry-excel',
                meta: { breadcrumb: ['Data Entry', 'Excel Import'] },
                component: () => import('@/views/data-entry/ExcelImport.vue')
            },
            {
                path: '/integration/im',
                name: 'integration-im',
                meta: { breadcrumb: ['Integration', 'IM Settings'] },
                component: () => import('@/views/integration/ImSettings.vue')
            },
            {
                path: '/templates',
                name: 'templates',
                meta: { breadcrumb: ['Template Market'] },
                component: () => import('@/views/templates/Market.vue')
            },
            {
                path: '/forms',
                name: 'form-list',
                meta: { breadcrumb: ['表单管理', '表单列表'] },
                component: () => import('@/views/forms/FormList.vue')
            },
            {
                path: '/forms/templates',
                name: 'form-templates',
                meta: { breadcrumb: ['表单管理', '模板库'] },
                component: () => import('@/views/forms/FormTemplateList.vue')
            },
            {
                path: '/forms/dashboard',
                name: 'form-dashboard',
                meta: { breadcrumb: ['表单管理', '运营仪表盘'] },
                component: () => import('@/views/forms/FormDashboard.vue')
            },
            {
                path: '/forms/designer/:id',
                name: 'form-designer',
                meta: { breadcrumb: ['表单管理', '表单设计器'] },
                component: () => import('@/views/forms/FormDesigner.vue')
            },
            {
                path: '/forms/preview/:id',
                name: 'form-preview',
                meta: { breadcrumb: ['表单管理', '表单预览'] },
                component: () => import('@/views/forms/FormPreview.vue')
            },
            {
                path: '/forms/settings/:id',
                name: 'form-settings',
                meta: { breadcrumb: ['表单管理', '表单设置'] },
                component: () => import('@/views/forms/FormSettings.vue')
            },
            {
                path: '/forms/data/:id',
                name: 'form-data',
                meta: { breadcrumb: ['表单管理', '数据管理'] },
                component: () => import('@/views/forms/FormDataList.vue')
            }
        ]
    },
    {
        path: '/landing',
        name: 'landing',
        component: () => import('@/views/pages/Landing.vue')
    },
    {
        path: '/pages/notfound',
        name: 'notfound-page',
        component: () => import('@/views/pages/NotFound.vue')
    },
    {
        path: '/auth/login',
        name: 'login',
        component: () => import('@/views/pages/auth/Login.vue')
    },
    {
        path: '/auth/access',
        name: 'accessDenied',
        component: () => import('@/views/pages/auth/AccessDenied.vue')
    },
    {
        path: '/auth/error',
        name: 'error',
        component: () => import('@/views/pages/auth/Error.vue')
    },
    {
        path: '/auth/register',
        name: 'register',
        component: () => import('@/views/pages/auth/Register.vue')
    },
    {
        path: '/auth/forgotpassword',
        name: 'forgotpassword',
        component: () => import('@/views/pages/auth/ForgotPassword.vue')
    },
    {
        path: '/auth/newpassword',
        name: 'newpassword',
        component: () => import('@/views/pages/auth/NewPassword.vue')
    },
    {
        path: '/auth/verification',
        name: 'verification',
        component: () => import('@/views/pages/auth/Verification.vue')
    },
    {
        path: '/auth/lockscreen',
        name: 'lockscreen',
        component: () => import('@/views/pages/auth/LockScreen.vue')
    },
    {
        path: '/:pathMatch(.*)*',
        name: 'notfound-catchall',
        component: () => import('@/views/pages/NotFound.vue')
    }
];

const router = createRouter({
    history: createWebHistory(),
    routes,
    scrollBehavior() {
        return { left: 0, top: 0 };
    }
});

router.beforeEach((to, from, next) => {
    const publicPages = ['/auth/login', '/auth/register', '/auth/forgotpassword', '/auth/access', '/auth/error', '/landing', '/pages/notfound'];
    const authRequired = !publicPages.includes(to.path);
    const token = localStorage.getItem('token');

    if (authRequired && !token) {
        next('/auth/login');
    } else {
        next();
    }
});

export default router;
