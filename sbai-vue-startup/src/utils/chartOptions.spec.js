import { describe, it, expect, vi } from 'vitest';
import { applyAnnotations, buildChartOption, extractSeries, effectiveMetrics, parseMetrics, typeNameMap, CHART_TYPES } from '@/utils/chartOptions';

vi.mock('@/i18n', () => ({ t: (key) => key }));
vi.mock('echarts', () => ({ registerMap: vi.fn() }));
vi.mock('echarts-wordcloud', () => ({}));

describe('chartOptions 取数与渲染口径', () => {
    it('typeNameMap 覆盖全部 25 个 UI 图表类型，与后端编码一一对应', () => {
        const uiNames = CHART_TYPES.map((c) => c.name);
        const mapped = Object.values(typeNameMap);

        expect(uiNames).toHaveLength(25);
        expect(new Set(mapped)).toEqual(new Set(uiNames));
        // 后端小写编码可全部映射为 UI 名称
        Object.keys(typeNameMap).forEach((code) => {
            expect(typeNameMap[code]).toMatch(/^[A-Z]/);
        });
    });
    it('无数据时返回 null，不伪造序列', () => {
        expect(buildChartOption('Bar', { dimensions: ['Region'], metrics: ['Revenue'] }, { rows: [] })).toBeNull();
        expect(buildChartOption('Bar', { dimensions: ['Region'], metrics: ['Revenue'] }, null)).toBeNull();
    });

    it('多指标按列位置生成多条真实序列', () => {
        const option = buildChartOption(
            'Bar',
            { dimensions: ['Region'], metrics: ['Revenue', 'Cost'] },
            {
                dimensionColumns: ['Region'],
                metricColumns: ['SUM(Revenue)', 'SUM(Cost)'],
                rows: [
                    { Region: 'North', 'SUM(Revenue)': 100, 'SUM(Cost)': 40 },
                    { Region: 'South', 'SUM(Revenue)': 50, 'SUM(Cost)': 20 }
                ]
            }
        );

        expect(option.xAxis.data).toEqual(['North', 'South']);
        expect(option.series).toHaveLength(2);
        expect(option.series[0].name).toBe('SUM(Revenue)');
        expect(option.series[0].data).toEqual([100, 50]);
        expect(option.series[1].data).toEqual([40, 20]);
    });

    it('时间粒度的方言列名与维度列名不一致时按位置对齐', () => {
        const option = buildChartOption(
            'Line',
            { dimensions: ['Region'], metrics: ['Revenue'], timeColumn: 'created_at', timeGrain: 'month' },
            {
                dimensionColumns: ["DATE_TRUNC('month', created_at)", 'Region'],
                metricColumns: ['SUM(Revenue)'],
                rows: [
                    { "DATE_TRUNC('MONTH', created_at)": '2026-01-01', Region: 'North', 'SUM(Revenue)': 10 },
                    { "DATE_TRUNC('MONTH', created_at)": '2026-02-01', Region: 'North', 'SUM(Revenue)': 20 }
                ]
            }
        );

        expect(option.xAxis.data).toEqual(['2026-01-01 / North', '2026-02-01 / North']);
        expect(option.series[0].data).toEqual([10, 20]);
    });

    it('旧字段模型把首列当维度、其余列当指标', () => {
        const extracted = extractSeries(
            { dimensions: [], metrics: [] },
            { rows: [{ Region: 'North', Revenue: 100 }, { Region: 'South', Revenue: 50 }] }
        );

        expect(extracted.categories).toEqual(['North', 'South']);
        expect(extracted.series).toHaveLength(1);
        expect(extracted.series[0].data).toEqual([100, 50]);
    });

    it('旧字段模型后端把全部普通字段标为维度时仍按首列分组', () => {
        const extracted = extractSeries(
            { dimensions: [], metrics: [] },
            {
                semantic: false,
                dimensionColumns: ['Region', 'Revenue'],
                metricColumns: [],
                rows: [{ Region: 'North', Revenue: 100 }, { Region: 'South', Revenue: 50 }]
            }
        );

        expect(extracted.categories).toEqual(['North', 'South']);
        expect(extracted.series[0].data).toEqual([100, 50]);
    });

    it('语义模型只有维度没有指标时返回 null', () => {
        const extracted = extractSeries(
            { dimensions: ['Region'], metrics: [] },
            {
                semantic: true,
                dimensionColumns: ['Region'],
                metricColumns: [],
                rows: [{ Region: 'North' }, { Region: 'South' }]
            }
        );

        expect(extracted).toBeNull();
    });

    it('全部指标为空时返回 null（不渲染空壳假数据）', () => {
        const option = buildChartOption(
            'Bar',
            { dimensions: ['Region'], metrics: ['Revenue'] },
            { dimensionColumns: ['Region'], metricColumns: ['SUM(Revenue)'], rows: [{ Region: 'North', 'SUM(Revenue)': null }] }
        );
        expect(option).toBeNull();
    });

    it('箱线图指标不足 5 个时不合成数值', () => {
        const option = buildChartOption(
            'Boxplot',
            { dimensions: ['Region'], metrics: ['Revenue'] },
            { dimensionColumns: ['Region'], metricColumns: ['SUM(Revenue)'], rows: [{ Region: 'North', 'SUM(Revenue)': 100 }] }
        );
        expect(option).toBeNull();
    });

    it('蜡烛图指标不足 4 个时不合成数值', () => {
        const option = buildChartOption(
            'Candlestick',
            { dimensions: ['Region'], metrics: ['Revenue'] },
            { dimensionColumns: ['Region'], metricColumns: ['SUM(Revenue)'], rows: [{ Region: 'North', 'SUM(Revenue)': 100 }] }
        );
        expect(option).toBeNull();
    });

    it('指标表达式：裸列按聚合方式转换，已聚合表达式保持不变', () => {
        expect(effectiveMetrics({ metrics: ['Revenue'], metricAgg: 'avg' })).toEqual(['avg(Revenue)']);
        expect(effectiveMetrics({ metrics: ['SUM(Revenue)'], metricAgg: 'avg' })).toEqual(['SUM(Revenue)']);
        expect(effectiveMetrics({ metrics: ['customer_id'], metricAgg: 'count_distinct' })).toEqual(['count(distinct customer_id)']);
    });

    it('编辑回填：从指标表达式反解列名与聚合方式', () => {
        expect(parseMetrics(['sum(Revenue)', 'sum(Cost)'])).toEqual({ columns: ['Revenue', 'Cost'], aggregate: 'sum' });
        expect(parseMetrics(['Revenue', 'Cost'])).toEqual({ columns: ['Revenue', 'Cost'], aggregate: null });
        expect(parseMetrics(['sum(Revenue)', 'avg(Cost)'])).toEqual({ columns: ['Revenue', 'Cost'], aggregate: null });
    });
});

