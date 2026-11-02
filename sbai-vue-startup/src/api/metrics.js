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
