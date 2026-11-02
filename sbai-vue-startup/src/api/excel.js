import request from './request';

export function importExcel(formData) {
    return request.post('/excel/import', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    });
}

export function listImports() {
    return request.get('/excel/imports');
}

export function exportQueryResult(data) {
    return request.post('/excel/export', data, {
        responseType: 'blob'
    });
}

export function fusionQuery(data) {
    return request.post('/excel/fusion', data);
}

export function getSheetNames(importId) {
    return request.get(`/excel/sheets/${importId}`);
}
