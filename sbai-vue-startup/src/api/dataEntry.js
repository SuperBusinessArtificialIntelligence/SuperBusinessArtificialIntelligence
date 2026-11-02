import request from './request';

export function listForms() {
    return request.get('/data-entry/forms');
}

export function createForm(data) {
    return request.post('/data-entry/forms', data);
}

export function getForm(id) {
    return request.get(`/data-entry/forms/${id}`);
}

export function deleteForm(id) {
    return request.delete(`/data-entry/forms/${id}`);
}

export function submitRecord(data) {
    return request.post('/data-entry/records', data);
}

export function getRecords(formId) {
    return request.get(`/data-entry/records/${formId}`);
}
