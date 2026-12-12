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

export function listQualityRules() {
    return request.get('/governance/quality/rules');
}

export function createQualityRule(data) {
    return request.post('/governance/quality/rules', data);
}

export function executeQualityRule(id) {
    return request.post(`/governance/quality/rules/${id}/execute`);
}

export function listMaskingRules() {
    return request.get('/governance/masking');
}

export function createMaskingRule(data) {
    return request.post('/governance/masking', data);
}

export function updateMaskingRule(id, data) {
    return request.put(`/governance/masking/${id}`, data);
}

export function deleteMaskingRule(id) {
    return request.delete(`/governance/masking/${id}`);
}

export function getQualityScorecard(sourceType = 'table') {
    return request.get('/governance/quality/scorecard', { params: { sourceType } });
}

export function getQualityTrend(sourceType, sourceId, days = 30) {
    return request.get('/governance/quality/trend', { params: { sourceType, sourceId, days } });
}

export function getQualityAlerts() {
    return request.get('/governance/quality/alerts');
}

export function listColumnPermissions() {
    return request.get('/governance/column-permissions');
}

export function getColumnPermission(id) {
    return request.get(`/governance/column-permissions/${id}`);
}

export function createColumnPermission(data) {
    return request.post('/governance/column-permissions', data);
}

export function updateColumnPermission(id, data) {
    return request.put(`/governance/column-permissions/${id}`, data);
}

export function deleteColumnPermission(id) {
    return request.delete(`/governance/column-permissions/${id}`);
}

export function listRowLevelRules() {
    return request.get('/governance/row-level');
}

export function getRowLevelRule(id) {
    return request.get(`/governance/row-level/${id}`);
}

export function createRowLevelRule(data) {
    return request.post('/governance/row-level', data);
}

export function updateRowLevelRule(id, data) {
    return request.put(`/governance/row-level/${id}`, data);
}

export function deleteRowLevelRule(id) {
    return request.delete(`/governance/row-level/${id}`);
}
