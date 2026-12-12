import request from './request';

export function list() {
    return request.get('/metrics');
}

export function create(data) {
    return request.post('/metrics', data);
}

export function getById(id) {
    return request.get(`/metrics/${id}`);
}

export function update(id, data) {
    return request.put(`/metrics/${id}`, data);
}

export function deleteMetric(id) {
    return request.delete(`/metrics/${id}`);
}

export function calculate(id) {
    return request.post(`/metrics/${id}/calculate`);
}

export function getValues(id, periodType, start, end) {
    return request.get(`/metrics/${id}/values`, { params: { periodType, start, end } });
}

export function listAlerts() {
    return request.get('/metrics/alerts');
}

export function createAlert(data) {
    return request.post('/metrics/alerts', data);
}

export function updateAlert(id, data) {
    return request.put(`/metrics/alerts/${id}`, data);
}

export function deleteAlert(id) {
    return request.delete(`/metrics/alerts/${id}`);
}

export function evaluateAlert(id) {
    return request.post(`/metrics/alerts/${id}/evaluate`);
}

export function getAlertLogs(id) {
    return request.get(`/metrics/alerts/${id}/logs`);
}
