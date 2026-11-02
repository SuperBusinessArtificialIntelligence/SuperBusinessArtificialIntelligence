import request from './request';

export function list(params) {
    return request.get('/monitor/audit-logs', { params });
}

export function getStats() {
    return request.get('/monitor/audit-logs/stats');
}

export function getHealth() {
    return request.get('/monitor/health');
}

export function exportLogs(params) {
    return request.get('/monitor/audit-logs/export', { params, responseType: 'blob' });
}
