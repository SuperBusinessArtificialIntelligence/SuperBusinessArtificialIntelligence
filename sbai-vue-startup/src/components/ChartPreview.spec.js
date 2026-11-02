import { describe, it, expect, vi, beforeEach } from 'vitest';
import { mount, flushPromises } from '@vue/test-utils';

const toastAdd = vi.fn();
vi.mock('primevue/usetoast', () => ({
    useToast: () => ({ add: toastAdd, warn: toastAdd, error: toastAdd })
}));
vi.mock('@/i18n', () => ({ t: (key) => key }));
vi.mock('vue-echarts', () => ({
    default: { name: 'VChart', props: ['option', 'autoresize'], template: '<div class="vchart-stub" />' }
}));
vi.mock('@/utils/chartOptions', () => ({
    buildChartOption: vi.fn(() => ({ title: { text: 'mock' } }))
}));
vi.mock('@/api/charts', () => ({
    create: vi.fn(),
    update: vi.fn(),
    getData: vi.fn()
}));

const { create, update, getData } = await import('@/api/charts');
const { default: ChartPreview } = await import('@/components/ChartPreview.vue');

function mountPreview(props = {}) {
    return mount(ChartPreview, {
        props: {
            type: 'Bar',
            config: { dimensions: ['Region'], metrics: ['Revenue'], filters: [], schema: 's', tableName: 'sales' },
            dataSourceId: 1,
            chartName: '销售柱图',
            ...props
        }
    });
}

describe('ChartPreview 业务回归', () => {
    beforeEach(() => {
        vi.clearAllMocks();
        localStorage.clear();
    });

    it('新图表：创建成功后取数并渲染，触发 saved', async () => {
        create.mockResolvedValue({ data: { id: 11 } });
        getData.mockResolvedValue({ data: { rows: [{ Region: 'North', Revenue: 100 }] } });
        const wrapper = mountPreview();

        await wrapper.vm.run();
        await flushPromises();

        expect(create).toHaveBeenCalledWith(expect.objectContaining({ name: '销售柱图', chartType: 'Bar', dataSourceId: 1 }));
        expect(getData).toHaveBeenCalledWith(11);
        expect(wrapper.emitted('saved')).toEqual([[11]]);
        expect(wrapper.vm.isMock).toBe(false);
        expect(wrapper.findComponent({ name: 'VChart' }).exists()).toBe(true);
    });

    it('已有图表：更新后取数', async () => {
        update.mockResolvedValue({ data: {} });
        getData.mockResolvedValue({ data: { rows: [] } });
        const wrapper = mountPreview({ chartId: 5 });

        await wrapper.vm.run();
        await flushPromises();

        expect(update).toHaveBeenCalledWith(5, expect.objectContaining({ chartType: 'Bar' }));
        expect(getData).toHaveBeenCalledWith(5);
        expect(create).not.toHaveBeenCalled();
    });

    it('无数据源时提示且不调用接口', async () => {
        const wrapper = mountPreview({ dataSourceId: null });

        await wrapper.vm.run();

        expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ severity: 'warn' }));
        expect(create).not.toHaveBeenCalled();
        expect(getData).not.toHaveBeenCalled();
    });

    it('创建失败（无 id）时提示错误', async () => {
        create.mockResolvedValue({ data: null });
        const wrapper = mountPreview();

        await wrapper.vm.run();
        await flushPromises();

        expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ severity: 'error' }));
        expect(getData).not.toHaveBeenCalled();
    });

    it('取数返回空数据时回退 mock 渲染', async () => {
        create.mockResolvedValue({ data: { id: 12 } });
        getData.mockResolvedValue({ data: null });
        const wrapper = mountPreview();

        await wrapper.vm.run();
        await flushPromises();

        expect(wrapper.vm.isMock).toBe(true);
    });

    it('接口异常时回退 mock 渲染且不抛出', async () => {
        create.mockRejectedValue(new Error('network'));
        const wrapper = mountPreview();

        await expect(wrapper.vm.run()).resolves.not.toThrow();
        await flushPromises();

        expect(wrapper.vm.isMock).toBe(true);
    });
});
