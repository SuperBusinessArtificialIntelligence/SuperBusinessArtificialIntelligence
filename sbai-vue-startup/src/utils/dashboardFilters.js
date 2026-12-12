/**
 * 仪表盘原生筛选器的状态与查询条件转换。
 *
 * 设计目标：
 * 1. 筛选器配置随 layoutJson 持久化，运行时不再依赖“从图表行里临时拼字段”。
 * 2. 状态 → 查询条件、URL 恢复、作用域、客户端兜底过滤都集中在这里，便于测试。
 */

export const FILTER_WIDGET_TYPE = 'Filter';
export const FILTER_TYPES = ['multi', 'single', 'search', 'dateRange', 'range'];

export function isFilterWidget(widget) {
    return widget?.type === FILTER_WIDGET_TYPE;
}

function pad(value) {
    return String(value).padStart(2, '0');
}

/** 将 Date / ISO / yyyy-MM-dd 统一成 Date，纯日期按本地时间解析，避免时区偏移。 */
export function toDateObject(value) {
    if (value instanceof Date) return Number.isNaN(value.getTime()) ? null : new Date(value.getTime());
    if (value === null || value === undefined || value === '') return null;
    if (typeof value === 'string') {
        const dateOnly = value.match(/^(\d{4})-(\d{2})-(\d{2})$/);
        if (dateOnly) return new Date(Number(dateOnly[1]), Number(dateOnly[2]) - 1, Number(dateOnly[3]));
    }
    const parsed = new Date(value);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
}

