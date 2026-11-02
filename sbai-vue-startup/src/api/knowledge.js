import request from './request';

export function uploadDocument(file) {
    const formData = new FormData();
    formData.append('file', file);
    return request.post('/knowledge/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    });
}

export function listDocuments() {
    return request.get('/knowledge/documents');
}

export function deleteDocument(id) {
    return request.delete(`/knowledge/documents/${id}`);
}

export function reindexDocument(id) {
    return request.post(`/knowledge/documents/${id}/reindex`);
}

export function searchKnowledge(query) {
    return request.get('/knowledge/search', { params: { q: query } });
}

export function getSettings() {
    return request.get('/knowledge/settings');
}

export function saveSettings(data) {
    return request.put('/knowledge/settings', data);
}
