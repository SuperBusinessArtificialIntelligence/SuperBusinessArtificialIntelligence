import { describe, expect, it } from 'vitest';
import {
    applyClausesToStates,
    applyClientFilters,
    buildFilterClauses,
    buildFilterStates,
    clauseMatchesRow,
    defaultFilterText,
    defaultFilterValue,
    distinctValuesFromRows,
    emptyFilterValue,
    filtersForWidget,
    globalTimeActive,
    isFilterWidget,
    mergeOptions,
    parseFilterDefaultText,
    parseTimeOverride,
    timeRangeClauses
} from './dashboardFilters';

describe('仪表盘原生筛选器状态', () => {
    it('识别筛选器控件并按默认值初始化状态', () => {
        const widgets = [
            { id: 1, type: 'Filter', filterType: 'multi', filterField: 'Region', filterDefault: ['North'], dataSourceId: 1, tableName: 'sales' },
            { id: 2, type: 'Filter', filterType: 'dateRange', filterField: 'created_at', filterDefault: ['2026-01-01', '2026-01-31'] },
            { id: 3, type: 'Bar', dimensions: ['Region'] }
        ];

        expect(isFilterWidget(widgets[0])).toBe(true);
        expect(isFilterWidget(widgets[2])).toBe(false);

        const states = buildFilterStates(widgets);
        expect(states).toHaveLength(2);
        expect(states[0]).toMatchObject({ id: 1, field: 'Region', value: ['North'] });
        expect(states[1].value[0]).toBeInstanceOf(Date);
        expect(states[1].value[0].getFullYear()).toBe(2026);
    });

    it('多选、单选、搜索、日期区间、数值区间生成正确查询条件', () => {
        expect(buildFilterClauses([{ id: 1, field: 'Region', filterType: 'multi', value: ['North', 'South'] }]))
            .toEqual([{ id: 1, field: 'Region', operator: 'IN', values: ['North', 'South'] }]);

        expect(buildFilterClauses([{ id: 2, field: 'Region', filterType: 'single', value: 'North' }]))
            .toEqual([{ id: 2, field: 'Region', operator: '=', values: ['North'] }]);

        expect(buildFilterClauses([{ id: 3, field: 'Region', filterType: 'search', value: 'nor' }]))
            .toEqual([{ id: 3, field: 'Region', operator: 'LIKE', values: ['%nor%'] }]);

        const range = buildFilterClauses([{ id: 4, field: 'Revenue', filterType: 'range', value: [100, 200] }]);
        expect(range).toEqual([
            { id: 4, field: 'Revenue', operator: '>=', values: [100] },
            { id: 4, field: 'Revenue', operator: '<=', values: [200] }
        ]);

        const dates = buildFilterClauses([
            { id: 5, field: 'created_at', filterType: 'dateRange', value: [new Date(2026, 0, 1), new Date(2026, 0, 31)] }
        ]);
        expect(dates).toEqual([
            { id: 5, field: 'created_at', operator: '>=', values: ['2026-01-01 00:00:00'] },
            { id: 5, field: 'created_at', operator: '<=', values: ['2026-01-31 23:59:59'] }
        ]);
    });

    it('空值不产生查询条件', () => {
        expect(buildFilterClauses([{ id: 1, field: 'Region', filterType: 'multi', value: [] }])).toEqual([]);
        expect(buildFilterClauses([{ id: 2, field: 'Region', filterType: 'search', value: '   ' }])).toEqual([]);
        expect(buildFilterClauses([{ id: 3, field: '', filterType: 'single', value: 'North' }])).toEqual([]);
    });

    it('按目标控件与数据源限定作用域', () => {
        const states = [
            { id: 1, field: 'Region', filterType: 'multi', value: ['North'], dataSourceId: 1, tableName: 'sales', targetWidgetIds: [] },
            { id: 2, field: 'Category', filterType: 'multi', value: ['A'], dataSourceId: 1, tableName: 'sales', targetWidgetIds: [20] },
            { id: 3, field: 'Region', filterType: 'multi', value: ['East'], dataSourceId: 2, tableName: 'orders', targetWidgetIds: [] }
        ];
        const clauses = buildFilterClauses(states);
        const target = { id: 10, dataSourceId: 1, tableName: 'sales', dimensions: ['Region'] };
        const other = { id: 20, dataSourceId: 1, tableName: 'sales', dimensions: ['Category'] };
        const foreign = { id: 30, dataSourceId: 2, tableName: 'orders', dimensions: ['Region'] };

        expect(filtersForWidget(clauses, states, target).map((c) => c.field)).toEqual(['Region']);
        expect(filtersForWidget(clauses, states, other).map((c) => c.field)).toEqual(['Region', 'Category']);
        expect(filtersForWidget(clauses, states, foreign).map((c) => c.field)).toEqual(['Region']);
    });

    it('客户端兜底过滤：字段缺失不丢弃，支持包含与数值区间', () => {
        const rows = [
            { Region: 'North', Revenue: 100 },
            { Region: 'South', Revenue: 50 },
            { Category: 'A', Revenue: 150 }
        ];

        expect(applyClientFilters(rows, [{ field: 'Region', values: ['North'] }])).toHaveLength(2);
        expect(applyClientFilters(rows, [{ field: 'Region', operator: 'LIKE', values: ['%sou%'] }])).toHaveLength(2);
        expect(applyClientFilters(rows, [{ field: 'Revenue', operator: '>=', values: [100] }])).toHaveLength(2);
        expect(clauseMatchesRow({ Category: 'A' }, { field: 'Region', values: ['North'] })).toBe(true);
    });

    it('从 URL 扁平条件恢复各类型筛选器状态', () => {
        const states = buildFilterStates([
            { id: 1, type: 'Filter', filterType: 'multi', filterField: 'Region' },
            { id: 2, type: 'Filter', filterType: 'search', filterField: 'Category' },
            { id: 3, type: 'Filter', filterType: 'dateRange', filterField: 'created_at' }
        ]);
        const restored = applyClausesToStates(states, [
            { field: 'Region', values: ['North'] },
            { field: 'Category', operator: 'LIKE', values: ['%foo%'] },
            { field: 'created_at', operator: '>=', values: ['2026-01-01 00:00:00'] },
            { field: 'created_at', operator: '<=', values: ['2026-01-31 23:59:59'] }
        ]);

        expect(restored[0].value).toEqual(['North']);
        expect(restored[1].value).toBe('foo');
        expect(restored[2].value[0]).toBeInstanceOf(Date);
        expect(restored[2].value[1].getDate()).toBe(31);
    });

    it('默认值文本与状态互转', () => {
        expect(defaultFilterValue({ filterType: 'multi', filterDefault: 'a, b' })).toEqual(['a', 'b']);
        expect(defaultFilterText({ filterDefault: ['a', 'b'] })).toBe('a, b');
        expect(parseFilterDefaultText({ filterType: 'range' }, '1, 9')).toEqual([1, 9]);
        expect(parseFilterDefaultText({ filterType: 'multi' }, 'a, b')).toEqual(['a', 'b']);
        expect(parseFilterDefaultText({ filterType: 'single' }, 'x')).toBe('x');
        expect(emptyFilterValue({ filterType: 'multi' })).toEqual([]);
        expect(emptyFilterValue({ filterType: 'search' })).toBe('');
    });

    it('候选值去重、排序并与后端候选值合并', () => {
        const rows = [{ Region: 'South' }, { Region: 'North' }, { Region: 'South' }, { Region: null }];
        expect(distinctValuesFromRows(rows, 'Region')).toEqual(['North', 'South']);
        expect(mergeOptions([2, 1], ['3', 2])).toEqual([1, 2, '3']);
    });
});

