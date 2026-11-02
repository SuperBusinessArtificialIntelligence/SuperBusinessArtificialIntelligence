import request from './request';

export function getConfigs() {
    return request.get('/system/configs');
}

export function getConfig(key) {
    return request.get(`/system/configs/${key}`);
}

export function updateConfig(key, value) {
    return request.put(`/system/configs/${key}`, { value });
}

export function getTenants() {
    return request.get('/system/tenants');
}

export function createTenant(data) {
    return request.post('/system/tenants', data);
}

export function testEmail(config) {
    return request.post('/system/configs/test-email', config);
}

export function uploadLogo(file) {
    const formData = new FormData();
    formData.append('file', file);
    return request.post('/system/configs/logo', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    });
}

export function getVersion() {
    return request.get('/system/version');
}

export function getUsage() {
    return request.get('/system/usage');
}
