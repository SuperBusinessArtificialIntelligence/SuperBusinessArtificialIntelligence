import { describe, it, expect, vi, beforeEach } from 'vitest';
import { mount, flushPromises } from '@vue/test-utils';

const routerReplace = vi.fn();
vi.mock('vue-router', () => ({
    useRoute: () => ({ query: {} }),
    useRouter: () => ({ replace: routerReplace })
}));
vi.mock('primevue/usetoast', () => ({
    useToast: () => ({ add: vi.fn() })
}));
vi.mock('@/i18n', () => ({ t: (key) => key }));
vi.mock('@/utils/chartOptions', () => ({ typeNameMap: {} }));
vi.mock('@/api/dashboards', () => ({
    getById: vi.fn(),
    recordView: vi.fn(() => Promise.resolve())
}));
vi.mock('@/api/charts', () => ({
    list: vi.fn(() => Promise.resolve({ data: [] })),
    getFilterValues: vi.fn(() => Promise.resolve({ data: { values: [] } }))
}));
vi.mock('@/api/annotations', () => ({
    list: vi.fn(() => Promise.resolve({ data: [] }))
}));
vi.mock('@/components/DashboardChart.vue', () => ({
    default: {
        name: 'DashboardChart',
        props: ['widget', 'globalFilters', 'crossFilters', 'drill', 'refreshToken', 'timeClauses', 'annotations'],
        template:
            '<div class="dc-stub" :data-refresh="String(refreshToken)" :data-time="JSON.stringify(timeClauses)" :data-annotations="JSON.stringify(annotations)">{{ JSON.stringify(globalFilters) }}</div>'
    }
}));

const { getById } = await import('@/api/dashboards');
const { default: DashboardRuntime } = await import('@/components/DashboardRuntime.vue');

const globalStubs = {
    Card: { template: '<div class="card-stub"><slot name="title" /><slot name="content" /><slot /></div>' },
    MultiSelect: true,
    Select: true,
    DatePicker: true,
    InputText: true,
    Button: true,
    Dialog: true,
    DataTable: true,
    Column: true,
    Divider: { template: '<div class="divider-stub" />' }
};

function layoutResponse(filterWidget, autoRefreshSeconds = 0) {
    const layout = [];
    if (filterWidget) layout.push(filterWidget);
    layout.push(
        { id: 200, type: 'Bar', label: 'Sales', chartId: 11, dataSourceId: 1, tableName: 'sales', dimensions: ['Region'], metrics: ['Amount'] },
        { id: 300, type: 'Markdown', content: '# Hello **world**' },
        { id: 400, type: 'Divider' },
        { id: 500, type: 'Image', imageUrl: 'https://x/y.png', alt: 'pic' },
        { id: 600, type: 'Title', content: '总览' },
        { id: 700, type: 'Text', content: '说明文字' }
    );
    return {
        data: {
            dashboard: { id: 1, name: 'D', autoRefreshSeconds, layoutJson: JSON.stringify(layout) },
            charts: []
        }
    };
}

async function mountRuntime() {
    const wrapper = mount(DashboardRuntime, {
        props: { dashboardId: 1 },
        global: { stubs: globalStubs }
    });
    await flushPromises();
    return wrapper;
}

describe('DashboardRuntime 原生筛选器与非图表组件', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it('筛选器默认值生效并按作用域下发到图表', async () => {
        getById.mockResolvedValue(
            layoutResponse({
                id: 100,
                type: 'Filter',
                filterType: 'multi',
                filterField: 'Region',
                filterDefault: ['North'],
                dataSourceId: 1,
                tableName: 'sales',
                targetWidgetIds: [200]
            })
        );
        const wrapper = await mountRuntime();

        const stub = wrapper.find('.dc-stub');
        expect(stub.text()).toContain('"field":"Region"');
        expect(stub.text()).toContain('"values":["North"]');
        // 多选显式 IN，后端不再只取第一个值
        expect(stub.text()).toContain('"operator":"IN"');
    });

    it('作用域不含目标图表时不下发条件', async () => {
        getById.mockResolvedValue(
            layoutResponse({
                id: 100,
                type: 'Filter',
                filterType: 'multi',
                filterField: 'Region',
                filterDefault: ['North'],
                dataSourceId: 1,
                tableName: 'sales',
                targetWidgetIds: [999]
            })
        );
        const wrapper = await mountRuntime();

        expect(wrapper.find('.dc-stub').text()).toBe('[]');
    });

    it('Markdown/Divider/Image/Title/Text 真实渲染而非占位图标', async () => {
        getById.mockResolvedValue(layoutResponse(null));
        const wrapper = await mountRuntime();

        expect(wrapper.html()).toContain('<h1>Hello <strong>world</strong></h1>');
        expect(wrapper.findAll('.divider-stub').length).toBeGreaterThan(0);
        expect(wrapper.html()).toContain('src="https://x/y.png"');
        expect(wrapper.text()).toContain('总览');
        expect(wrapper.text()).toContain('说明文字');
    });

    it('autoRefreshSeconds 建立周期刷新并在卸载时清除', async () => {
        const intervals = [];
        const setIntervalSpy = vi.spyOn(window, 'setInterval').mockImplementation((fn, ms) => {
            intervals.push({ fn, ms });
            return 1;
        });
        const clearIntervalSpy = vi.spyOn(window, 'clearInterval').mockImplementation(() => undefined);
        getById.mockResolvedValue(layoutResponse(null, 30));

        const wrapper = await mountRuntime();
        expect(intervals).toHaveLength(1);
        expect(intervals[0].ms).toBe(30000);

        intervals[0].fn();
        await flushPromises();
        expect(wrapper.find('.dc-stub').attributes('data-refresh')).toBe('1');

        wrapper.unmount();
        expect(clearIntervalSpy).toHaveBeenCalled();
        setIntervalSpy.mockRestore();
        clearIntervalSpy.mockRestore();
    });

    it('无筛选器控件时保留旧版临时筛选条兜底', async () => {
        getById.mockResolvedValue(layoutResponse(null));
        const wrapper = await mountRuntime();

        expect(wrapper.text()).toContain('dashboardRuntime.filterBar');
    });
});

