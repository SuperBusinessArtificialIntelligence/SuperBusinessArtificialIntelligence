import request from './request';

export function list() {
    return request.get('/notifications');
}

export function countUnread() {
    return request.get('/notifications/unread/count');
}

export function markRead(id) {
    return request.put(`/notifications/${id}/read`);
}

export function markAllRead() {
    return request.put('/notifications/read-all');
}

export function deleteNotif(id) {
    return request.delete(`/notifications/${id}`);
}
