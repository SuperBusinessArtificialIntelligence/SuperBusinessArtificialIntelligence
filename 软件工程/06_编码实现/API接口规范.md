---
编号: SBAI-DEV-001
版本: V1.1
日期: 2026-08-06
编制人: SBAI项目组
状态: 初稿
---

# API接口规范

## 1. 概述

本文档定义SBAI平台RESTful API的统一规范，包括URL命名、HTTP方法、请求/响应格式、分页、错误码、版本控制和认证方式。所有API遵循RESTful设计原则，使用JSON作为数据交换格式。

---

## 2. 通用规范

### 2.1 URL命名

```
https://{host}/api/v{version}/{resource}[/{id}][/{sub-resource}]
```

- 小写字母和连字符
- 使用复数名词表示资源集合
- 层级关系用嵌套表示

### 2.2 HTTP方法

| 方法 | 用途 | 说明 |
|------|------|------|
| GET | 查询 | 获取资源列表或详情 |
| POST | 创建 | 创建新资源 |
| PUT | 全量更新 | 替换整个资源 |
| PATCH | 部分更新 | 更新部分字段 |
| DELETE | 删除 | 删除资源 |

### 2.3 请求头

| Header | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {token} |
| Content-Type | 是 | application/json |
| X-Tenant-Id | 否 | 租户ID（多租户场景） |
| X-Request-Id | 否 | 请求追踪ID |
| Accept-Language | 否 | 语言偏好 |

### 2.4 响应格式

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "timestamp": 1722086400000,
  "requestId": "uuid"
}
```

### 2.5 分页请求

```
GET /api/v1/users?page=1&size=20&sort=created_at,desc
```

### 2.6 分页响应

```json
{
  "code": 0,
  "data": {
    "records": [],
    "total": 100,
    "page": 1,
    "size": 20,
    "pages": 5
  }
}
```

---

## 3. 错误码规范

### 3.1 错误码格式

```
6位数字：模块码(2位) + 类型码(2位) + 序号(2位)
```

| 模块码 | 模块 | 类型码 | 类型 |
|--------|------|--------|------|
| 01 | 认证授权 | 01 | 参数错误 |
| 02 | 用户管理 | 02 | 认证失败 |
| 03 | 数据源 | 03 | 权限不足 |
| 04 | ETL引擎 | 04 | 资源不存在 |
| 05 | 可视化 | 05 | 资源冲突 |
| 06 | 报表引擎 | 06 | 服务不可用 |
| 07 | 指标中心 | 07 | 业务逻辑错误 |
| 08 | AI Agent | 08 | 外部服务错误 |
| 09 | 数据治理 | 09 | 系统内部错误 |
| 10 | 集成服务 | 10 | 限流 |
| 11 | 嵌入式BI | | |
| 12 | 系统管理 | | |

### 3.2 常见错误码

| 错误码 | 说明 | HTTP状态码 |
|--------|------|------------|
| 000101 | 参数校验失败 | 400 |
| 000201 | 未认证 | 401 |
| 000301 | 权限不足 | 403 |
| 000401 | 资源不存在 | 404 |
| 000501 | 资源已存在 | 409 |
| 000601 | 服务不可用 | 503 |
| 000701 | 业务逻辑异常 | 422 |
| 000801 | AI模型调用失败 | 502 |
| 001001 | 请求过于频繁 | 429 |
| 000901 | 系统内部错误 | 500 |

### 3.3 错误响应示例

```json
{
  "code": 000401,
  "message": "数据源不存在",
  "data": null,
  "timestamp": 1722086400000,
  "requestId": "uuid"
}
```

---

## 4. 认证方式

### 4.1 JWT Token

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

### 4.2 API Key

```
X-API-Key: sbai_xxxxxxxxxxxxxxxxxxxx
X-API-Secret: xxxxxxxxxxxxxxxxxxxxxxxx
```

---

## 5. 各模块核心API

### 5.1 认证模块（01）

#### 用户登录
```
POST /api/v1/auth/login
```

**请求体：**
```json
{
  "username": "admin",
  "password": "encrypted_password",
  "loginType": "password"
}
```

**响应：**
```json
{
  "code": 0,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIs...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIs...",
    "expiresIn": 7200,
    "userInfo": {
      "userId": 1,
      "username": "admin",
      "realName": "管理员",
      "avatar": "https://..."
    }
  }
}
```

#### 刷新Token
```
POST /api/v1/auth/token/refresh
```

**请求体：**
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIs..."
}
```

#### 获取当前用户信息
```
GET /api/v1/auth/user-info
```

#### 修改密码
```
PUT /api/v1/auth/password/change
```

