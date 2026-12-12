#!/usr/bin/env node
/**
 * sbai CLI：SBAI 平台的命令行工具（零依赖，Node >= 22 原生 fetch）。
 *
 * 对齐 Superset `supersetctl`/`fab`/`import-export` 的高频场景：
 *   登录、资产（数据源/图表/看板）列表与查看、只读 SQL 执行、看板迁移包导出/导入。
 *
 * 认证：优先 --token / 环境变量 SBAI_TOKEN；`sbai login` 成功后写入
 *   {home}/.sbai/credentials.json（0600 权限语义，Windows 下尽力收紧）。
 *
 * 用法示例：
 *   node cli/sbai.mjs login --base http://localhost:8080 --user admin --password secret
 *   node cli/sbai.mjs datasource list
 *   node cli/sbai.mjs query 1 "SELECT Region, SUM(Amount) v FROM sales GROUP BY Region" --max-rows 20
 *   node cli/sbai.mjs dashboard export 7 -o dash7.json
 *   node cli/sbai.mjs dashboard import dash7.json --suffix "-copy"
 *   node cli/sbai.mjs chart list
 *   node cli/sbai.mjs status
 */
import fs from 'node:fs';
import path from 'node:path';
import os from 'node:os';

export const DEFAULT_BASE = process.env.SBAI_BASE || 'http://localhost:8080';

// ---------------- 参数解析（可单测） ----------------

/**
 * 极简参数解析：`--key value` / `--key=value` / 布尔开关；其余为位置参数。
 * @returns {{ _: string[], flags: Record<string, string|boolean> }}
 */
export function parseArgs(argv) {
    const out = { _: [], flags: {} };
    for (let i = 0; i < argv.length; i++) {
        const arg = argv[i];
        if (arg.startsWith('-')) {
            const body = arg.startsWith('--') ? arg.slice(2) : arg.slice(1);
            const eq = body.indexOf('=');
            if (eq > -1) {
                out.flags[body.slice(0, eq)] = body.slice(eq + 1);
                continue;
            }
            const next = argv[i + 1];
            if (next !== undefined && !next.startsWith('-')) {
                out.flags[body] = next;
                i += 1;
            } else {
                out.flags[body] = true;
            }
        } else {
            out._.push(arg);
        }
    }
    return out;
}

// ---------------- 凭据（可单测） ----------------

export function credentialsPath() {
    return path.join(os.homedir(), '.sbai', 'credentials.json');
}

export function loadCredentials() {
    try {
        return JSON.parse(fs.readFileSync(credentialsPath(), 'utf8'));
    } catch (e) {
        return {};
    }
}

export function saveCredentials(creds) {
    const file = credentialsPath();
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, JSON.stringify(creds, null, 2), { mode: 0o600 });
}

// ---------------- API 封装（可单测，fetch 可注入） ----------------

/**
 * @param {{ base?: string, token?: string, fetchImpl?: Function }} config
 */
export async function apiRequest(config, method, urlPath, body) {
    const fetchImpl = config.fetchImpl || fetch;
    const base = (config.base || DEFAULT_BASE).replace(/\/$/, '');
    const headers = { 'Content-Type': 'application/json' };
    if (config.token) headers.Authorization = `Bearer ${config.token}`;
    const response = await fetchImpl(base + '/api/v1' + urlPath, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body)
    });
    let data = null;
    try {
        data = await response.json();
    } catch (e) {
        /* 非 JSON 响应（如 202） */
    }
    return { status: response.status, ok: response.ok, data };
}

export function resolveToken(flags) {
    return flags.token || process.env.SBAI_TOKEN || loadCredentials().token || '';
}

export function resolveBase(flags) {
    return flags.base || process.env.SBAI_BASE || DEFAULT_BASE;
}

// ---------------- 命令实现 ----------------

function print(obj) {
    console.log(JSON.stringify(obj, null, 2));
}

function fail(message) {
    console.error(message);
    process.exitCode = 1;
}

export async function login(flags) {
    const base = resolveBase(flags);
    const user = flags.user || '';
    const password = flags.password || '';
    if (!user || !password) {
        return fail('用法：sbai login --user <用户名> --password <密码> [--base URL]');
    }
    const res = await apiRequest({ base }, 'POST', '/auth/login', { username: user, password });
    if (!res.ok || !res.data?.data?.token) {
        return fail(`登录失败（${res.status}）：${res.data?.message || ''}`);
    }
    if (flags.env) {
        console.log(`export SBAI_TOKEN='${res.data.data.token}'`);
        console.log(`export SBAI_BASE='${base}'`);
        return;
    }
    saveCredentials({ token: res.data.data.token, base, user });
    console.log(`已保存凭据：${credentialsPath()}（base=${base}, user=${user}）`);
}

