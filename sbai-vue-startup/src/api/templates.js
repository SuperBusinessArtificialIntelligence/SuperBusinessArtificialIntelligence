import request from './request';

export function listTemplates() {
    return request.get('/templates');
}

export function getTemplate(id) {
    return request.get(`/templates/${id}`);
}

export function applyTemplate(id, data) {
    return request.post(`/templates/${id}/apply`, data);
}
