import { describe, it, expect, vi, beforeEach } from 'vitest';
import request from '@/api/request';
import { login, register, refreshToken, logout } from '@/api/auth';

vi.mock('@/api/request', () => ({
    default: {
        post: vi.fn(),
        get: vi.fn()
    }
}));

describe('auth API', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it('login POST /auth/login', () => {
        request.post.mockResolvedValue({ data: { token: 't' } });
        login('demo', 'pwd');
        expect(request.post).toHaveBeenCalledWith('/auth/login', { username: 'demo', password: 'pwd' });
    });

    it('register POST /auth/register 携带完整表单', () => {
        const form = { username: 'u', password: 'p', email: 'a@b.c' };
        register(form);
        expect(request.post).toHaveBeenCalledWith('/auth/register', form);
    });

    it('refreshToken POST /auth/refresh', () => {
        refreshToken('r1');
        expect(request.post).toHaveBeenCalledWith('/auth/refresh', { refreshToken: 'r1' });
    });

    it('logout POST /auth/logout', () => {
        logout();
        expect(request.post).toHaveBeenCalledWith('/auth/logout');
    });
});
