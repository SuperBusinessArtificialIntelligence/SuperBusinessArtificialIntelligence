# SBAI平台OpenAPI开放平台设计说明书

| 编号 | 版本 | 日期 | 编制人 | 状态 |
|------|------|------|--------|------|
| SBAI-API-001 | V1.0 | 2026-07-27 | SBAI项目组 | 初稿 |

---

## 一、概述

### 1.1 设计目标

构建OpenAPI开放平台，提供标准化RESTful API接口，支持第三方系统集成、数据查询、报表生成、AI分析等能力，同时提供完善的认证、限流、SDK支持。

### 1.2 设计原则

- **标准化**：遵循OpenAPI 3.0规范
- **安全性**：OAuth2/API Key双重认证
- **易用性**：完善的文档和SDK支持
- **可扩展**：支持API版本管理和扩展
- **高性能**：低延迟、高并发

---

## 二、API网关架构

### 2.1 网关架构

```
客户端 → API网关 → 负载均衡 → 微服务集群
                ↓
            认证授权
                ↓
            限流熔断
                ↓
            日志审计
                ↓
            协议转换
```

### 2.2 网关功能

#### 请求处理

- 请求路由：根据URL路径路由到后端服务
- 协议转换：HTTP/HTTPS/gRPC协议转换
- 请求过滤：过滤非法请求
- 请求改写：修改请求头和请求体

#### 安全防护

- 认证验证：验证API Key和OAuth2 Token
- 权限检查：检查API调用权限
- IP白名单：限制可访问IP范围
- 请求签名：验证请求完整性

#### 流量控制

- 限流：基于用户/API的限流策略
- 熔断：服务异常时熔断保护
- 降级：高负载时功能降级
- 排队：超限请求排队等待

#### 监控日志

- 请求日志：记录所有API请求
- 响应日志：记录API响应结果
- 错误日志：记录API调用错误
- 性能日志：记录API响应时间

### 2.3 网关部署

- 多实例部署：至少3个网关实例
- 负载均衡：Nginx/HAProxy负载均衡
- 高可用：故障自动转移
- 弹性伸缩：根据流量自动扩缩容

---

## 三、认证授权

### 3.1 OAuth2认证

#### 授权流程

```
1. 客户端重定向到授权服务器
2. 用户登录并授权
3. 授权服务器返回授权码
4. 客户端用授权码换取Token
5. 客户端使用Token访问API
```

#### Token管理

- Access Token：有效期2小时
- Refresh Token：有效期30天
- Token刷新：自动刷新机制
- Token吊销：支持主动吊销

#### 授权模式

- 授权码模式：Web应用推荐
- 客户端凭证模式：服务端应用推荐
- 隐式模式：单页应用推荐
- 密码模式：可信应用推荐

### 3.2 API Key认证

#### API Key生成

1. 用户在开发者门户创建应用
2. 系统生成API Key和Secret
3. 用户保存密钥信息
4. 使用API Key调用接口

#### API Key使用

```
GET /api/v1/data/query
Headers:
  X-API-Key: your_api_key
  X-API-Secret: your_api_secret
  X-Timestamp: 1722028800
  X-Signature: request_signature
```

#### API Key管理

- 创建：用户自助创建
- 禁用：临时禁用API Key
- 删除：永久删除API Key
- 轮换：定期更换API Key

### 3.3 请求签名

签名算法：

```
1. 构造签名字符串：
   StringToSign = HTTP_METHOD + "\n" +
                  CONTENT_TYPE + "\n" +
                  TIMESTAMP + "\n" +
                  REQUEST_PATH

2. 计算签名：
   Signature = HMAC-SHA256(API_Secret, StringToSign)

3. 添加签名头：
   X-Signature: base64(Signature)
```

---

## 四、API接口设计

### 4.1 接口规范

#### URL规范

- 基础路径：`/api/v1/`
- 资源命名：使用复数名词，如`/api/v1/datasets`
- 版本控制：URL路径版本控制
- 分页参数：`page`和`page_size`

#### 请求规范

- 请求方法：GET/POST/PUT/DELETE
- 请求头：Content-Type: application/json
- 请求体：JSON格式
- 参数编码：URL编码

