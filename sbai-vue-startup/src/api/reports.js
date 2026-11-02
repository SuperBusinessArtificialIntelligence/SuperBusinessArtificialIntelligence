import request from './request';

export function list() {
    return request.get('/reports');
}

export function create(data) {
    return request.post('/reports', data);
}

export function getById(id) {
    return request.get(`/reports/${id}`);
}

export function update(id, data) {
    return request.put(`/reports/${id}`, data);
}

export function deleteReport(id) {
    return request.delete(`/reports/${id}`);
}

export function generate(id) {
    return request.post(`/reports/${id}/generate`);
}

export function exportReport(id, format) {
    return request.get(`/reports/${id}/export`, { params: { format }, responseType: 'blob' });
}

export function getSchedule(id) {
    return request.get(`/reports/${id}/schedule`);
}

export function updateSchedule(id, cron, enabled) {
    return request.put(`/reports/${id}/schedule`, { cron, enabled });
}
