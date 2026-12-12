import { afterEach, describe, expect, it, vi } from 'vitest';
import { buildChartOption, isKnownChartType, registerChartType, registeredChartTypes, unregisterChartType } from '@/utils/chartOptions';
import { clearRegistry, getRenderer } from '@/utils/chartRegistry';

vi.mock('@/i18n', () => ({ t: (key) => key }));
vi.mock('echarts', () => ({ registerMap: vi.fn() }));
vi.mock('echarts-wordcloud', () => ({}));

describe('viz 插件注册表', () => {
    afterEach(() => {
        clearRegistry();
    });

    it('注册自定义图表：buildChartOption 优先调用注册的 renderer，注释层照常应用', () => {
        const option = { series: [{ type: 'custom', data: [1] }] };
        const detach = registerChartType({
            type: 'myChart',
            name: '我的图表',
            renderer: () => option
        });

        expect(isKnownChartType('myChart')).toBe(true);
        expect(getRenderer('myChart')).toBeTypeOf('function');
        expect(buildChartOption('myChart', {}, { rows: [] })).toBe(option);

        // 注释层与内置一致：带 annotations 的 widget 会注入 markLine
        const withMarks = buildChartOption('myChart', { annotations: [{ timeValue: '2026-06', label: 'x' }] }, { rows: [] });
        expect(withMarks.series[0].markLine).toBeTruthy();

        detach();
        expect(isKnownChartType('myChart')).toBe(false);
        // 未注册后回落内置构建器路径（不再走插件 renderer）
        expect(buildChartOption('myChart', {}, { rows: [{ a: 1 }] })).not.toBe(option);
    });

    it('重复注册覆盖旧定义；unregisterChartType 生效；registeredChartTypes 列出全部', () => {
        const first = registerChartType({ type: 'dup', name: 'A', renderer: () => null });
        const second = registerChartType({ type: 'dup', name: 'B', renderer: () => ({ series: [] }) });

        expect(registeredChartTypes()).toHaveLength(1);
        expect(registeredChartTypes()[0].name).toBe('B');
        second();
        unregisterChartType('dup');
        expect(registeredChartTypes()).toHaveLength(0);
        // 取消函数可重复调用（幂等）
        expect(() => first()).not.toThrow();
    });

    it('非法定义拒绝注册（缺 renderer / 缺 type）', () => {
        expect(() => registerChartType({ type: 'x', name: 'x' })).toThrow();
        expect(() => registerChartType({ name: 'x', renderer: () => null })).toThrow();
        expect(registeredChartTypes()).toHaveLength(0);
    });

    it('内置图表不受注册表影响；isKnownChartType 对内置类型恒真', () => {
        expect(isKnownChartType('Bar')).toBe(true);
        const option = buildChartOption(
            'Bar',
            { dimensions: ['Region'], metrics: ['Revenue'] },
            { rows: [{ Region: 'North', Revenue: 10 }] }
        );
        expect(option.series[0].type).toBe('bar');
    });
});
