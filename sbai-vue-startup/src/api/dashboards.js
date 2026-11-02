import request from './request';

export function list(search) {
    return request.get('/dashboards', { params: { search } });
}

export function create(data) {
    return request.post('/dashboards', data);
}

export function getById(id) {
    return request.get(`/dashboards/${id}`);
}

export function update(id, data) {
    return request.put(`/dashboards/${id}`, data);
}

export function deleteDash(id) {
    return request.delete(`/dashboards/${id}`);
}

export function publish(id) {
    return request.post(`/dashboards/${id}/publish`);
}

export function clone(id) {
    return request.post(`/dashboards/${id}/clone`);
}

export function recordView(id) {
    return request.post(`/dashboards/${id}/view`);
}

export function getDashboardStats(id) {
    return request.get(`/dashboards/${id}/stats`);
}
