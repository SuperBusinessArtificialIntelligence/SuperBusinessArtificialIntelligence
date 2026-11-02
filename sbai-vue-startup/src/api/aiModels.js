import request from './request';

export function listModels() {
    return request.get('/ai/models');
}

export function getModel(id) {
    return request.get(`/ai/models/${id}`);
}

export function createModel(data) {
    return request.post('/ai/models', data);
}

export function updateModel(id, data) {
    return request.put(`/ai/models/${id}`, data);
}

export function deleteModel(id) {
    return request.delete(`/ai/models/${id}`);
}
