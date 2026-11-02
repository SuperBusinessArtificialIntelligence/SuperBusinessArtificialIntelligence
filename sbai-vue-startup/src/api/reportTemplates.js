import request from './request';

export function list(params) {
    return request.get('/report-templates', { params });
}

export function create(data) {
    return request.post('/report-templates', data);
}

export function deleteTemplate(id) {
    return request.delete(`/report-templates/${id}`);
}
