import request from './request';

export function listMetadata() {
    return request.get('/governance/metadata');
}

export function getMetadataDetail(id) {
    return request.get(`/governance/metadata/${id}`);
}

export function searchMetadata(q) {
    return request.get('/governance/metadata/search', { params: { q } });
}

export function syncMetadata(datasourceId) {
    return request.post(`/governance/metadata/sync/${datasourceId}`);
}

export function getLineage(tableId) {
    return request.get(`/governance/lineage/${tableId}`);
}

export function getOverviewStats() {
    return request.get('/data-map/overview/stats');
}

export function getGrowthTrend() {
    return request.get('/data-map/overview/growth');
}

export function listFlows() {
    return request.get('/data-map/flows');
}

export function createFlow(data) {
    return request.post('/data-map/flows', data);
}

export function getFlowById(id) {
    return request.get(`/data-map/flows/${id}`);
}

export function deleteFlow(id) {
    return request.delete(`/data-map/flows/${id}`);
}
