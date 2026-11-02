import request from './request';

export function listPipelines() {
    return request.get('/etl/pipelines');
}

export function createPipeline(data) {
    return request.post('/etl/pipelines', data);
}

export function getPipeline(id) {
    return request.get(`/etl/pipelines/${id}`);
}

export function updatePipeline(id, data) {
    return request.put(`/etl/pipelines/${id}`, data);
}

export function deletePipeline(id) {
    return request.delete(`/etl/pipelines/${id}`);
}

export function runPipeline(id) {
    return request.post(`/etl/pipelines/${id}/run`);
}

export function getRuns(id) {
    return request.get(`/etl/pipelines/${id}/runs`);
}
