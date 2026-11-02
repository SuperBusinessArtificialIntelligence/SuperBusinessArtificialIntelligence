import { describe, it, expect, vi, beforeEach } from 'vitest';
import { setActivePinia, createPinia } from 'pinia';
import { useAuthStore } from '@/stores/auth';
import { login, logout } from '@/api/auth';

vi.mock('@/api/auth', () => ({
    login: vi.fn(),
    logout: vi.fn()
}));

const loginResponse = {
    data: {
        token: 'jwt-abc',
        refreshToken: 'refresh-abc',
        userId: 7,
        username: 'demo',
        displayName: '演示用户',
        roles: ['ROLE_ADMIN'],
        permissions: ['datasource:read']
    }
};

describe('useAuthStore', () => {
    beforeEach(() => {
        localStorage.clear();
        setActivePinia(createPinia());
    });

    it('初始状态未认证', () => {
        const store = useAuthStore();
        expect(store.token).toBeNull();
        expect(store.isAuthenticated).toBe(false);
        expect(store.isAdmin).toBe(false);
    });

    it('登录成功后写入状态与 localStorage', async () => {
        login.mockResolvedValue(loginResponse);
        const store = useAuthStore();

        await store.login({ username: 'demo', password: 'demo123456' });

        expect(login).toHaveBeenCalledWith('demo', 'demo123456');
        expect(store.token).toBe('jwt-abc');
        expect(store.refreshToken).toBe('refresh-abc');
        expect(store.user).toEqual({ id: 7, username: 'demo', displayName: '演示用户' });
        expect(store.roles).toEqual(['ROLE_ADMIN']);
        expect(store.isAuthenticated).toBe(true);
        expect(store.isAdmin).toBe(true);
        expect(localStorage.getItem('token')).toBe('jwt-abc');
        expect(JSON.parse(localStorage.getItem('user'))).toEqual({ id: 7, username: 'demo', displayName: '演示用户' });
    });

    it('登录失败时状态保持不变', async () => {
        login.mockRejectedValue(new Error('401'));
        const store = useAuthStore();

        await expect(store.login({ username: 'x', password: 'y' })).rejects.toThrow('401');
        expect(store.token).toBeNull();
        expect(localStorage.getItem('token')).toBeNull();
    });

    it('登出清空状态与 localStorage', async () => {
        login.mockResolvedValue(loginResponse);
        logout.mockResolvedValue({});
        const store = useAuthStore();
        await store.login({ username: 'demo', password: 'demo123456' });

        await store.logout();

        expect(store.token).toBeNull();
        expect(store.user).toBeNull();
        expect(store.roles).toEqual([]);
        expect(store.isAuthenticated).toBe(false);
        expect(localStorage.getItem('token')).toBeNull();
        expect(localStorage.getItem('refreshToken')).toBeNull();
        expect(localStorage.getItem('user')).toBeNull();
    });

    it('登出接口异常时仍清理本地会话', async () => {
        login.mockResolvedValue(loginResponse);
        logout.mockRejectedValue(new Error('network'));
        const store = useAuthStore();
        await store.login({ username: 'demo', password: 'demo123456' });

        await store.logout();

        expect(store.token).toBeNull();
        expect(localStorage.getItem('token')).toBeNull();
    });

    it('刷新页面后从 localStorage 恢复会话', () => {
        localStorage.setItem('token', 'stored-token');
        localStorage.setItem('user', JSON.stringify({ id: 1, username: 'u' }));
        setActivePinia(createPinia());

        const store = useAuthStore();
        expect(store.token).toBe('stored-token');
        expect(store.isAuthenticated).toBe(true);
        expect(store.user.username).toBe('u');
    });
});
