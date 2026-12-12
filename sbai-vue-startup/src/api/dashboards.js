import request from './request';

export function list(search) {
    return request.get('/dashboards', { params: { search } });
}

export function create(data) {
    return request.post('/dashboards', data);
}

export function getById(id) {
    return request.get(`/dashboards/${id}`);
}

export function update(id, data) {
    return request.put(`/dashboards/${id}`, data);
}

export function deleteDash(id) {
    return request.delete(`/dashboards/${id}`);
}

export function publish(id) {
    return request.post(`/dashboards/${id}/publish`);
}

export function clone(id) {
    return request.post(`/dashboards/${id}/clone`);
}

export function recordView(id) {
    return request.post(`/dashboards/${id}/view`);
}

export function getDashboardStats(id) {
    return request.get(`/dashboards/${id}/stats`);
}

// ==================== 看板迁移包（导出/导入） ====================

export function exportBundle(id) {
    return request.get(`/dashboards/${id}/export`);
}

export function importBundle(bundle, nameSuffix) {
    return request.post('/dashboards/import', { bundle, nameSuffix });
}

// ==================== 缩略图（sbai-shot sidecar，未启用时后端 422） ====================

export function generateThumbnail(id) {
    return request.post(`/dashboards/${id}/thumbnail`);
}

// ==================== 看板访问规则（ACL，仅管理员） ====================

export function listAcl(id) {
    return request.get(`/dashboards/${id}/acl`);
}

export function addAcl(id, rule) {
    return request.post(`/dashboards/${id}/acl`, rule);
}

export function deleteAcl(id, aclId) {
    return request.delete(`/dashboards/${id}/acl/${aclId}`);
}
