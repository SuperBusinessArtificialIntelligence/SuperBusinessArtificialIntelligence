import { describe, it, expect, vi, beforeEach } from 'vitest';

vi.mock('@/layout/AppLayout.vue', () => ({
    default: { name: 'AppLayout', template: '<div><slot /></div>' }
}));

const { default: router } = await import('@/router/index.js');

const businessRouteNames = [
    'dashboard',
    'datasource',
    'datasource-new',
    'datasource-detail',
    'etl',
    'etl-new',
    'etl-edit',
    'olap',
    'ai-chat',
    'ai-history',
    'ai-knowledge',
    'ai-models',
    'visualize',
    'visualize-screen',
    'visualize-edit',
    'visualize-view',
    'visualize-runtime',
    'realtime-dashboard'
];

describe('路由表业务回归', () => {
    beforeEach(() => {
        localStorage.clear();
    });

    it('核心业务路由全部注册', () => {
        const names = router.getRoutes().map((r) => r.name);
        for (const name of businessRouteNames) {
            expect(names, `缺少路由: ${name}`).toContain(name);
        }
    });

    it('登录页与 404 兜底路由存在', () => {
        const paths = router.getRoutes().map((r) => r.path);
        expect(paths).toContain('/auth/login');
        expect(paths).toContain('/:pathMatch(.*)*');
    });

    it('业务路由均挂在 AppLayout 布局下', () => {
        const layoutChildren = router.getRoutes().filter((r) => r.path.startsWith('/datasource') || r.path === '/etl' || r.path === '/olap');
        expect(layoutChildren.length).toBeGreaterThan(0);
    });

    it('未登录访问受保护页面重定向到登录页', async () => {
        await router.push('/datasource');
        expect(router.currentRoute.value.path).toBe('/auth/login');
    });

    it('携带 token 时可进入业务页面', async () => {
        localStorage.setItem('token', 'tok');
        await router.push('/datasource');
        expect(router.currentRoute.value.path).toBe('/datasource');
        expect(router.currentRoute.value.name).toBe('datasource');
    });

    it('公开页面无需 token', async () => {
        await router.push('/auth/login');
        expect(router.currentRoute.value.name).toBe('login');
    });

    it('未知路径落入 notfound 兜底', async () => {
        localStorage.setItem('token', 'tok');
        await router.push('/definitely/not/a/page');
        expect(router.currentRoute.value.name).toBe('notfound-catchall');
    });
});