describe('注释层标记', () => {
    const baseOption = () =>
        buildChartOption('Bar', { dimensions: ['Month'], metrics: ['Revenue'] }, {
            rows: [
                { Month: '2026-05', Revenue: 10 },
                { Month: '2026-06', Revenue: 20 },
                { Month: '2026-07', Revenue: 30 }
            ]
        });

    it('单点注释生成 markLine（颜色/文案透传），区间注释生成 markArea', () => {
        const option = applyAnnotations(baseOption(), {
            annotations: [
                { timeValue: '2026-06', label: '大促', color: '#ef4444' },
                { timeValue: '2026-06', endValue: '2026-07', label: '发版窗口', color: '#6366f1' }
            ]
        });
        const series = option.series[0];
        expect(series.markLine.data[0]).toMatchObject({ xAxis: '2026-06', name: '大促' });
        expect(series.markLine.data[0].lineStyle.color).toBe('#ef4444');
        expect(series.markArea.data[0][0]).toMatchObject({ xAxis: '2026-06', name: '发版窗口' });
        expect(series.markArea.data[0][1]).toMatchObject({ xAxis: '2026-07' });
    });

    it('无注释时不注入标记；无 series 时安全返回', () => {
        const clean = baseOption();
        expect(applyAnnotations(clean, { annotations: [] })).toBe(clean);
        expect(applyAnnotations(null, { annotations: [{ timeValue: 'x' }] })).toBeNull();
    });
});
