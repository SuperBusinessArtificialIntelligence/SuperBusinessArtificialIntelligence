import request from './request';

export function list(params) {
    return request.get('/monitor/audit-logs', { params });
}

export function getStats() {
    return request.get('/monitor/audit-logs/stats');
}

// 首页业务统计（AI 对话数 / 报表数 / 近 7 天趋势）
export function getMonitorStats() {
    return request.get('/monitor/stats');
}

export function getHealth() {
    return request.get('/monitor/health');
}

export function exportLogs(params) {
    return request.get('/monitor/audit-logs/export', { params, responseType: 'blob' });
}
