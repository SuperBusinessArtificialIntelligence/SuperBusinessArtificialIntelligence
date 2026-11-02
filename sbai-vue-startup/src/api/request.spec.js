import { describe, it, expect, vi, beforeEach } from 'vitest';

const mockInstance = {
    interceptors: {
        request: { use: vi.fn() },
        response: { use: vi.fn() }
    },
    get: vi.fn(),
    post: vi.fn()
};

vi.mock('axios', () => ({
    default: {
        create: vi.fn(() => mockInstance)
    }
}));

const { default: request } = await import('@/api/request');

const requestFulfilled = mockInstance.interceptors.request.use.mock.calls[0][0];
const responseFulfilled = mockInstance.interceptors.response.use.mock.calls[0][0];
const responseRejected = mockInstance.interceptors.response.use.mock.calls[0][1];

describe('request 实例', () => {
    beforeEach(() => {
        localStorage.clear();
        vi.restoreAllMocks();
    });

    it('导出 axios 实例（create 返回的 mockInstance）', () => {
        expect(request).toBe(mockInstance);
    });

    it('请求拦截器：携带 token 时附加 Authorization 头', () => {
        localStorage.setItem('token', 'tok-1');
        const config = requestFulfilled({ headers: {} });
        expect(config.headers.Authorization).toBe('Bearer tok-1');
    });

    it('请求拦截器：无 token 时不设置 Authorization', () => {
        const config = requestFulfilled({ headers: {} });
        expect(config.headers.Authorization).toBeUndefined();
    });

    it('响应拦截器：解包 response.data', () => {
        const payload = { code: 0, list: [1, 2] };
        expect(responseFulfilled({ data: payload, status: 200 })).toEqual(payload);
    });

    it('401 时清理本地会话', async () => {
        localStorage.setItem('token', 'expired');
        localStorage.setItem('refreshToken', 'r');
        localStorage.setItem('user', '{"id":1}');

        const error = { response: { status: 401 } };
        await expect(responseRejected(error)).rejects.toEqual(error);

        expect(localStorage.getItem('token')).toBeNull();
        expect(localStorage.getItem('refreshToken')).toBeNull();
        expect(localStorage.getItem('user')).toBeNull();
    });

    it('非 401 错误原样透传且不清 token', async () => {
        localStorage.setItem('token', 'keep-me');
        const error = { response: { status: 500 } };

        await expect(responseRejected(error)).rejects.toEqual(error);
        expect(localStorage.getItem('token')).toBe('keep-me');
    });

    it('网络错误（无 response）原样透传', async () => {
        const error = new Error('Network Error');
        await expect(responseRejected(error)).rejects.toThrow('Network Error');
    });
});
