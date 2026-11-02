import request from './request';

export function login(username, password) {
    return request.post('/auth/login', { username, password });
}

export function register(data) {
    return request.post('/auth/register', data);
}

export function refreshToken(refreshToken) {
    return request.post('/auth/refresh', { refreshToken });
}

export function logout() {
    return request.post('/auth/logout');
}
