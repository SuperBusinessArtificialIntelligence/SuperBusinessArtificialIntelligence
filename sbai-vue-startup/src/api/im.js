import request from './request';

export function getImConfig() {
    return request.get('/integration/im/config');
}

export function saveImConfig(data) {
    return request.post('/integration/im/config', data);
}

export function testWebhook(data) {
    return request.post('/integration/im/test', data);
}
