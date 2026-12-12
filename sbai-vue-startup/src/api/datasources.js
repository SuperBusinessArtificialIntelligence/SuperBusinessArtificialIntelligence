import request from './request';

export function list() {
    return request.get('/datasources');
}

export function create(data) {
    return request.post('/datasources', data);
}

export function getById(id) {
    return request.get(`/datasources/${id}`);
}

export function update(id, data) {
    return request.put(`/datasources/${id}`, data);
}

export function deleteDs(id) {
    return request.delete(`/datasources/${id}`);
}

export function testConnection(id) {
    return request.post(`/datasources/${id}/test`);
}

export function getSchemas(id) {
    return request.get(`/datasources/${id}/schemas`);
}

export function getTables(id, schema) {
    return request.get(`/datasources/${id}/tables`, { params: { schema } });
}

export function getColumns(id, schema, table) {
    return request.get(`/datasources/${id}/columns`, { params: { schema, table } });
}

export function executeQuery(id, sql) {
    return request.post(`/datasources/${id}/query`, { sql });
}

export function getTypes() {
    return request.get('/datasources/types');
}

// ==================== 数据源访问规则（ACL，仅管理员） ====================

export function listAcl(id) {
    return request.get(`/datasources/${id}/acl`);
}

export function addAcl(id, rule) {
    return request.post(`/datasources/${id}/acl`, rule);
}

export function deleteAcl(id, aclId) {
    return request.delete(`/datasources/${id}/acl/${aclId}`);
}
