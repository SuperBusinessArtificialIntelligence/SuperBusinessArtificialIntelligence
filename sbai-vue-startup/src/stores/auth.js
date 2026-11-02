import { defineStore } from 'pinia';
import { login as loginApi, logout as logoutApi } from '@/api/auth';

export const useAuthStore = defineStore('auth', {
    state: () => ({
        token: localStorage.getItem('token') || null,
        refreshToken: localStorage.getItem('refreshToken') || null,
        user: JSON.parse(localStorage.getItem('user') || 'null'),
        roles: [],
        permissions: []
    }),
    getters: {
        isAuthenticated: (state) => !!state.token,
        isAdmin: (state) => state.roles?.includes('ROLE_ADMIN')
    },
    actions: {
        async login(credentials) {
            const res = await loginApi(credentials.username, credentials.password);
            this.token = res.data.token;
            this.refreshToken = res.data.refreshToken;
            this.user = { id: res.data.userId, username: res.data.username, displayName: res.data.displayName };
            this.roles = res.data.roles;
            this.permissions = res.data.permissions;
            localStorage.setItem('token', res.data.token);
            localStorage.setItem('refreshToken', res.data.refreshToken);
            localStorage.setItem('user', JSON.stringify(this.user));
        },
        async logout() {
            try {
                await logoutApi();
            } catch (e) {
                /* 忽略：本机无存储时走内存兜底 */
            }
            this.token = null;
            this.refreshToken = null;
            this.user = null;
            this.roles = [];
            this.permissions = [];
            localStorage.removeItem('token');
            localStorage.removeItem('refreshToken');
            localStorage.removeItem('user');
        }
    }
});
