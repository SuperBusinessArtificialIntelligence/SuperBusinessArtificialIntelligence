// 数据源元数据工具：统一处理后端 QueryResult{columns, rows[][]} 与系统 Schema 过滤
import { t } from '@/i18n';

// 系统/内部 Schema，浏览元数据时应跳过
export const SYSTEM_SCHEMAS = ['information_schema', 'mysql', 'performance_schema', 'sys', 'pg_catalog', 'pg_toast'];

/**
 * 把后端 QueryResult（rows 为二维数组）解包为对象数组；兼容已解包/字符串数组的情况
 */
export function qrows(res) {
    const d = res && (res.data !== undefined ? res.data : res);
    if (!d) return [];
    if (Array.isArray(d)) return d;
    if (Array.isArray(d.rows)) {
        // MySQL information_schema 的 JDBC 列标签可能全大写（COLUMN_NAME），统一转小写
        const cols = (d.columns || []).map((c) => String(typeof c === 'string' ? c : c.name || c.label || '').toLowerCase());
        return d.rows.map((r) => (Array.isArray(r) ? Object.fromEntries(cols.map((c, i) => [c, r[i]])) : r));
    }
    return [];
}

/**
 * 从 Schema 行列表中选择默认浏览的 Schema：优先配置的库名，其次第一个非系统 Schema
 */
export function pickSchema(rows, config = {}) {
    const names = rows
        .map((r) => (typeof r === 'string' ? r : r.schema_name || r.name || r.schema || ''))
        .filter(Boolean)
        .map(String);
    if (!names.length) return '';
    const db = config.database || config.catalog || '';
    if (db && names.includes(db)) return db;
    return names.find((n) => !SYSTEM_SCHEMAS.includes(n.toLowerCase())) || names[0];
}

/**
 * information_schema.columns 行 → 前端列描述对象
 */
export function mapColumn(c) {
    return {
        name: c.column_name || c.name || '',
        type: c.data_type || c.type || '',
        nullable: String(c.is_nullable ?? 'YES').toUpperCase() === 'YES',
        key: c.column_key || c.key || '',
        default: c.column_default ?? c.default ?? '',
        comment: c.column_comment || c.comment || ''
    };
}

/**
 * 表行（information_schema.tables）→ 前端表描述对象
 */
export function mapTable(row) {
    if (typeof row === 'string') return { name: row, rows: 0, size: '-', engine: '-', columns: 0, indexes: 0 };
    return {
        name: row.table_name || row.tableName || row.name || '',
        rows: row.table_rows ?? row.rows ?? 0,
        size: row.data_length ? formatSize(row.data_length) : row.tableSize || row.size || '-',
        engine: row.engine || '-',
        columns: row.columnCount || 0,
        indexes: row.indexCount || 0
    };
}

/**
 * QueryResult → 数据预览（对象行 + 列头）
 */
export function toPreview(res) {
    const d = (res && res.data) || {};
    const cols = d.columns || [];
    const rows = d.rows || [];
    return {
        columns: cols.map((c) => ({ field: String(c.name).toLowerCase(), header: c.label || c.name })),
        rows: rows.map((r) => (Array.isArray(r) ? Object.fromEntries(cols.map((c, i) => [String(c.name).toLowerCase(), r[i]])) : r))
    };
}

export function formatSize(bytes) {
    const n = Number(bytes);
    if (!Number.isFinite(n) || n <= 0) return '-';
    const units = ['B', 'KB', 'MB', 'GB', 'TB'];
    let v = n;
    let i = 0;
    while (v >= 1024 && i < units.length - 1) {
        v /= 1024;
        i++;
    }
    return `${v.toFixed(1)} ${units[i]}`;
}

export function metaErrorMessage(e) {
    return (e && (e.response?.data?.message || e.message)) || t('ds.connTestFailMsg');
}
