# SBAI MCP 接入指南

SBAI 内置 MCP（Model Context Protocol）服务端，外部 AI 客户端（Claude Desktop / ChatGPT / 任意 MCP 客户端）可结构化地查询数据与图表。对齐 Apache Superset 6.1 的 MCP 能力定位。

## 端点

| 项 | 值 |
|----|----|
| URL | `http://<host>:8080/api/v1/mcp` |
| 传输 | JSON-RPC 2.0（Streamable HTTP 单端点，POST） |
| 认证 | 与平台一致的 JWT：`Authorization: Bearer <用户JWT>` |
| 支持方法 | `initialize` / `ping` / `tools/list` / `tools/call`；通知返回 202 |

## 客户端配置示例（Claude Desktop 等）

```json
{
    "mcpServers": {
        "sbai": {
            "url": "http://your-sbai-host:8080/api/v1/mcp",
            "headers": { "Authorization": "Bearer <用户JWT>" }
        }
    }
}
```

JWT 来自平台登录接口（`POST /api/v1/auth/login` 返回 `token`）；建议为 AI 客户端建专用账号，按需授予角色——**工具调用以该用户身份执行，继承其全部数据权限边界**。

## 工具集（5 个）

| 工具 | 说明 | 权限边界 |
|------|------|----------|
| `list_datasources` | 当前租户可见数据源 | 租户隔离 |
| `list_dashboards` | 当前租户可见看板 | 租户过滤 |
| `list_charts` | 图表资产（id/name/chartType/dataSourceId） | 租户过滤 |
| `get_chart_data` | 图表语义取数（filters/timeGrain/limit） | 数据源 ACL + RLS + 列级权限 + 租户 |
| `run_query` | 只读 SQL（单语句，SqlGuard 强制） | 同上，且 **allowDml 强制 false，行数上限 500** |

结果裁剪：单次最多返回 200 行（超出附 `truncated: true` 与 `totalRows`），防止大结果集灌入 AI 上下文。

## 安全口径

- **无旁路**：所有工具调用复用 `DataSourceService.query` / `ChartService.getData` 单点链路，ACL/RLS/列权限/租户隔离/缓存分键全部生效；
- **审计**：建议将 `/api/v1/mcp` 纳入敏感端点审计（当前未拦截，属后续扩展点）；
- **最小权限**：为 AI 客户端使用独立账号，勿用管理员令牌；
- **无 DML**：`run_query` 无法被调用方开启写权限。

## 已知限制（诚实口径）

1. `get_chart_data` 走图表语义链路，但看板级 ACL 不在图表取数路径上（看板 ACL 作用于看板资源本身）；
2. Streamable HTTP 的 GET/SSE 长连接未实现（405），客户端用 POST 单轮即可完成会话；
3. 工具集不含写操作（建图/建看板），符合"AI 只读查数"定位；Superset MCP 的写类工具属差异化后续项。
