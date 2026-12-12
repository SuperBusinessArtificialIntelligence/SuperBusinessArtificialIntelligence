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
    buildChartOption: vi.fn(() => ({ title: { text: 'mock' } })),
    effectiveMetrics: (w) => (w?.metrics || []).filter(Boolean)
}));
vi.mock('@/api/datasets', () => ({
    previewChart: vi.fn()
}));
vi.mock('@/api/charts', () => ({
    create: vi.fn(),
    update: vi.fn(),
    getData: vi.fn()
}));

const { previewChart } = await import('@/api/datasets');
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

    it('运行即预览（不落库）：POST /charts/preview 取数并渲染，不创建图表', async () => {
        previewChart.mockResolvedValue({
            data: { rows: [{ Region: 'North', Revenue: 100 }], metricColumns: ['sum(Revenue)'], rowCount: 1 }
        });
        const wrapper = mountPreview();

        await wrapper.vm.run();
        await flushPromises();

        expect(previewChart).toHaveBeenCalledWith(
            expect.objectContaining({
                dataSourceId: 1,
                datasetId: null,
                datasetConfig: expect.objectContaining({ table: 'sales' }),
                dataRequest: expect.objectContaining({ dimensions: ['Region'], metrics: ['Revenue'] })
            })
        );
        // 预览不落库：不创建/更新资产
        expect(create).not.toHaveBeenCalled();
        expect(update).not.toHaveBeenCalled();
        expect(getData).not.toHaveBeenCalled();
        expect(wrapper.emitted('saved')).toBeUndefined();
        expect(wrapper.vm.isEmpty).toBe(false);
        expect(wrapper.findComponent({ name: 'VChart' }).exists()).toBe(true);
    });

    it('虚拟数据集：datasetId 随预览请求下发', async () => {
        previewChart.mockResolvedValue({ data: { rows: [{ Amount: 5 }], metricColumns: ['sum(Amount)'] } });
        const wrapper = mountPreview({ config: { dimensions: [], metrics: ['Amount'], datasetId: 7, tableName: null } });

        await wrapper.vm.run();
        await flushPromises();

        expect(previewChart).toHaveBeenCalledWith(expect.objectContaining({ datasetId: 7 }));
    });

    it('无数据源时提示且不调用接口', async () => {
        const wrapper = mountPreview({ dataSourceId: null });

        await wrapper.vm.run();

        expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ severity: 'warn' }));
        expect(previewChart).not.toHaveBeenCalled();
        expect(create).not.toHaveBeenCalled();
    });

    it('预览返回空数据时展示空态而不是伪造数据', async () => {
        previewChart.mockResolvedValue({ data: { rows: [], rowCount: 0 } });
        const wrapper = mountPreview();

        await wrapper.vm.run();
        await flushPromises();

        expect(wrapper.vm.isEmpty).toBe(true);
        expect(wrapper.findComponent({ name: 'VChart' }).exists()).toBe(false);
    });

    it('接口异常时展示错误态且不抛出', async () => {
        previewChart.mockRejectedValue(new Error('network'));
        const wrapper = mountPreview();

        await expect(wrapper.vm.run()).resolves.not.toThrow();
        await flushPromises();

        expect(wrapper.vm.errorMessage).toBeTruthy();
        expect(wrapper.findComponent({ name: 'VChart' }).exists()).toBe(false);
    });
});
