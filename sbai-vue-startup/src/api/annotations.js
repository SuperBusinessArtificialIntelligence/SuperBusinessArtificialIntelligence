import request from './request';

export function list(params) {
    return request.get('/annotations', { params });
}

export function create(data) {
    return request.post('/annotations', data);
}

export function update(id, data) {
    return request.put(`/annotations/${id}`, data);
}

export function remove(id) {
    return request.delete(`/annotations/${id}`);
}