**请求体：**
```json
{
  "oldPassword": "old_encrypted",
  "newPassword": "new_encrypted"
}
```

#### 重置密码
```
POST /api/v1/auth/password/reset
```

**请求体：**
```json
{
  "userId": 123,
  "newPassword": "new_encrypted"
}
```

#### SSO登录
```
GET /api/v1/auth/sso/{provider}?redirectUri=xxx
```

#### SSO回调
```
POST /api/v1/auth/sso/callback
```

**请求体：**
```json
{
  "provider": "saml",
  "response": "base64_encoded_saml_response"
}
```

---

### 5.2 数据源模块（03）

#### 创建数据源
```
POST /api/v1/datasources
```

**请求体：**
```json
{
  "dsName": "MySQL生产库",
  "dsType": "mysql",
  "host": "192.168.1.100",
  "port": 3306,
  "database": "production",
  "username": "readonly",
  "password": "encrypted_password",
  "dsGroupId": 1,
  "description": "生产环境MySQL数据库",
  "tags": ["生产", "核心"],
  "sslConfig": {
    "enabled": true,
    "trustStorePath": "/path/to/truststore"
  }
}
```

**响应：**
```json
{
  "code": 0,
  "data": {
    "id": 1,
    "dsName": "MySQL生产库",
    "status": "normal",
    "connectTest": "passed"
  }
}
```

#### 连接测试
```
POST /api/v1/datasources/{id}/test
```

**响应：**
```json
{
  "code": 0,
  "data": {
    "success": true,
    "responseTimeMs": 23,
    "message": "连接成功"
  }
}
```

#### 获取数据源列表
```
GET /api/v1/datasources?page=1&size=20&dsType=mysql&status=1
```

#### 获取数据源详情
```
GET /api/v1/datasources/{id}
```

#### 更新数据源
```
PUT /api/v1/datasources/{id}
```

#### 删除数据源
```
DELETE /api/v1/datasources/{id}
```

#### 获取Schema列表
```
GET /api/v1/datasources/{id}/schemas
```

#### 获取表列表
```
GET /api/v1/datasources/{id}/tables?schema=production
```

#### 获取字段列表
```
GET /api/v1/datasources/{id}/tables/{table}/columns?schema=production
```

#### 数据预览
```
GET /api/v1/datasources/{id}/tables/{table}/preview?schema=production&limit=100
```

#### 数据源监控指标
```
GET /api/v1/datasources/{id}/metrics?timeRange=1h
```

---

### 5.3 ETL模块（04）

#### 创建ETL任务
```
POST /api/v1/etl/tasks
```

**请求体：**
```json
{
  "taskName": "MySQL到ClickHouse同步",
  "taskType": 1,
  "dagConfig": {
    "nodes": [
      {
        "nodeId": "n1",
        "nodeType": "EXTRACT",
        "config": { "datasourceId": 1, "table": "orders" }
      },
      {
        "nodeId": "n2",
        "nodeType": "TRANSFORM",
        "config": { "operations": ["filter", "aggregate"] }
      },
      {
        "nodeId": "n3",
        "nodeType": "LOAD",
        "config": { "datasourceId": 2, "table": "orders_agg" }
      }
    ],
    "edges": [
      { "source": "n1", "target": "n2" },
      { "source": "n2", "target": "n3" }
    ]
  },
  "description": "订单数据ETL流程"
}
```

#### 手动执行任务
```
POST /api/v1/etl/tasks/{id}/execute
```

#### 停止执行
```
POST /api/v1/etl/tasks/{id}/stop
```

#### 重试执行
```
POST /api/v1/etl/tasks/{id}/retry
```

#### 获取任务执行日志
```
GET /api/v1/etl/tasks/{id}/logs?executionId=xxx&page=1&size=100
```

#### 获取任务执行指标
```
GET /api/v1/etl/tasks/{id}/metrics
```

#### 创建调度策略
```
POST /api/v1/etl/schedules
```

**请求体：**
```json
{
  "taskId": 1,
  "scheduleType": 1,
  "cronExpression": "0 0 2 * * ?",
  "retryCount": 3,
  "timeout": 3600
}
```

---

### 5.4 可视化模块（05）

#### 创建仪表板
```
POST /api/v1/visual/dashboards
```

**请求体：**
```json
{
  "dashboardName": "销售日报",
  "dashboardType": 1,
  "layoutConfig": {
    "type": "grid",
    "columns": 12,
    "items": [
      { "chartId": "c1", "x": 0, "y": 0, "w": 6, "h": 4 },
      { "chartId": "c2", "x": 6, "y": 0, "w": 6, "h": 4 }
    ]
  },
  "description": "每日销售数据概览"
}
```