/** 将日期格式化为 SQL 可比较的本地时间字符串；endOfDay 用于区间右端点。 */
export function dateToSql(value, endOfDay = false) {
    const date = toDateObject(value);
    if (!date) return null;
    const day = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
    const time = endOfDay
        ? '23:59:59'
        : `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
    return `${day} ${time}`;
}

export function defaultFilterValue(widget) {
    const def = widget?.filterDefault;
    switch (widget?.filterType || 'multi') {
        case 'multi':
            if (Array.isArray(def)) return def.filter((v) => v !== null && v !== undefined && v !== '');
            if (def === null || def === undefined || def === '') return [];
            return String(def)
                .split(',')
                .map((v) => v.trim())
                .filter(Boolean);
        case 'single':
        case 'search':
            return def === null || def === undefined ? '' : String(def);
        case 'dateRange': {
            if (!Array.isArray(def)) return [];
            return [toDateObject(def[0]), toDateObject(def[1])];
        }
        case 'range': {
            if (!Array.isArray(def)) return [];
            return [def[0] ?? null, def[1] ?? null];
        }
        default:
            return def ?? '';
    }
}

/** 清空筛选器时对应类型的空值结构。 */
export function emptyFilterValue(widget) {
    switch (widget?.filterType || 'multi') {
        case 'multi':
        case 'dateRange':
        case 'range':
            return [];
        case 'single':
        case 'search':
            return '';
        default:
            return '';
    }
}

/** 从画布控件里提取筛选器状态，顺序与筛选器控件一致。 */
export function buildFilterStates(widgets = []) {
    return (widgets || []).filter(isFilterWidget).map((widget) => ({
        id: widget.id,
        field: widget.filterField || widget.field || '',
        label: widget.label || widget.filterField || widget.field || '',
        filterType: widget.filterType || 'multi',
        dataSourceId: widget.dataSourceId ?? null,
        tableName: widget.tableName || '',
        targetWidgetIds: Array.isArray(widget.targetWidgetIds) ? [...widget.targetWidgetIds] : [],
        value: defaultFilterValue(widget)
    }));
}

function filled(value) {
    return value !== null && value !== undefined && value !== '';
}

/** 单个筛选器状态 → 后端 ChartFilter 条件列表。空值不生成条件。 */
export function filterClausesForState(state) {
    const field = state?.field;
    if (!field) return [];
    const id = state.id;
    const type = state.filterType || 'multi';
    const value = state.value;

    if (type === 'multi') {
        const values = (Array.isArray(value) ? value : []).filter(filled);
        return values.length ? [{ id, field, operator: 'IN', values }] : [];
    }
    if (type === 'single') {
        return filled(value) ? [{ id, field, operator: '=', values: [value] }] : [];
    }
    if (type === 'search') {
        const text = String(value ?? '').trim();
        return text ? [{ id, field, operator: 'LIKE', values: [`%${text}%`] }] : [];
    }
    if (type === 'dateRange') {
        const out = [];
        const from = dateToSql(value?.[0], false);
        const to = dateToSql(value?.[1], true);
        if (from) out.push({ id, field, operator: '>=', values: [from] });
        if (to) out.push({ id, field, operator: '<=', values: [to] });
        return out;
    }
    if (type === 'range') {
        const out = [];
        if (filled(value?.[0])) out.push({ id, field, operator: '>=', values: [value[0]] });
        if (filled(value?.[1])) out.push({ id, field, operator: '<=', values: [value[1]] });
        return out;
    }
    return [];
}

export function buildFilterClauses(states = []) {
    return (states || []).flatMap(filterClausesForState);
}

/**
 * 计算某个图表真正应接收的筛选条件：
 * - targetWidgetIds 非空时只作用于指定控件；
 * - 数据源不同不作用，避免把 A 源字段拼进 B 源 SQL；
 * - “全部图表”范围内，若源表不同且图表维度不含该字段，则跳过，避免无关表报错。
 */
export function filtersForWidget(clauses = [], states = [], widget) {
    if (!widget) return [];
    const stateById = new Map((states || []).map((state) => [state.id, state]));
    return (clauses || []).filter((clause) => {
        const state = stateById.get(clause.id);
        if (!state) return false;
        if (state.targetWidgetIds.length && !state.targetWidgetIds.includes(widget.id)) return false;
        if (state.dataSourceId && widget.dataSourceId && String(state.dataSourceId) !== String(widget.dataSourceId)) {
            return false;
        }
        if (
            !state.targetWidgetIds.length &&
            state.tableName &&
            widget.tableName &&
            state.tableName !== widget.tableName &&
            !(widget.dimensions || []).includes(state.field)
        ) {
            return false;
        }
        return true;
    });
}

export function clauseFromCrossFilter(filter) {
    if (!filter || !filter.field || filter.value === undefined || filter.value === null) return null;
    return { field: filter.field, values: [filter.value] };
}

function sameValue(left, right) {
    if (left === null || left === undefined) return right === null || right === undefined;
    return String(left) === String(right);
}

function compareValues(left, right) {
    const a = Number(left);
    const b = Number(right);
    if (left !== '' && right !== '' && Number.isFinite(a) && Number.isFinite(b)) return a - b;
    return String(left).localeCompare(String(right));
}

/** 单行是否满足某个筛选条件；行里没有该字段时视为已由后端过滤，不丢弃。 */
export function clauseMatchesRow(row, clause) {
    if (!row || typeof row !== 'object' || !clause?.field) return true;
    if (!Object.prototype.hasOwnProperty.call(row, clause.field)) return true;
    const values = Array.isArray(clause.values) ? clause.values : [];
    if (!values.length) return true;
    const value = row[clause.field];
    const operator = String(clause.operator || '=').toUpperCase();
    if (operator === 'LIKE' || operator === 'NOT LIKE') {
        const needle = String(values[0] ?? '').replaceAll('%', '').toLowerCase();
        const hit = String(value ?? '').toLowerCase().includes(needle);
        return operator === 'LIKE' ? hit : !hit;
    }
    if (operator === 'IS NULL') return value === null || value === undefined;
    if (operator === 'IS NOT NULL') return value !== null && value !== undefined;
    if (operator === '!=' || operator === '<>' || operator === 'NOT IN') {
        return !values.some((item) => sameValue(item, value));
    }
    if (operator === '>=' || operator === '<=' || operator === '>' || operator === '<') {
        if (value === null || value === undefined) return false;
        const diff = compareValues(value, values[0]);
        if (operator === '>=') return diff >= 0;
        if (operator === '<=') return diff <= 0;
        if (operator === '>') return diff > 0;
        return diff < 0;
    }
    return values.some((item) => sameValue(item, value));
}

export function applyClientFilters(rows, clauses = []) {
    if (!Array.isArray(rows) || !rows.length) return [];
    if (!rows[0] || typeof rows[0] !== 'object') return rows;
    return rows.filter((row) => (clauses || []).every((clause) => clauseMatchesRow(row, clause)));
}

/**
 * 从 URL/旧分享链接恢复筛选状态。
 * 旧格式是扁平的 [{field, values}]，这里按字段回填到对应的筛选器控件。
 */
export function applyClausesToStates(states = [], clauses = []) {
    const byField = new Map();
    (clauses || []).forEach((clause) => {
        if (!clause || !clause.field) return;
        if (!byField.has(clause.field)) byField.set(clause.field, []);
        byField.get(clause.field).push(clause);
    });
    return (states || []).map((state) => {
        const matched = byField.get(state.field);
        if (!matched || !matched.length) return state;
        const next = { ...state, value: state.value };
        if (state.filterType === 'multi') {
            const values = matched
                .filter((c) => !c.operator || String(c.operator).toUpperCase() === '=' || String(c.operator).toUpperCase() === 'IN')
                .flatMap((c) => (Array.isArray(c.values) ? c.values : c.value !== undefined ? [c.value] : []));
            if (values.length) next.value = values;
        } else if (state.filterType === 'single') {
            const first = matched.find((c) => Array.isArray(c.values) && c.values.length);
            if (first) next.value = first.values[0];
        } else if (state.filterType === 'search') {
            const like = matched.find((c) => String(c.operator || '').toUpperCase() === 'LIKE');
            if (like && Array.isArray(like.values) && like.values.length) {
                next.value = String(like.values[0]).replaceAll('%', '');
            }
        } else if (state.filterType === 'dateRange' || state.filterType === 'range') {
            const lower = matched.find((c) => String(c.operator || '') === '>=');
            const upper = matched.find((c) => String(c.operator || '') === '<=');
            const current = Array.isArray(state.value) ? [...state.value] : [null, null];
            if (lower && Array.isArray(lower.values) && lower.values.length) {
                current[0] = state.filterType === 'dateRange' ? toDateObject(lower.values[0]) : lower.values[0];
            }
            if (upper && Array.isArray(upper.values) && upper.values.length) {
                current[1] = state.filterType === 'dateRange' ? toDateObject(upper.values[0]) : upper.values[0];
            }
            next.value = current;
        }
        return next;
    });
}

/** 编辑器里用逗号分隔文本编辑默认值。 */
export function defaultFilterText(widget) {
    const value = widget?.filterDefault;
    if (Array.isArray(value)) {
        return value
            .map((item) => {
                if (item instanceof Date) {
                    return `${item.getFullYear()}-${pad(item.getMonth() + 1)}-${pad(item.getDate())}`;
                }
                return item ?? '';
            })
            .filter((item) => item !== '')
            .join(', ');
    }
    return value === null || value === undefined ? '' : String(value);
}

export function parseFilterDefaultText(widget, text) {
    const raw = String(text ?? '').trim();
    const type = widget?.filterType || 'multi';
    if (type === 'multi') {
        return raw ? raw.split(',').map((item) => item.trim()).filter(Boolean) : [];
    }
    if (type === 'dateRange') {
        return raw ? raw.split(',').map((item) => item.trim()).filter(Boolean).slice(0, 2) : [];
    }
    if (type === 'range') {
        if (!raw) return [];
        return raw
            .split(',')
            .map((item) => item.trim())
            .filter(Boolean)
            .slice(0, 2)
            .map((item) => (Number.isFinite(Number(item)) ? Number(item) : item));
    }
    return raw;
}

/** 从已返回的行里提取去重候选值，作为后端候选值接口的兜底。 */
export function distinctValuesFromRows(rows, field) {
    const seen = new Map();
    (rows || []).forEach((row) => {
        if (!row || typeof row !== 'object' || !field) return;
        const value = row[field];
        if (value === null || value === undefined || value === '') return;
        const key = String(value);
        if (!seen.has(key)) seen.set(key, value);
    });
    return [...seen.values()].sort((a, b) => String(a).localeCompare(String(b), undefined, { numeric: true }));
}

export function mergeOptions(...groups) {
    const seen = new Map();
    groups.flat().forEach((value) => {
        if (value === null || value === undefined || value === '') return;
        const key = String(value);
        if (!seen.has(key)) seen.set(key, value);
    });
    return [...seen.values()].sort((a, b) => String(a).localeCompare(String(b), undefined, { numeric: true }));
}

/**
 * 全局时间范围（看板级，对齐 Superset 原生时间筛选器）：
 * layoutJson 顶层配置 {enabled, timeColumn, timeStart, timeEnd}，
 * 运行时对"未自带时间列配置"的图表统一注入 >=/<= 条件。
 */
export function globalTimeActive(gt) {
    return !!(gt?.enabled && gt?.timeColumn && (gt?.timeStart || gt?.timeEnd));
}

/** 全局时间范围 → 后端 ChartFilter 条件列表；timeColumn 缺失或未启用时不生成。 */
export function timeRangeClauses(gt, rangeOverride) {
    if (!globalTimeActive(gt)) return [];
    const range = rangeOverride && (rangeOverride[0] || rangeOverride[1]) ? rangeOverride : [gt.timeStart, gt.timeEnd];
    const out = [];
    const from = dateToSql(range?.[0], false);
    const to = dateToSql(range?.[1], true);
    if (from) out.push({ field: gt.timeColumn, operator: '>=', values: [from] });
    if (to) out.push({ field: gt.timeColumn, operator: '<=', values: [to] });
    return out;
}

/** URL ?time=["2026-01-01","2026-01-31"] → 覆盖值（非法输入返回 null）。 */
export function parseTimeOverride(raw) {
    try {
        const arr = JSON.parse(raw);
        if (!Array.isArray(arr) || !(arr[0] || arr[1])) return null;
        return [toDateObject(arr[0]), toDateObject(arr[1])];
    } catch (e) {
        return null;
    }
}
