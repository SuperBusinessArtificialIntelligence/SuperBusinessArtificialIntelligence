/**
 * sbai-shot：无头浏览器截图 sidecar（Playwright + Chromium）。
 *
 * 职责：接收后端 ScreenshotClient 的截图/PDF 请求，渲染看板页面并返回图像字节。
 * 部署：独立容器（见 Dockerfile），仅在内网被后端访问，绝不暴露公网。
 *
 * 安全约束：
 * - 必须配置 SHOT_SECRET，所有业务请求需带 x-shot-key 头（常量时间比对），/healthz 除外；
 * - 仅允许 http/https 目标；宽度/高度/waitMs 有硬上限，防资源滥用；
 * - 每请求独立 BrowserContext（无 cookie/缓存串扰），用毕即毁。
 *
 * 认证注入：请求体 token 存在时，通过 addInitScript 写入与前端一致的 localStorage.token，
 * 使被渲染页面能以该身份调用 /api/v1 数据接口（token 由后端按需铸造，短期有效）。
 */
const http = require('http');
const crypto = require('crypto');

const PORT = Number(process.env.PORT || 9500);
const SECRET = process.env.SHOT_SECRET || '';
const MAX_WIDTH = 3840;
const MAX_HEIGHT = 2160;
const MAX_WAIT_MS = 10000;
const NAV_TIMEOUT_MS = 30000;

if (!SECRET) {
    console.error('[sbai-shot] FATAL: SHOT_SECRET is required');
    process.exit(1);
}

let playwright = null;
let browser = null;

async function launch() {
    if (!browser) {
        playwright = require('playwright');
        browser = await playwright.chromium.launch({
            args: ['--no-sandbox', '--disable-dev-shm-usage']
        });
    }
    return browser;
}

function timingSafeEqual(a, b) {
    const ab = Buffer.from(String(a || ''));
    const bb = Buffer.from(String(b || ''));
    return ab.length === bb.length && crypto.timingSafeEqual(ab, bb);
}

function authorized(req) {
    return timingSafeEqual(req.headers['x-shot-key'], SECRET);
}

function send(res, status, body, contentType) {
    res.writeHead(status, {
        'Content-Type': contentType || 'application/json; charset=utf-8',
        'Content-Length': Buffer.byteLength(body)
    });
    res.end(body);
}

function sendJson(res, status, obj) {
    send(res, status, JSON.stringify(obj));
}

function readBody(req) {
    return new Promise((resolve, reject) => {
        const chunks = [];
        let size = 0;
        req.on('data', (c) => {
            size += c.length;
            if (size > 10 * 1024 * 1024) {
                reject(new Error('body too large'));
                req.destroy();
                return;
            }
            chunks.push(c);
        });
        req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
        req.on('error', reject);
    });
}

function parseTarget(body) {
    let url = '';
    try {
        const parsed = JSON.parse(body || '{}');
        url = String(parsed.url || '');
        var options = {
            width: Math.max(320, Math.min(MAX_WIDTH, Number(parsed.width) || 1600)),
            height: Math.max(240, Math.min(MAX_HEIGHT, Number(parsed.height) || 1000)),
            format: String(parsed.format || 'png').toLowerCase() === 'jpeg' ? 'jpeg' : 'png',
            fullPage: !!parsed.fullPage,
            waitMs: Math.max(0, Math.min(MAX_WAIT_MS, Number(parsed.waitMs) || 800)),
            token: parsed.token ? String(parsed.token) : ''
        };
    } catch (e) {
        throw new Error('invalid JSON body');
    }
    if (!/^https?:\/\//i.test(url)) {
        throw new Error('url must be http(s)');
    }
    return { url, options };
}

async function withPage(options, render) {
    const instance = await launch();
    const context = await instance.newContext({
        viewport: { width: options.width, height: options.height },
        deviceScaleFactor: 1
    });
    try {
        if (options.token) {
            await context.addInitScript(
                (token) => {
                    try {
                        window.localStorage.setItem('token', token);
                    } catch (e) {
                        /* storage 不可用时页面按未登录渲染 */
                    }
                },
                options.token
            );
        }
        const page = await context.newPage();
        page.setDefaultTimeout(NAV_TIMEOUT_MS);
        await page.goto(options.url, { waitUntil: 'domcontentloaded' });
        await page.waitForLoadState('networkidle', { timeout: Math.min(NAV_TIMEOUT_MS, options.waitMs + 3000) }).catch(() => undefined);
        if (options.waitMs > 0) await page.waitForTimeout(options.waitMs);
        return await render(page);
    } finally {
        await context.close().catch(() => undefined);
    }
}

async function renderImage(options) {
    return withPage(options, async (page) =>
        page.screenshot({ type: options.format, fullPage: options.fullPage, quality: options.format === 'jpeg' ? 90 : undefined })
    );
}

async function renderPdf(options) {
    return withPage(options, (page) =>
        page.pdf({ printBackground: true, format: 'A4', margin: { top: '12mm', bottom: '12mm', left: '8mm', right: '8mm' } })
    );
}

const server = http.createServer(async (req, res) => {
    const url = req.url || '/';
    try {
        if (url === '/healthz') {
            sendJson(res, 200, { status: 'ok' });
            return;
        }
        if (!authorized(req)) {
            sendJson(res, 401, { error: 'unauthorized' });
            return;
        }
        if (req.method === 'POST' && (url === '/shot' || url === '/pdf')) {
            const { url: target, options } = parseTarget(await readBody(req));
            const buffer = url === '/shot' ? await renderImage(options) : await renderPdf(options);
            const contentType = url === '/shot' ? 'image/' + options.format : 'application/pdf';
            res.writeHead(200, { 'Content-Type': contentType, 'Content-Length': buffer.length });
            res.end(buffer);
            return;
        }
        sendJson(res, 404, { error: 'not found' });
    } catch (e) {
        sendJson(res, 500, { error: String((e && e.message) || e) });
    }
});

server.listen(PORT, () => {
    console.log('[sbai-shot] listening on ' + PORT);
});

for (const sig of ['SIGINT', 'SIGTERM']) {
    process.on(sig, async () => {
        try {
            if (browser) await browser.close();
        } catch (e) {
            /* ignore */
        }
        process.exit(0);
    });
}