#### 响应规范

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1722028800,
  "request_id": "req_abc123"
}
```

#### 错误响应

```json
{
  "code": 400,
  "message": "参数错误",
  "error": {
    "type": "INVALID_PARAMETER",
    "detail": "page_size must be between 1 and 100"
  },
  "timestamp": 1722028800,
  "request_id": "req_abc123"
}
```

### 4.2 数据查询接口

#### 查询数据集列表

```
GET /api/v1/datasets
```

响应：

```json
{
  "code": 200,
  "data": {
    "items": [
      {
        "id": "ds_001",
        "name": "销售数据",
        "description": "2025年销售数据",
        "created_at": "2025-01-01T00:00:00Z"
      }
    ],
    "total": 100,
    "page": 1,
    "page_size": 20
  }
}
```

#### 查询数据集数据

```
POST /api/v1/datasets/{dataset_id}/query
```

请求体：

```json
{
  "fields": ["date", "product", "amount"],
  "filters": [
    {"field": "date", "operator": "gte", "value": "2025-01-01"},
    {"field": "date", "operator": "lte", "value": "2025-12-31"}
  ],
  "group_by": ["product"],
  "order_by": [{"field": "amount", "order": "desc"}],
  "limit": 100
}
```

### 4.3 自然语言查询接口

```
POST /api/v1/nl2sql
```

请求体：

```json
{
  "question": "本月销售额最高的产品",
  "dataset_id": "ds_001"
}
```

响应：

```json
{
  "code": 200,
  "data": {
    "sql": "SELECT product, SUM(amount) as total FROM sales WHERE date >= '2025-07-01' GROUP BY product ORDER BY total DESC LIMIT 1",
    "result": [
      {"product": "iPhone", "total": 1560000}
    ],
    "confidence": 0.95,
    "explanation": "查询本月销售额最高的产品，结果显示iPhone销售额最高，为156万元"
  }
}
```

### 4.4 报表生成接口

```
POST /api/v1/reports/generate
```

请求体：

```json
{
  "name": "月度销售报表",
  "type": "pdf",
  "dataset_id": "ds_001",
  "charts": [
    {
      "type": "line",
      "title": "销售趋势",
      "x_field": "date",
      "y_field": "amount"
    }
  ],
  "filters": [
    {"field": "date", "operator": "gte", "value": "2025-07-01"}
  ]
}
```

### 4.5 AI分析接口

```
POST /api/v1/ai/analyze
```

请求体：

```json
{
  "dataset_id": "ds_001",
  "analysis_type": "insight",
  "parameters": {
    "time_range": "last_30_days",
    "dimensions": ["product", "region"]
  }
}
```

### 4.6 图表推荐接口

```
POST /api/v1/ai/recommend-chart
```

请求体：

```json
{
  "dataset_id": "ds_001",
  "fields": ["date", "amount", "region"],
  "goal": "分析销售额的时间趋势和地域分布"
}
```

### 4.7 预测分析接口

```
POST /api/v1/ai/forecast
```

请求体：

```json
{
  "dataset_id": "ds_001",
  "field": "amount",
  "periods": 30,
  "frequency": "daily",
  "model": "auto"
}
```

---

## 五、限流策略

### 5.1 限流维度

| 维度 | 说明 | 默认限制 |
|------|------|----------|
| 用户级 | 单用户调用频率 | 1000次/分钟 |
| API级 | 单API调用频率 | 500次/分钟 |
| 全局级 | 全平台调用频率 | 100000次/分钟 |
| 并发级 | 同时请求数 | 100次/秒 |

### 5.2 限流算法

#### 令牌桶算法

- 以固定速率生成令牌
- 请求需要消耗令牌
- 令牌不足时拒绝请求
- 支持突发流量

#### 滑动窗口算法

- 统计时间窗口内的请求数
- 超过阈值时拒绝请求
- 窗口滑动更新
- 避免临界问题

### 5.3 限流响应

```json
{
  "code": 429,
  "message": "请求过于频繁",
  "error": {
    "type": "RATE_LIMITED",
    "detail": "Rate limit exceeded. Retry after 30 seconds",
    "retry_after": 30
  }
}
```

### 5.4 限流提升

- 免费版：100次/分钟
- 基础版：1000次/分钟
- 专业版：10000次/分钟
- 企业版：自定义限流

---

## 六、SDK支持

### 6.1 Java SDK

#### 安装依赖

```xml
<dependency>
  <groupId>com.sbai</groupId>
  <artifactId>sbai-sdk-java</artifactId>
  <version>1.0.0</version>
</dependency>
```

#### 使用示例

```java
// 初始化客户端
SbaiClient client = SbaiClient.builder()
    .apiKey("your_api_key")
    .apiSecret("your_api_secret")
    .baseUrl("https://api-sbai.company.com")
    .build();

// 查询数据
QueryRequest request = QueryRequest.builder()
    .datasetId("ds_001")
    .fields(Arrays.asList("date", "amount"))
    .filters(Arrays.asList(
        Filter.builder().field("date").operator("gte").value("2025-01-01").build()
    ))
    .build();

QueryResponse response = client.datasets().query(request);
List<Map<String, Object>> data = response.getData();
```

### 6.2 Python SDK

#### 安装

```bash
pip install sbai-sdk-python
```

#### 使用示例

```python
from sbai_sdk import SbaiClient

# 初始化客户端
client = SbaiClient(
    api_key="your_api_key",
    api_secret="your_api_secret",
    base_url="https://api-sbai.company.com"
)

# 查询数据
response = client.datasets.query(
    dataset_id="ds_001",
    fields=["date", "amount"],
    filters=[
        {"field": "date", "operator": "gte", "value": "2025-01-01"}
    ]
)

# 自然语言查询
result = client.nl2sql.query(
    question="本月销售额最高的产品",
    dataset_id="ds_001"
)
print(result["sql"])
print(result["result"])

