import request from './request';

// SQL Lab 服务端化：查询历史（服务端、可检索）与保存查询（同名覆盖）

export function fetchHistory(params) {
    return request.get('/sqllab/history', { params });
}

export function recordHistory(payload) {
    return request.post('/sqllab/history', payload);
}

export function fetchSaved() {
    return request.get('/sqllab/saved');
}

export function saveQuery(payload) {
    return request.post('/sqllab/saved', payload);
}

export function deleteSavedQuery(id) {
    return request.delete(`/sqllab/saved/${id}`);
}

