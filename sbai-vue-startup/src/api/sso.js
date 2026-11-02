import request from './request';

export function getSsoStatus() {
    return request.get('/auth/sso/status');
}

export function testLdap(data) {
    return request.post('/auth/sso/ldap/test', data || {});
}

export function ldapLogin(username, password) {
    return request.post('/auth/sso/ldap/login', { username, password });
}

export function getOauthorizeUrl(state) {
    return request.get('/auth/sso/oauth/authorize', { params: { state } });
}

export function oauthCallback(code, state) {
    return request.post('/auth/sso/oauth/callback', { code, state });
}

export function testOauth() {
    return request.post('/auth/sso/oauth/test', {});
}

export function testSaml() {
    return request.post('/auth/sso/saml/test', {});
}

export function getSamlMetadataUrl() {
    return request.getUri({ url: '/auth/sso/saml/metadata' });
}