# AI分析
insights = client.ai.analyze(
    dataset_id="ds_001",
    analysis_type="insight"
)
```

### 6.3 JavaScript SDK

#### 安装

```bash
npm install @sbai/sdk
```

#### 使用示例

```javascript
import { SbaiClient } from '@sbai/sdk';

// 初始化客户端
const client = new SbaiClient({
  apiKey: 'your_api_key',
  apiSecret: 'your_api_secret',
  baseUrl: 'https://api-sbai.company.com'
});

// 查询数据
const result = await client.datasets.query({
  datasetId: 'ds_001',
  fields: ['date', 'amount'],
  filters: [
    { field: 'date', operator: 'gte', value: '2025-01-01' }
  ]
});

// 自然语言查询
const nlResult = await client.nl2sql.query({
  question: '本月销售额最高的产品',
  datasetId: 'ds_001'
});
```

---

## 七、Webhook

### 7.1 Webhook配置

#### 创建Webhook

1. 在开发者门户创建Webhook
2. 配置回调URL
3. 选择触发事件
4. 配置认证方式
5. 保存配置

#### 触发事件

| 事件类型 | 说明 |
|----------|------|
| dataset.updated | 数据集更新 |
| report.generated | 报表生成完成 |
| ai.insight | AI洞察发现 |
| ai.alert | AI异常告警 |
| etl.completed | ETL任务完成 |

### 7.2 Webhook请求

```json
{
  "event": "dataset.updated",
  "timestamp": "2025-07-27T10:00:00Z",
  "data": {
    "dataset_id": "ds_001",
    "dataset_name": "销售数据",
    "updated_at": "2025-07-27T10:00:00Z",
    "record_count": 1500000
  },
  "signature": "webhook_signature"
}
```

### 7.3 Webhook安全

- 请求签名：HMAC-SHA256签名验证
- IP白名单：限制回调IP范围
- 重试机制：失败后自动重试3次
- 超时设置：回调超时30秒

---

## 八、开发者门户

### 8.1 门户功能

#### API文档

- 交互式API文档（Swagger UI）
- API示例代码
- 参数说明
- 响应示例

#### 开发者注册

- 账号注册
- 应用创建
- API Key管理
- 使用统计

#### 调试工具

- API在线调试器
- 请求构造器
- 响应查看器
- 历史记录

### 8.2 使用统计

- 调用次数统计
- 响应时间统计
- 错误率统计
- 调用量趋势

### 8.3 开发者支持

- 常见问题FAQ
- 技术博客
- 社区论坛
- 工单支持

---

## 九、API版本管理

### 9.1 版本策略

- URL路径版本：`/api/v1/`、`/api/v2/`
- 向后兼容：新版本兼容旧版本
- 弃用通知：提前30天通知API弃用
- 版本共存：多版本并行运行

### 9.2 版本发布

1. 开发新版本API
2. 发布Beta版本
3. 收集开发者反馈
4. 正式发布新版本
5. 通知开发者迁移
6. 弃用旧版本

### 9.3 版本变更日志

```markdown
## v1.1.0 (2025-07-27)

### 新增
- 新增AI预测分析接口
- 新增Webhook功能

### 改进
- 优化查询性能
- 改进错误提示

### 修复
- 修复分页参数问题
```

---

## 十、安全合规

### 10.1 数据安全

- HTTPS传输加密
- 敏感数据脱敏
- API Key加密存储
- 请求签名验证

### 10.2 访问控制

- 基于角色的访问控制
- API级别的权限管理
- IP白名单限制
- 调用频率限制

### 10.3 审计日志

- 记录所有API调用
- 记录请求和响应
- 记录错误和异常
- 支持日志导出


---

## 行业对标分析（基于Top 20 BI工具）

### API开放平台对标

| API维度 | Power BI | Tableau | Qlik | Looker | SBAI设计 | 对标分析 |
|---------|----------|---------|------|--------|---------|---------|
| REST API | ✅ | ✅ | ✅ | ✅ | ✅(RESTful) | 持平 |
| GraphQL | 有限 | ✅ | 有限 | 有限 | ✅ | SBAI GraphQL更全 |
| SDK | .NET/Python/R | Extensions | JS API | Looker API | Java/Python/JS | SBAI SDK覆盖广 |
| 嵌入式API | ✅(Premium) | ✅ | ✅ | ✅ | ✅(iframe+API) | 持平 |
| Webhook | ✅ | ✅ | ✅ | ✅ | ✅ | 持平 |

### SBAI API差异化

| 差异化维度 | SBAI独特API设计 | 行业对比 |
|-----------|---------------|---------|
| 钉钉/飞书/企微API | 三大平台OAuth+消息+通讯录+审批API | 行业IM API较少 |
| 信创适配API | 国产数据库/中间件适配API | 行业无信创API |
| AI Agent API | 5大Agent完整API | 行业AI API较简单 |
| 实时数据API | WebSocket+Kafka实时推送API | 行业实时API较少 |

