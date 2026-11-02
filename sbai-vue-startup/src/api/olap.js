import request from './request';

export function createCube(data) {
    return request.post('/olap/cubes', data);
}

export function listCubes() {
    return request.get('/olap/cubes');
}

export function getCube(id) {
    return request.get(`/olap/cubes/${id}`);
}

export function updateCube(id, data) {
    return request.put(`/olap/${id}`, data);
}

export function deleteCube(id) {
    return request.delete(`/olap/${id}`);
}

export function query(data) {
    return request.post('/olap/query', data);
}

export function listAnalyses() {
    return request.get('/olap/analyses');
}

export function getAnalysis(id) {
    return request.get(`/olap/analyses/${id}`);
}

export function createAnalysis(data) {
    return request.post('/olap/analyses', data);
}

export function updateAnalysis(id, data) {
    return request.put(`/olap/analyses/${id}`, data);
}

export function deleteAnalysis(id) {
    return request.delete(`/olap/analyses/${id}`);
}