export async function status(flags) {
    const res = await apiRequest({ base: resolveBase(flags) }, 'GET', '/monitor/health');
    print(res.data ?? { status: res.status });
}

export async function datasourceList(flags) {
    const res = await apiRequest({ base: resolveBase(flags), token: resolveToken(flags) }, 'GET', '/datasources');
    if (!res.ok) return fail(`请求失败（${res.status}）`);
    print((res.data?.data || []).map((d) => ({ id: d.id, name: d.name, type: d.typeCode })));
}

export async function chartList(flags) {
    const res = await apiRequest({ base: resolveBase(flags), token: resolveToken(flags) }, 'GET', '/charts');
    if (!res.ok) return fail(`请求失败（${res.status}）`);
    print((res.data?.data || []).map((c) => ({ id: c.id, name: c.name, chartType: c.chartType, dataSourceId: c.dataSourceId })));
}

export async function runQuery(flags) {
    const dataSourceId = Number(flags._[1]);
    const sql = flags._[2] || '';
    if (!dataSourceId || !sql.trim()) {
        return fail('用法：sbai query <数据源ID> "<只读SQL>" [--max-rows N]（仅 SELECT，受 SqlGuard/RLS/列权限约束）');
    }
    const res = await apiRequest(
        { base: resolveBase(flags), token: resolveToken(flags) },
        'POST',
        '/datasources/query',
        { dataSourceId, sql, maxRows: Number(flags['max-rows']) || 100 }
    );
    if (!res.ok) return fail(`查询失败（${res.status}）：${res.data?.message || ''}`);
    print({ columns: (res.data?.data?.columns || []).map((c) => c.name), rows: res.data?.data?.rows });
}

export async function dashboardExport(flags) {
    const id = Number(flags._[1]);
    if (!id) return fail('用法：sbai dashboard export <看板ID> [-o file.json]');
    const res = await apiRequest({ base: resolveBase(flags), token: resolveToken(flags) }, 'GET', `/dashboards/${id}/export`);
    if (!res.ok) return fail(`导出失败（${res.status}）`);
    const json = JSON.stringify(res.data, null, 2);
    if (flags.o) {
        fs.writeFileSync(String(flags.o), json, 'utf8');
        console.log(`已写出：${flags.o}`);
    } else {
        console.log(json);
    }
}

export async function dashboardImport(flags) {
    const file = flags._[1];
    if (!file) return fail('用法：sbai dashboard import <bundle.json> [--suffix "-copy"]');
    let bundle;
    try {
        bundle = JSON.parse(fs.readFileSync(file, 'utf8'));
    } catch (e) {
        return fail(`读取迁移包失败：${e.message}`);
    }
    const res = await apiRequest(
        { base: resolveBase(flags), token: resolveToken(flags) },
        'POST',
        '/dashboards/import',
        { bundle, nameSuffix: flags.suffix || '-imported' }
    );
    if (!res.ok) return fail(`导入失败（${res.status}）：${res.data?.message || ''}`);
    print(res.data?.data);
}

// ---------------- 主入口 ----------------

const COMMANDS = {
    login,
    status,
    datasource: { list: datasourceList },
    chart: { list: chartList },
    query: runQuery,
    dashboard: { export: dashboardExport, import: dashboardImport }
};

export async function main(argv) {
    const { _: args, flags } = parseArgs(argv);
    const [cmd, sub] = args;
    if (!cmd || cmd === 'help' || flags.help) {
        console.log('用法：sbai <command> [sub] [args] [--flags]\n' +
            '  login [--base] [--user] [--password] [--env]   登录并保存凭据（--env 输出 export 语句）\n' +
            '  status                                          健康检查\n' +
            '  datasource list / chart list                    资产列表\n' +
            '  query <dsId> "<sql>" [--max-rows N]             只读 SQL（SqlGuard/RLS/列权限全链路）\n' +
            '  dashboard export <id> [-o file]                 导出迁移包\n' +
            '  dashboard import <file> [--suffix S]            导入迁移包');
        return;
    }
    const handler = typeof COMMANDS[cmd] === 'function' ? COMMANDS[cmd] : COMMANDS[cmd]?.[sub];
    if (!handler) {
        return fail(`未知命令：${[cmd, sub].filter(Boolean).join(' ')}（sbai help 查看用法）`);
    }
    await handler(flags);
}

// 直接执行时进入主入口（import 供测试时不触发）
const invokedDirectly = process.argv[1] && import.meta.url === new URL(`file://${process.argv[1].replace(/\\/g, '/')}`).href;
if (invokedDirectly) {
    await main(process.argv.slice(2));
}