#### 获取图表数据
```
POST /api/v1/visual/charts/{id}/data
```

**请求体：**
```json
{
  "filters": {
    "dateRange": ["2024-01-01", "2024-12-31"],
    "region": "华东"
  }
}
```

#### AI图表推荐
```
POST /api/v1/visual/charts/recommend
```

**请求体：**
```json
{
  "datasourceId": 1,
  "fields": ["sales_amount", "order_date", "region"],
  "description": "我想看各区域的销售趋势"
}
```

#### 生成分享链接
```
GET /api/v1/visual/dashboards/{id}/share?expireDays=7&password=xxx
```

---

### 5.5 报表模块（06）

#### 创建报表
```
POST /api/v1/report/reports
```

#### 渲染报表
```
GET /api/v1/report/reports/{id}/render?dateRange=2024-01-01,2024-12-31
```

#### 导出报表
```
POST /api/v1/report/reports/{id}/export?format=pdf
```

---

### 5.6 指标模块（07）

#### 创建指标
```
POST /api/v1/metric/metrics
```

**请求体：**
```json
{
  "metricCode": "sales_amount",
  "metricName": "销售额",
  "metricType": 1,
  "businessDefinition": "企业在一定时期内销售商品所获得的收入总额",
  "calculationFormula": "SUM(order_amount)",
  "datasourceId": 1,
  "sourceTable": "orders",
  "sourceColumn": "order_amount",
  "aggregationType": "SUM"
}
```

#### 获取指标血缘
```
GET /api/v1/metric/metrics/{id}/lineage
```

#### 触发指标计算
```
POST /api/v1/metric/metrics/{id}/calculate
```

---

### 5.7 AI模块（08）

#### 自然语言转SQL（NL2SQL）
```
POST /api/v1/ai/nl2sql
```

**请求体：**
```json
{
  "query": "上个月华东区各产品线销售额是多少？",
  "datasourceId": 1
}
```

**响应：**
```json
{
  "code": 0,
  "data": {
    "sql": "SELECT product_line, SUM(amount) as total FROM sales WHERE region='华东' AND sale_date >= '2026-06-01' GROUP BY product_line",
    "result": {...},
    "llmModel": "deepseek-chat",
    "tokens": 156,
    "responseTimeMs": 3200
  }
}
```

#### 图表解释
```
POST /api/v1/ai/insights/explain
```

**请求体：**
```json
{
  "chartType": "bar",
  "chartData": {...},
  "context": "各区域销售额对比"
}
```

**响应：**
```json
{
  "code": 0,
  "data": {
    "explanation": "华东区销售额最高，占总销售额的35%...",
    "llmModel": "deepseek-chat"
  }
}
```

#### 归因分析
```
POST /api/v1/ai/insights/attribute
```

**请求体：**
```json
{
  "metric": "sales_amount",
  "dimensions": ["region", "product_line"],
  "filters": {"dateRange": ["2026-01-01", "2026-06-30"]}
}
```

#### 知识库问答（RAG）
```
POST /api/v1/ai/rag/ask
```

**请求体：**
```json
{
  "question": "公司的退货政策是什么？",
  "topK": 5
}
```

**响应：**
```json
{
  "code": 0,
  "data": {
    "answer": "根据公司退货政策，客户在收到商品后7天内可申请退货...",
    "sources": [
      {"id": 1, "content": "退货政策文档...", "score": 0.95}
    ],
    "llmModel": "deepseek-chat"
  }
}
```

#### AI Copilot对话（SSE流式）
```
POST /api/v1/ai/copilot/chat
```

**请求体：**
```json
{
  "message": "帮我分析上个月的销售数据并生成报告",
  "sessionId": "optional_session_id"
}
```

**响应（SSE流式）：**
```
data: {"type":"text","content":"正在分析销售数据..."}
data: {"type":"tool_call","tool":"nl2sql","params":{...}}
data: {"type":"text","content":"分析完成，以下是结果..."}
data: [DONE]
```

---

### 5.8 数据治理模块（09）

#### 创建质量规则
```
POST /api/v1/governance/quality/rules
```

#### 执行质量检查
```
POST /api/v1/governance/quality/check/{datasourceId}
```

#### 获取表级血缘
```
GET /api/v1/governance/lineage/table/{tableId}
```

#### 获取字段级血缘
```
GET /api/v1/governance/lineage/column/{columnId}
```

#### 元数据搜索
```
GET /api/v1/governance/metadata/search?keyword=订单&datasourceId=1
```

---

### 5.9 系统管理模块（12）

#### 获取系统配置
```
GET /api/v1/system/configs?category=基础
```

#### 更新系统配置
```
PUT /api/v1/system/configs/system.name
```

