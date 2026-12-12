import request from './request';

export function list() {
    return request.get('/charts');
}

export function create(data) {
    return request.post('/charts', data);
}

export function getById(id) {
    return request.get(`/charts/${id}`);
}

export function update(id, data) {
    return request.put(`/charts/${id}`, data);
}

export function deleteChart(id) {
    return request.delete(`/charts/${id}`);
}

export function getData(id, body) {
    return request.post(`/charts/${id}/data`, body);
}

export function getFilterValues(body) {
    return request.post('/charts/filter-values', body);
}

export function getTypes() {
    return request.get('/charts/types');
}
