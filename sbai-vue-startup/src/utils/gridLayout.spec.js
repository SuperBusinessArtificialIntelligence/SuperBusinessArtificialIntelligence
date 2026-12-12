import { describe, expect, it } from 'vitest';
import {
    GRID_COLS,
    ROW_STEP,
    allHaveCoords,
    autoPlace,
    canvasHeightPx,
    clampToGrid,
    contentHeightPx,
    defaultSize,
    hasGridCoords,
    maxY,
    normalizeWidgets,
    overlaps,
    resolveOverlaps,
    widgetGridStyle
} from './gridLayout';

describe('gridLayout basics', () => {
    it('hasGridCoords/allHaveCoords 判定', () => {
        expect(hasGridCoords({ x: 0, y: 0, w: 4, h: 3 })).toBe(true);
        expect(hasGridCoords({ col: 1, row: 1, w: 6, h: 3 })).toBe(false);
        expect(hasGridCoords({ x: 0, y: 0, w: 0, h: 3 })).toBe(false);
        expect(allHaveCoords([{ x: 0, y: 0, w: 4, h: 3 }, { x: 4, y: 0, w: 4, h: 3 }])).toBe(true);
        expect(allHaveCoords([{ x: 0, y: 0, w: 4, h: 3 }, { row: 2 }])).toBe(false);
        expect(allHaveCoords([])).toBe(false);
    });

    it('defaultSize 按类型给出尺寸：全宽组件 12 列、图表 1/3 宽、筛选器 4x2', () => {
        expect(defaultSize('Title')).toEqual({ w: 12, h: 2 });
        expect(defaultSize('Markdown')).toEqual({ w: 12, h: 2 });
        expect(defaultSize('Image')).toEqual({ w: 6, h: 3 });
        expect(defaultSize('Filter')).toEqual({ w: 4, h: 2 });
        expect(defaultSize('Bar')).toEqual({ w: 4, h: 3 });
    });

    it('widgetGridStyle 生成 grid-column/grid-row', () => {
        expect(widgetGridStyle({ x: 4, y: 2, w: 4, h: 3 })).toEqual({ gridColumn: '5 / span 4', gridRow: '3 / span 3' });
        expect(widgetGridStyle({ row: 1 })).toEqual({});
    });

    it('contentHeightPx/canvasHeightPx 换算行高', () => {
        expect(contentHeightPx({ x: 0, y: 0, w: 4, h: 3 })).toBe(3 * ROW_STEP - 16);
        expect(contentHeightPx({ row: 1 })).toBeNull();
        expect(canvasHeightPx([{ x: 0, y: 0, w: 4, h: 3 }])).toBe(3 * ROW_STEP - 16);
    });

    it('clampToGrid 限制在 12 列内', () => {
        const clamped = clampToGrid({ x: 10, y: -5, w: 30, h: 0 });
        expect(clamped.w).toBe(GRID_COLS);
        expect(clamped.x).toBe(0);
        expect(clamped.y).toBe(0);
        expect(clamped.h).toBe(1);
    });
});

describe('normalizeWidgets 迁移旧布局', () => {
    it('缺坐标的控件按类型顺序布点，已有坐标不动', () => {
        const widgets = normalizeWidgets([
            { id: 'a', type: 'Bar', row: 1 },
            { id: 't', type: 'Title', row: 2 },
            { id: 'fixed', type: 'Bar', x: 8, y: 10, w: 4, h: 3 }
        ]);
        const a = widgets.find((w) => w.id === 'a');
        const t = widgets.find((w) => w.id === 't');
        // 混合场景：缺坐标的旧控件从现有占用（maxY=13）之后顺序布点，避免与已有栅格控件重叠
        expect(a).toMatchObject({ x: 0, y: 13, w: 4, h: 3 });
        expect(t).toMatchObject({ x: 0, y: 16, w: 12, h: 2 });
        expect(widgets.find((w) => w.id === 'fixed')).toMatchObject({ x: 8, y: 10, w: 4, h: 3 });
        expect(allHaveCoords(widgets)).toBe(true);
    });

    it('连续图表按 0/4/8 循环排成三列带，换行推进 cursorY', () => {
        const widgets = normalizeWidgets([
            { id: 1, type: 'Bar', row: 1 },
            { id: 2, type: 'Line', row: 2 },
            { id: 3, type: 'Pie', row: 3 },
            { id: 4, type: 'Bar', row: 4 }
        ]);
        const byId = Object.fromEntries(widgets.map((w) => [w.id, w]));
        expect(byId[1]).toMatchObject({ x: 0, y: 0 });
        expect(byId[2]).toMatchObject({ x: 4, y: 0 });
        expect(byId[3]).toMatchObject({ x: 8, y: 0 });
        expect(byId[4]).toMatchObject({ x: 0, y: 3 });
    });

    it('半宽组件按 0/6 循环', () => {
        const widgets = normalizeWidgets([
            { id: 1, type: 'Image', row: 1 },
            { id: 2, type: 'Image', row: 2 }
        ]);
        expect(widgets[0]).toMatchObject({ x: 0, y: 0, w: 6 });
        expect(widgets[1]).toMatchObject({ x: 6, y: 0, w: 6 });
    });
});

describe('autoPlace 与 resolveOverlaps', () => {
    it('autoPlace 优先填补空隙', () => {
        const placed = [
            { x: 0, y: 0, w: 4, h: 3 },
            { x: 8, y: 0, w: 4, h: 3 }
        ];
        expect(autoPlace(placed, { w: 4, h: 3 })).toEqual({ x: 4, y: 0, w: 4, h: 3 });
    });

    it('autoPlace 无空隙时追加到最底部', () => {
        const placed = [0, 1, 2].map((i) => ({ x: i * 4, y: 0, w: 4, h: 3 }));
        expect(autoPlace(placed, { w: 4, h: 3 })).toEqual({ x: 0, y: 3, w: 4, h: 3 });
    });

    it('resolveOverlaps 把重叠者推到目标下方并迭代至稳定', () => {
        const widgets = [
            { id: 'm', x: 0, y: 0, w: 12, h: 2 },
            { id: 'a', x: 0, y: 0, w: 4, h: 3 },
            { id: 'b', x: 4, y: 1, w: 4, h: 2 }
        ];
        const resolved = resolveOverlaps(widgets, 'm');
        const get = (id) => resolved.find((w) => w.id === id);
        expect(get('a').y).toBe(2);
        // b 与 m 重叠被推到 m 底边之下（y=2）；b 与 a 无横向重叠，不再下推
        expect(get('b').y).toBe(2);
        expect(resolved.some((w) => w !== get('m') && overlaps(get('m'), w))).toBe(false);
    });

    it('无重叠时 resolveOverlaps 原样保留', () => {
        const widgets = [
            { id: 'm', x: 0, y: 0, w: 4, h: 2 },
            { id: 'a', x: 4, y: 0, w: 4, h: 2 }
        ];
        const resolved = resolveOverlaps(widgets, 'm');
        expect(resolved.find((w) => w.id === 'a').y).toBe(0);
    });

    it('maxY 计算占用底边', () => {
        expect(maxY([{ x: 0, y: 2, w: 4, h: 3 }, { x: 0, y: 0, w: 4, h: 1 }])).toBe(5);
    });
});
