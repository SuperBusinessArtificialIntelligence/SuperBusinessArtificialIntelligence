import request from './request';

export function generateToken(data) {
    return request.post('/embed/token', data);
}

export function validateToken(token) {
    return request.post('/embed/validate', { token });
}

export function list() {
    return request.get('/embed/apps');
}

export function create(data) {
    return request.post('/embed/apps', data);
}

export function update(id, data) {
    return request.put(`/embed/apps/${id}`, data);
}

export function remove(id) {
    return request.delete(`/embed/apps/${id}`);
}

export function generateCode(id, options) {
    return request.post(`/embed/apps/${id}/code`, options || {});
}

export function getSdkSnippet() {
    return request.get('/embed/sdk-snippet');
}