**请求体：**
```json
{
  "configValue": "SBAI智能分析平台"
}
```

#### 创建备份
```
POST /api/v1/system/backups
```

**请求体：**
```json
{
  "backupType": "FULL",
  "description": "全量备份"
}
```

#### 恢复备份
```
POST /api/v1/system/backups/{id}/restore
```

#### 获取节点列表
```
GET /api/v1/system/nodes
```

#### 系统资源监控
```
GET /api/v1/system/monitor/system?timeRange=1h
```

---

### 5.10 审计模块

#### 获取审计日志
```
GET /api/v1/audit/logs?userId=1&operation=LOGIN&startDate=2024-01-01&endDate=2024-12-31&page=1&size=50
```

---

### 5.11 OpenAPI模块

#### 创建API Key
```
POST /api/v1/api-keys
```

**请求体：**
```json
{
  "keyName": "生产环境API Key",
  "permissions": ["datasource:read", "chart:read", "dashboard:read"],
  "rateLimit": 1000,
  "dailyLimit": 1000000,
  "expireAt": "2025-12-31"
}
```

#### 吊销API Key
```
DELETE /api/v1/api-keys/{id}
```

#### Webhook配置
```
POST /api/v1/webhooks
```

**请求体：**
```json
{
  "url": "https://example.com/webhook",
  "events": ["etl.task.completed", "data.quality.alert"],
  "secret": "webhook_secret"
}
```

---

## 6. 版本控制

### 6.1 版本号

```
/api/v{major_version}/{resource}
```

### 6.2 版本兼容

| 变更类型 | 版本影响 | 说明 |
|----------|----------|------|
| 新增字段 | 兼容 | 响应体新增字段 |
| 删除字段 | 不兼容 | 主版本号+1 |
| 修改字段类型 | 不兼容 | 主版本号+1 |
| 新增接口 | 兼容 | 同一版本内 |
| 删除接口 | 不兼容 | 主版本号+1 |

---

## 7. 限流规范

| 场景 | 限制 | 说明 |
|------|------|------|
| 普通API | 1000 QPS | 未认证用户 |
| 认证API | 5000 QPS | JWT Token用户 |
| API Key | 可配置 | 按Key设置 |
| AI查询 | 100 QPS | AI服务 |
| 文件上传 | 10 MB | 单文件大小 |
| 批量操作 | 1000条 | 单次批量上限 |

---

## 8. 文档修订历史

| 版本 | 日期 | 修改人 | 修改内容 |
|------|------|--------|----------|
| V1.0 | 2026-07-27 | 开发团队 | 初始版本 |
| V1.1 | 2026-08-06 | 开发团队 | 更新AI模块接口：新增nl2sql/insights/explain/insights/attribute/rag/ask/copilot/chat端点及请求响应格式 |

---

## 行业对标分析（基于Top 20 BI工具）

> 参考文档：全球Top20+中国Top5_BI工具综合分析报告

### API接口规范行业对比

| 对标维度 | 行业标杆（Top 20） | SBAI目标 | 差距分析 | 改进措施 |
|---------|-------------------|---------|---------|---------|
| API风格 | Looker REST API，Tableau Extensions API，Power BI REST API | RESTful+GraphQL | SBAI双API风格更全面 | 确保GraphQL端点文档完整 |
| 认证方式 | 各Top 20产品均支持OAuth2/JWT | OAuth2+JWT+SSO | SBAI覆盖更全面 | 保持当前认证方式 |
| 错误码 | 各Top 20产品均支持 | 6位错误码体系 | 与行业一致 | 保持当前错误码体系 |
| 版本管理 | Looker API版本管理 | URL路径版本(/v1,/v2) | 与行业一致 | 保持当前版本管理 |
| 速率限制 | 各Top 20产品均支持 | 分类限流 | 与行业一致 | 保持当前限流策略 |

### 行业最佳实践借鉴

1. **Looker API-first设计**：Looker所有功能通过API暴露，SBAI应确保所有模块API可测试且文档完整
2. **Power BI REST API管理**：微软提供完整的Power BI Admin API，SBAI应增加系统管理API规范
3. **Tableau Extensions API**：Tableau通过Extensions API支持第三方插件，SBAI应建立插件API规范

### SBAI差异化优势

- **双API风格（RESTful+GraphQL）**：SBAI同时支持RESTful和GraphQL，API灵活性优于多数竞品
- **5大AI Agent API**：SBAI提供5个AI Agent端点（NL2SQL/洞察/解释/归因/RAG），AI API覆盖度领先
- **中国平台API**：SBAI原生支持钉钉/飞书/企微API，这是Power BI/Tableau/Qlik无法提供的
