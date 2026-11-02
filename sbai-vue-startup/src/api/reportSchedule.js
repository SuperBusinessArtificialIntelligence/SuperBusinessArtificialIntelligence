import request from './request';

export function getSchedule(id) {
    return request.get(`/reports/${id}/schedule`);
}

export function updateSchedule(id, cron, enabled) {
    return request.put(`/reports/${id}/schedule`, { cron, enabled });
}

export function listSubscriptions(id) {
    return request.get(`/reports/${id}/subscriptions`);
}

export function subscribe(id, channel) {
    return request.post(`/reports/${id}/subscribe`, { channel: channel || 'IN_APP' });
}

export function unsubscribe(id) {
    return request.post(`/reports/${id}/unsubscribe`, {});
}
