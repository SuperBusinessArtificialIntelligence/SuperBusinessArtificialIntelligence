import request from './request';

export function getMe() {
    return request.get('/users/me');
}

export function list(page, size) {
    return request.get('/users', { params: { page, size } });
}

export function getRoles() {
    return request.get('/users/roles');
}

export function getPermissions() {
    return request.get('/users/permissions');
}

export function createRole(data) {
    return request.post('/users/roles', data);
}

export function deleteRole(id) {
    return request.delete(`/users/roles/${id}`);
}

export function updateRolePermissions(id, permissions) {
    return request.put(`/users/roles/${id}/permissions`, permissions);
}

export function createUser(data) {
    return request.post('/users', data);
}

export function updateUser(id, data) {
    return request.put(`/users/${id}`, data);
}

export function importUsers(data) {
    return request.post('/users/import', data);
}
