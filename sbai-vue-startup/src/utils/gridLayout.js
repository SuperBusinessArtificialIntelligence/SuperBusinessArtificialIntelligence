/**
 * 仪表盘自由栅格布局（零依赖，对齐 Superset react-grid-layout 的核心能力）：
 *
 * - 12 列栅格，行高固定 ROW_H、行距 ROW_GAP；每个控件以 {x, y, w, h} 栅格坐标存储在 layoutJson；
 * - 旧布局（col/row/w/h，col 恒为 1、无 x/y）按类型默认尺寸顺序迁移，尽量复现旧版观感
 *   （旧版运行时图表为三列 col-span-4，编辑器画布为半宽）；
 * - 自动布点 autoPlace 供拖入新控件使用（优先补空隙），resolveOverlaps 供移动落点使用
 *   （重叠者被推到目标下方，多轮迭代保证最终无重叠）；
 * - 渲染只需 widgetGridStyle：grid-column/grid-row 内联样式，运行时与编辑器共用同一坐标语义。
 */

export const GRID_COLS = 12;
export const ROW_H = 80;
export const ROW_GAP = 16;
/** 一行栅格单元的总高（用于吸附换算） */
export const ROW_STEP = ROW_H + ROW_GAP;

/** 全宽组件类型（与旧版 layoutSpan 的全宽口径一致） */
const FULL_WIDTH_TYPES = new Set(['Title', 'Text', 'Markdown', 'Rich Text', 'Divider', 'Tab', 'Container']);
const HALF_WIDTH_TYPES = new Set(['Image']);

/** 控件类型 → 默认栅格尺寸（迁移与拖入新控件共用） */
export function defaultSize(type) {
    if (FULL_WIDTH_TYPES.has(type)) return { w: GRID_COLS, h: 2 };
    if (HALF_WIDTH_TYPES.has(type)) return { w: 6, h: 3 };
    if (type === 'Filter') return { w: 4, h: 2 };
    // 图表与未知类型：三分之一宽（复现旧版三列图表带）
    return { w: 4, h: 3 };
}

export function hasGridCoords(w) {
    return (
        Number.isFinite(Number(w?.x)) &&
        Number.isFinite(Number(w?.y)) &&
        Number.isInteger(Number(w?.w)) &&
        Number(w.w) > 0 &&
        Number.isInteger(Number(w?.h)) &&
        Number(w.h) > 0
    );
}

/** 所有可见控件都具备栅格坐标 → 运行时/编辑器启用自由栅格渲染 */
export function allHaveCoords(widgets = []) {
    return (widgets || []).length > 0 && (widgets || []).every(hasGridCoords);
}

export function clampToGrid(w) {
    const next = { ...w };
    const width = Math.round(Number(next.w));
    next.w = Math.max(1, Math.min(GRID_COLS, Number.isFinite(width) ? width : 4));
    const height = Math.round(Number(next.h));
    next.h = Math.max(1, Number.isFinite(height) ? height : 3);
    next.x = Math.max(0, Math.min(GRID_COLS - next.w, Math.round(Number(next.x) || 0)));
    next.y = Math.max(0, Math.round(Number(next.y) || 0));
    return next;
}

/**
 * 迁移：为缺坐标的旧控件按类型默认尺寸顺序布点（带模型）。
 * 同一带内按宽度类排布（1/3 宽三列、1/2 宽两列），放不下或遇到全宽组件则结束当前带；
 * 已有坐标的控件保持不动，新控件从现有占用底边（maxY）之后开始。
 */
export function normalizeWidgets(widgets = []) {
    const out = (widgets || []).map((w) => ({ ...w }));
    const pending = out
        .filter((w) => !hasGridCoords(w))
        .sort((a, b) => (Number(a.row) || 0) - (Number(b.row) || 0) || String(a.id).localeCompare(String(b.id)));
    if (!pending.length) return out;

    let bandStartY = maxY(out);
    let bandX = 0;
    let bandH = 0;
    for (const w of pending) {
        const size = defaultSize(w.type);
        w.w = size.w;
        w.h = size.h;
        if (bandX + size.w > GRID_COLS) {
            // 当前带放不下 → 结束本带，开新带
            bandStartY += bandH;
            bandX = 0;
            bandH = 0;
        }
        if (size.w >= GRID_COLS) {
            // 全宽独占一带
            w.x = 0;
            w.y = bandStartY;
            bandStartY += size.h;
            bandX = 0;
            bandH = 0;
            continue;
        }
        w.x = bandX;
        w.y = bandStartY;
        bandX += size.w;
        bandH = Math.max(bandH, size.h);
    }
    return out;
}

export function maxY(widgets = []) {
    return (widgets || []).reduce((acc, w) => Math.max(acc, hasGridCoords(w) ? Number(w.y) + Number(w.h) : 0), 0);
}

export function overlaps(a, b) {
    return (
        Number(a.x) < Number(b.x) + Number(b.w) &&
        Number(b.x) < Number(a.x) + Number(a.w) &&
        Number(a.y) < Number(b.y) + Number(b.h) &&
        Number(b.y) < Number(a.y) + Number(a.h)
    );
}

/** 行优先扫描第一个不与任何控件重叠的位置；无空隙时追加到最底部。 */
export function autoPlace(widgets = [], size = { w: 4, h: 3 }) {
    const placed = (widgets || []).filter(hasGridCoords);
    const w = Math.max(1, Math.min(GRID_COLS, size.w));
    const h = Math.max(1, size.h);
    const limitY = maxY(placed) + h;
    for (let y = 0; y <= limitY; y += 1) {
        for (let x = 0; x <= GRID_COLS - w; x += 1) {
            const candidate = { x, y, w, h };
            if (!placed.some((p) => overlaps(candidate, p))) {
                return { ...candidate };
            }
        }
    }
    return { x: 0, y: maxY(placed), w, h };
}

/**
 * 移动/缩放落点后的重叠消解：与 moved 重叠的其他控件被推到 moved 底边之下（保持 x/w），
 * 推入后若再与他人重叠则继续下推，迭代至稳定（上限 100 轮防死循环）。
 */
export function resolveOverlaps(widgets = [], movedId) {
    const out = (widgets || []).map((w) => ({ ...w }));
    const moved = out.find((w) => String(w.id) === String(movedId));
    if (!moved || !hasGridCoords(moved)) return out;
    for (let round = 0; round < 100; round += 1) {
        let changed = false;
        for (const w of out) {
            if (w === moved || !hasGridCoords(w)) continue;
            if (overlaps(moved, w)) {
                w.y = Number(moved.y) + Number(moved.h);
                changed = true;
            }
        }
        if (!changed) break;
    }
    return out;
}

/** CSS Grid 内联样式：运行时与编辑器共用同一坐标语义。 */
export function widgetGridStyle(w) {
    if (!hasGridCoords(w)) return {};
    return {
        gridColumn: `${Number(w.x) + 1} / span ${Number(w.w)}`,
        gridRow: `${Number(w.y) + 1} / span ${Number(w.h)}`
    };
}

/** 控件内容区高度（px）：h 个行单元减去最后一个行距。 */
export function contentHeightPx(w) {
    if (!hasGridCoords(w)) return null;
    return Number(w.h) * ROW_STEP - ROW_GAP;
}

/** 画布容器需要的总高度（px）。 */
export function canvasHeightPx(widgets = []) {
    return Math.max(1, maxY(widgets)) * ROW_STEP - ROW_GAP;
}
