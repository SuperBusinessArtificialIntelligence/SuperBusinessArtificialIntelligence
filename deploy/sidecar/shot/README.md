# sbai-shot sidecar 使用说明

无头浏览器截图服务（对齐 Superset Alerts & Reports 的 Playwright 截图链路），独立容器部署，仅内网被后端访问。

## 端点

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/healthz` | 健康检查（无需鉴权） |
| POST | `/shot` | 页面截图，返回 `image/png`（或 jpeg）字节 |
| POST | `/pdf` | 页面 PDF，返回 `application/pdf` 字节 |

所有业务请求需带 `x-shot-key: <SHOT_SECRET>`（常量时间比对）。

## 请求体

```json
{
    "url": "http://frontend/visualize/view/42",
    "width": 1600,        // 320~3840，默认 1600
    "height": 1000,       // 240~2160，默认 1000
    "format": "png",      // png | jpeg
    "fullPage": false,
    "waitMs": 800,        // domcontentloaded 后额外等待（0~10000）
    "token": "<JWT>"      // 可选：写入 localStorage.token，页面以此身份调数据接口
}
```

## 部署

```bash
docker build -t sbai-shot .
docker run -d --name sbai-shot -p 9500:9500 -e SHOT_SECRET=$(openssl rand -hex 32) sbai-shot
```

compose 集成：`deploy/docker/docker-compose.yml` 中的 `sbai-shot` 服务（已内置），密钥来自 `.env` 的 `SBAI_SHOT_SECRET`。

## SCA 与合规

- 新依赖：`playwright@1.49.0`（MIT）+ 基础镜像内置 Chromium；须过 SCA 并记入 SBOM；
- 网络策略：sidecar 只进不出受控——需允许其访问 frontend 容器与后端 `/api/v1`（渲染页面时的 XHR），无公网需求；
- 资源：每请求独立 BrowserContext 用毕即毁；宽度/高度/等待时间有硬上限；建议容器限配 2C/2G。

## 后端对接配置

`{env:SBAI_SHOT_URL}`（默认 `http://localhost:9500`）、`{env:SBAI_SHOT_SECRET}`（与容器一致）、
`{env:SBAI_SHOT_APP_URL}`（前端可访问地址，用于拼看板渲染 URL）、`{env:SBAI_SHOT_ENABLED}`（默认 false）。
