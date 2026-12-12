import { afterEach, describe, expect, it, vi } from 'vitest';
import { apiRequest, parseArgs } from '../cli/sbai.mjs';

describe('sbai CLI', () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('parseArgs：--key value / --key=value / 布尔开关 / 位置参数', () => {
        const parsed = parseArgs(['query', '1', 'SELECT 1', '--max-rows', '20', '--env', '-o=out.json', '--verbose']);
        expect(parsed._).toEqual(['query', '1', 'SELECT 1']);
        expect(parsed.flags).toEqual({ 'max-rows': '20', env: true, o: 'out.json', verbose: true });
    });

    it('apiRequest：拼接 base + /api/v1，注入 Authorization 与 JSON 体', async () => {
        const fetchImpl = vi.fn(async (url, init) => ({
            ok: true,
            status: 200,
            json: async () => ({ data: { token: 't' } })
        }));
        const res = await apiRequest(
            { base: 'http://x/', token: 'jwt', fetchImpl },
            'POST',
            '/auth/login',
            { username: 'a', password: 'b' }
        );
        expect(fetchImpl).toHaveBeenCalledWith('http://x/api/v1/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', Authorization: 'Bearer jwt' },
            body: JSON.stringify({ username: 'a', password: 'b' })
        });
        expect(res.ok).toBe(true);
        expect(res.data.data.token).toBe('t');
    });

    it('apiRequest：非 JSON 响应不抛错（data 为 null）', async () => {
        const fetchImpl = vi.fn(async () => ({ ok: true, status: 202, json: async () => { throw new Error('no body'); } }));
        const res = await apiRequest({ base: 'http://x', fetchImpl }, 'GET', '/monitor/health');
        expect(res.status).toBe(202);
        expect(res.data).toBeNull();
    });
});
