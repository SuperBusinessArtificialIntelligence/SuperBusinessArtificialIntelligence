import request from './request';

export function getClusterNodes() {
    return request.get('/monitor/cluster');
}