describe('自由栅格与全局时间范围', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    function wrapperResponse(widgets, globalTimeRange = null, annotations = []) {
        return {
            data: {
                dashboard: { id: 1, name: 'D', layoutJson: JSON.stringify({ widgets, globalTimeRange }) },
                charts: []
            }
        };
    }

    const chartWidget = {
        id: 1,
        type: 'Bar',
        label: 'Sales',
        chartId: 11,
        dataSourceId: 1,
        tableName: 'sales',
        dimensions: ['Region'],
        metrics: ['Amount'],
        x: 0,
        y: 0,
        w: 4,
        h: 3
    };

    it('自由栅格：带坐标的布局走 12 列 grid 并按坐标放置', async () => {
        getById.mockResolvedValue(
            wrapperResponse([
                chartWidget,
                { id: 2, type: 'Title', content: '总览', x: 4, y: 0, w: 8, h: 3 }
            ])
        );
        const wrapper = await mountRuntime();

        expect(wrapper.find('.free-grid').exists()).toBe(true);
        const item = wrapper.find('.free-grid-item');
        expect(item.attributes('style')).toContain('grid-column: 1 / span 4');
        expect(wrapper.findAll('.free-grid-item')).toHaveLength(2);
    });

    it('旧版数组布局不走自由栅格分支（兼容兜底）', async () => {
        getById.mockResolvedValue(layoutResponse(null));
        const wrapper = await mountRuntime();

        expect(wrapper.find('.free-grid').exists()).toBe(false);
    });

    it('全局时间范围：未自带时间列的图表注入 >=/<= 条件，自带时间列的不注入', async () => {
        const gt = { enabled: true, timeColumn: 'created_at', timeStart: '2026-01-01', timeEnd: '2026-01-31' };
        getById.mockResolvedValue(
            wrapperResponse(
                [
                    chartWidget,
                    { ...chartWidget, id: 2, chartId: 12, x: 4, y: 0, w: 4, h: 3, datasetConfig: { timeColumn: 'order_date' } }
                ],
                gt
            )
        );
        const wrapper = await mountRuntime();

        const stubs = wrapper.findAll('.dc-stub');
        expect(wrapper.text()).toContain('dashboardRuntime.globalTime');
        expect(JSON.parse(stubs[0].attributes('data-time'))).toEqual([
            { field: 'created_at', operator: '>=', values: ['2026-01-01 00:00:00'] },
            { field: 'created_at', operator: '<=', values: ['2026-01-31 23:59:59'] }
        ]);
        expect(JSON.parse(stubs[1].attributes('data-time'))).toEqual([]);
    });

    it('注释按图表下发：图表级 + 看板级合并', async () => {
        const { list: listAnnotations } = await import('@/api/annotations');
        listAnnotations.mockResolvedValue({
            data: [
                { id: 1, chartId: 11, timeValue: '2026-06', label: '大促', color: '#ef4444' },
                { id: 2, chartId: null, timeValue: '2026-07', label: '发版' }
            ]
        });
        getById.mockResolvedValue(wrapperResponse([chartWidget]));
        const wrapper = await mountRuntime();

        const stub = wrapper.find('.dc-stub');
        const annotations = JSON.parse(stub.attributes('data-annotations'));
        expect(annotations).toHaveLength(2);
        expect(annotations.map((a) => a.id)).toEqual([1, 2]);
    });
});