describe('全局时间范围', () => {
    const gt = { enabled: true, timeColumn: 'created_at', timeStart: '2026-01-01', timeEnd: '2026-01-31' };

    it('未启用/缺时间列/无起止值时不生效', () => {
        expect(globalTimeActive(gt)).toBe(true);
        expect(globalTimeActive({ ...gt, enabled: false })).toBe(false);
        expect(globalTimeActive({ ...gt, timeColumn: '' })).toBe(false);
        expect(globalTimeActive({ ...gt, timeStart: '', timeEnd: '' })).toBe(false);
        expect(timeRangeClauses({ enabled: true, timeColumn: '' })).toEqual([]);
    });

    it('生成 >= / <= 双条件，右端点含当日 23:59:59', () => {
        expect(timeRangeClauses(gt)).toEqual([
            { field: 'created_at', operator: '>=', values: ['2026-01-01 00:00:00'] },
            { field: 'created_at', operator: '<=', values: ['2026-01-31 23:59:59'] }
        ]);
    });

    it('运行时覆盖值优先于看板默认值', () => {
        const override = [new Date(2026, 1, 1), new Date(2026, 1, 28)];
        const clauses = timeRangeClauses(gt, override);
        expect(clauses[0].values).toEqual(['2026-02-01 00:00:00']);
        expect(clauses[1].values).toEqual(['2026-02-28 23:59:59']);
    });

    it('仅一端时只生成单条件；URL 覆盖值可解析', () => {
        const half = timeRangeClauses({ ...gt, timeEnd: '' });
        expect(half).toEqual([{ field: 'created_at', operator: '>=', values: ['2026-01-01 00:00:00'] }]);

        const parsed = parseTimeOverride(JSON.stringify(['2026-03-01', '2026-03-31']));
        expect(parsed[0].getMonth()).toBe(2);
        expect(parseTimeOverride('not-json')).toBeNull();
        expect(parseTimeOverride(JSON.stringify([]))).toBeNull();
    });
});
