# SBAI平台智能化AI设计说明书

| 编号 | 版本 | 日期 | 编制人 | 状态 |
|------|------|------|--------|------|
| SBAI-AI-001 | V1.0 | 2026-07-27 | SBAI项目组 | 初稿 |
| SBAI-AI-001 | V2.0 | 2026-08-06 | SBAI项目组 | 更新为实际实现 |

---

## 一、概述

### 1.1 设计目标

构建基于LLM网关的智能分析体系，通过自研轻量LLM网关（LlmClient）、5大AI业务服务、Prompt工程、可解释AI等技术，实现NL2SQL、图表解释、归因分析、AI Copilot、预测分析、知识库RAG等能力。采用混合部署模式，默认接国内大模型API（DeepSeek/通义/智谱），同时支持切换私有化部署的开源模型（Qwen/DeepSeek via Ollama），无API key时自动降级到Mock实现（规则引擎）。

### 1.2 设计原则

- **准确性**：AI分析结果准确可靠
- **可解释性**：分析过程和结果可解释
- **可扩展性**：支持模型迭代和功能扩展
- **安全性**：AI模型和数据安全防护
- **高性能**：实时响应用户查询请求

---

## 二、LLM网关架构

### 2.1 总体架构

采用自研轻量LLM网关架构（不引入LangChain4j/Spring AI），通过统一的LlmClient接口封装LLM调用：

- **LlmClient接口**：统一的LLM调用抽象，支持complete/stream/callTool方法
- **MockLlmClient**：规则引擎Mock实现，无API key时自动降级
- **ApiLlmClient**：OpenAI-compatible云API传输（JDK HttpClient + SSE），覆盖DeepSeek/通义/智谱
- **OllamaLlmClient**：继承ApiLlmClient，对接私有化部署的开源模型（/v1/chat/completions端点）
- **LlmClientFactory**：静态工厂，根据AI_PROVIDER环境变量选择api/ollama/mixed/mock实现
- **EmbeddingClient**：向量嵌入接口 + MockEmbeddingClient实现

### 2.2 部署模式

通过`AI_PROVIDER=mock|api|ollama|mixed`环境变量切换：

| 模式 | 说明 | 适用场景 |
|------|------|----------|
| mock | 规则引擎Mock | 开发调试、无API key |
| api | 云端API | 生产环境（DeepSeek/通义/智谱） |
| ollama | 私有化部署 | 数据安全要求高的场景 |
| mixed | 混合模式 | 按需切换 |

### 2.3 通信协议

- 内部通信：Spring Bean注入
- 外部通信：RESTful API（OpenAI-compatible协议）
- 流式输出：SSE（Server-Sent Events）
- 向量存储：MySQL JSON列 + 应用层余弦相似度

---

## 三、5大AI业务服务

### 3.1 Nl2SqlService（自然语言转SQL）

#### 功能描述

将用户自然语言查询转译为SQL语句，支持复杂查询条件、多表关联、聚合分析等场景。

#### 核心能力

- **Schema上下文构建**：自动获取数据源表结构和字段信息
- **Few-shot示例匹配**：基于语义相似度匹配历史SQL示例
- **LLM生成SQL**：通过Prompt模板调用LLM生成SQL
- **安全校验**：禁止DROP/DELETE/INSERT等危险操作，只允许SELECT查询
- **结果格式化**：将SQL执行结果转为结构化JSON

#### 处理流程

```
用户问题 → Schema构建 → Few-shot示例匹配 → Prompt组装 → LLM调用
    → SQL提取 → 安全校验 → 执行查询 → 结果返回
```

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/ai/nl2sql | POST | 自然语言转SQL查询 |

#### 配置参数

| 参数 | 说明 | 默认值 |
|------|------|--------|
| sql-example-top-k | Few-shot示例数量 | 3 |
| token-budget | Token预算 | 8192 |

### 3.2 InsightService（图表解释与归因分析）

#### 功能描述

提供LLM驱动的图表解释和根因分析能力，帮助用户理解图表数据背后的原因。

#### 核心能力

- **图表解释（explain）**：对图表数据进行自然语言解读
- **归因分析（attribute）**：分析数据变化的根因，定位关键影响因素
- **洞察卡片生成**：生成结构化的洞察描述

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/ai/insights/explain | POST | 图表解释 |
| /api/v1/ai/insights/attribute | POST | 归因分析 |

### 3.3 CopilotService（AI Copilot一站式入口）

#### 功能描述

AI Copilot一站式入口，支持工具循环调用（nl2sql/insight/rag/generate_report），通过SSE流式输出实现多轮对话。

#### 核心能力

- **工具循环**：根据用户意图自动选择并调用合适工具
- **SSE流式输出**：实时流式返回分析结果
- **多轮对话**：维护对话上下文，支持追问和补充
- **工具分发**：通过ToolExecutor分发到各工具服务

#### 工具列表

| 工具名 | 服务 | 说明 |
|--------|------|------|
| nl2sql | Nl2SqlService | 自然语言转SQL |
| insight | InsightService | 图表解释/归因 |
| rag | RagService | 知识库问答 |
| generate_report | ReportInsightService | 报告生成 |

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/ai/copilot/chat | POST | AI Copilot对话 |

### 3.4 ForecastService（预测分析）

#### 功能描述

基于历史数据，使用真实统计算法进行趋势预测和数值预估。

#### 核心能力

- **线性回归预测**：基于Apache Commons Math SimpleRegression
- **置信区间**：95%置信区间计算
- **趋势预判**：基于历史数据的趋势外推
- **预测评估**：R²决定系数、MAE平均绝对误差等指标评估

#### 技术实现

- 预测算法：Apache Commons Math（SimpleRegression）
- 不依赖GPU或深度学习框架，轻量级实现，适合服务端部署
- 评估指标：R²（决定系数）、MAE（平均绝对误差）、95%置信区间

### 3.5 RagService（智能问答/知识库RAG）

#### 功能描述

基于检索增强生成（RAG）技术，实现知识库智能问答。

#### 核心能力

- **向量嵌入**：通过EmbeddingClient将文档转为向量
- **语义检索**：余弦相似度匹配 + top-k检索
- **答案生成**：将检索结果作为上下文，由LLM生成答案
- **知识入库**：支持文档分块、嵌入、存储

#### 处理流程

```
用户问题 → 向量嵌入 → 余弦相似度匹配 → top-k检索
    → 上下文组装 → LLM生成答案 → 返回用户
```

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/ai/rag/ask | POST | 知识库问答 |

#### 配置参数

| 参数 | 说明 | 默认值 |
|------|------|--------|
| rag-top-k | 检索结果数量 | 5 |

### 3.6 ReportInsightService（报告生成）

#### 功能描述

基于LLM生成结构化经营分析报告，将数据查询结果转化为可读的分析报告。

#### 核心能力

- **数据摘要**：自动统计行数并采样前5行数据
- **LLM报告生成**：调用LLM生成包含标题、摘要、分节发现（数据/趋势/风险）、建议的Markdown报告
- **结构化输出**：返回title/sections/content结构化JSON

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| 通过CopilotService工具调用 | generate_report | 生成经营分析报告 |

---

## 四、LLM网关接入层

### 4.1 LlmClient接口

LlmClient是统一的LLM调用抽象，定义核心方法：

```java
public interface LlmClient {
    LlmResponse complete(LlmRequest request);
    Stream<LlmResponse> stream(LlmRequest request);
    ToolCallResult callTool(LlmRequest request, FunctionSpec spec);
    String providerName();
}
```

### 4.2 模型类定义

| 类名 | 说明 |
|------|------|
| LlmRequest | 请求模型（messages/temperature/maxTokens等） |
| LlmResponse | 响应模型（content/finishReason/toolCalls等） |
| ChatMessage | 对话消息（role/content） |
| FunctionSpec | 工具函数定义（name/description/parameters） |
| ToolCallResult | 工具调用结果（toolCallId/content） |

### 4.3 实现类

#### MockLlmClient

- 规则引擎Mock，无API key时自动降级
- 不注册为Spring Bean，由AiConfig根据配置创建
- 用于开发调试和测试

#### ApiLlmClient

- OpenAI-compatible云API传输
- 基于JDK HttpClient + SSE流式输出
- 支持DeepSeek/通义/智谱等国内大模型

#### OllamaLlmClient

- 继承ApiLlmClient
- 对接私有化部署的开源模型
- 端点：/v1/chat/completions

### 4.4 工厂与配置

#### LlmClientFactory

静态工厂，根据AI_PROVIDER环境变量选择实现：

```java
public class LlmClientFactory {
    public static LlmClient create(AiProperties props) {
        return switch (props.getProvider()) {
            case "api" -> new ApiLlmClient(props);
            case "ollama" -> new OllamaLlmClient(props);
            case "mixed" -> new ApiLlmClient(props); // 按需切换
            default -> new MockLlmClient();
        };
    }
}
```

#### AiProperties配置绑定

```java
@ConfigurationProperties(prefix = "sbai.ai")
public class AiProperties {
    private String provider;           // mock|api|ollama|mixed
    private String baseUrl;            // API地址
    private String apiKey;             // API密钥
    private String model;              // 模型名称
    private String embeddingBaseUrl;   // 嵌入模型地址
    private String embeddingModel;     // 嵌入模型名称
    private int timeoutSeconds;        // 超时时间
    private int maxTokens;             // 最大Token数
    private double temperature;        // 温度参数
    private int sqlExampleTopK;        // Few-shot示例数
    private int ragTopK;               // RAG检索数量
    private int tokenBudget;           // Token预算
    private boolean mockEnabled;       // Mock开关
}
```

### 4.5 EmbeddingClient

向量嵌入接口，支持文档和查询的向量化：

```java
public interface EmbeddingClient {
    List<Float> embed(String text);
    String providerName();
}
```

MockEmbeddingClient提供基于规则的伪向量实现，用于开发调试。

### 4.6 Spring配置

```java
@Configuration
public class AiConfig {
    @Bean
    public LlmClient llmClient(AiProperties props) {
        return LlmClientFactory.create(props);
    }
    
    @Bean
    public EmbeddingClient embeddingClient(AiProperties props) {
        return new MockEmbeddingClient();
    }
}
```

---

## 五、数据层与配置

### 5.1 数据库设计

#### t_ai_sql_example（SQL示例表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| tenant_id | BIGINT | 租户ID |
| question | VARCHAR | 用户问题 |
| sql_text | TEXT | SQL语句 |
| created_at | DATETIME | 创建时间 |

#### t_ai_embedding（向量存储表）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| tenant_id | BIGINT | 租户ID |
| source_type | VARCHAR | 来源类型 |
| source_id | BIGINT | 来源ID |
| content | TEXT | 原始内容 |
| embedding | JSON | 向量JSON |
| created_at | DATETIME | 创建时间 |

### 5.2 实体类

| 实体类 | 说明 |
|--------|------|
| AiEmbedding | 向量实体（id/tenantId/sourceType/sourceId/content/embedding/createdAt） |
| RagSearchResult | RAG搜索结果（id/content/source/score） |
| Nl2SqlResult | NL2SQL结果（含error字段） |

### 5.3 配置项（application.yml）

```yaml
sbai:
  ai:
    provider: mock          # mixed | api | ollama | mock
    base-url: ${AI_BASE_URL:https://api.deepseek.com/v1}
    api-key: ${AI_API_KEY:}
    model: ${AI_MODEL:deepseek-chat}
    embedding-base-url: ${AI_EMBEDDING_BASE_URL:http://localhost:11434/v1}
    embedding-model: ${AI_EMBEDDING_MODEL:nomic-embed-text}
    timeout-seconds: 60
    max-tokens: 4096
    temperature: 0.3
    sql-example-top-k: 3
    rag-top-k: 5
    token-budget: 8192
    mock-enabled: true
```

### 5.4 新增依赖

| 依赖 | 版本 | 用途 |
|------|------|------|
| org.apache.commons:commons-math3 | 3.6.1 | 预测算法（SimpleRegression） |
| com.squareup.okhttp3:mockwebserver | 4.12.0 | LLM传输层测试（test scope） |

---

## 六、Prompt工程

### 6.1 PromptTemplateService

通过PromptTemplateService统一管理Prompt模板，支持变量替换：

```java
@Service
public class PromptTemplateService {
    public String getTemplate(String templateType, Map<String, String> variables) {
        String template = loadTemplate(templateType);
        return interpolate(template, variables);
    }
    
    private String interpolate(String template, Map<String, String> variables) {
        String result = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return result;
    }
}
```

### 6.2 预置Prompt模板

| 模板类型 | 用途 | 变量 |
|----------|------|------|
| nl2sql_basic | 基础NL2SQL | schema, question |
| nl2sql_advanced | 复杂NL2SQL（多表） | schema, question, hints |
| chart_explain | 图表解释 | chart_data, chart_type |
| chart_attribute | 归因分析 | chart_data, dimensions |
| rag_answer | 知识库问答 | context, question |
| report_generate | 报告生成 | data_analysis, title |
| copilot_tool | Copilot工具调用 | tool_name, tool_params |

### 6.3 NL2SQL Prompt示例

```
你是一个SQL专家。请根据用户的自然语言问题生成SQL查询。

数据库Schema：
{{schema}}

用户问题：{{question}}

Few-shot示例：
{{examples}}

要求：
- 只返回SQL语句，不要其他内容
- 使用标准SQL语法
- 只允许SELECT查询
```

### 6.4 图表解释Prompt示例

```
你是一个数据可视化专家。请对以下图表数据进行解读：

图表类型：{{chart_type}}
图表数据：{{chart_data}}

请提供：
1. 数据概览：关键统计指标
2. 趋势分析：时间序列趋势
3. 异常发现：异常数据点
4. 分析结论：关键发现
```

### 6.5 Prompt优化策略

- Few-shot Learning：提供SQL示例学习
- Schema上下文：提供完整的数据库Schema
- 安全约束：在Prompt中明确只允许SELECT
- 结构化输出：要求LLM返回指定格式

---

## 七、可解释AI

### 7.1 可解释性需求

- 用户需要理解AI分析结果的原因
- 监管要求AI决策可追溯
- 信任需要透明的分析过程

### 7.2 InsightService实现

#### 图表解释（explain）

通过LLM对图表数据进行自然语言解读，帮助用户理解数据背后的含义。

- **输入**：图表配置（chartConfig）和数据样本（data）
- **处理**：统计行数，采样首尾行数据，组装Prompt调用LLM
- **输出**：3-5条中文洞察，包含数据、趋势、异常、建议

#### 归因分析（attribute）

分析数据变化的根因，定位关键影响因素，计算各维度贡献度。

- **输入**：维度-数值Map
- **处理**：计算各维度绝对值占比，归一化为贡献度
- **输出**：维度名-贡献度Map（Double，总和为1.0）

#### 处理流程

1. 接收图表数据和分析请求
2. 统计数据行数，采样首尾行
3. 组装Prompt模板（chart_explain/chart_attribute）
4. 调用LLM生成解释
5. 结构化输出结果
6. 返回给用户

### 7.3 解释展示格式

- 分析过程：展示分析步骤
- 关键因素：展示影响结果的关键因素
- 置信度：展示分析结果的置信度
- 可视化图表：洞察的可视化展示

---

## 八、AI安全

### 8.1 SQL安全校验

NL2SQL生成的SQL必须通过安全校验才能执行：

- 关键词检查：禁止DROP/DELETE/TRUNCATE/ALTER/CREATE/INSERT/UPDATE等危险操作
- 查询类型限制：只允许SELECT查询
- 语法检查：验证SQL语法正确性
- 表权限检查：验证用户对相关表的访问权限

### 8.2 Prompt注入防护

- 输入验证：验证用户输入的合法性
- Prompt模板隔离：Prompt模板与用户输入分离
- 输出过滤：过滤LLM输出中的敏感信息

### 8.3 API安全

- API Key管理：通过环境变量管理API密钥
- 限流控制：限制API调用频率
- 超时控制：设置合理的请求超时时间
- Mock降级：无API key时自动降级到Mock实现

---

## 九、竞品对标5大功能模块

### 9.1 数据质量评分

#### 功能概述

基于已有QualityRule/QualityResult实体，新增QualityScoreService实现质量评分聚合能力。

#### 核心能力

- **质量评分引擎**：按表/列/数据源聚合质量得分，加权评分算法
- **质量评分卡**：环形图+趋势折线图展示
- **质量告警**：质量告警列表和通知面板

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/governance/quality/scorecard | GET | 质量评分卡 |
| /api/v1/governance/quality/trend | GET | 质量趋势 |
| /api/v1/governance/quality/alerts | GET | 质量告警 |

### 9.2 数据血缘可视化

#### 功能概述

在已有LineageEdge/LineageDao基础上，新增血缘自动发现、列级血缘、影响分析、D3.js可视化。

#### 核心能力

- **血缘自动发现**：LineageDiscoveryService，SQL正则解析器提取表级血缘
- **影响分析**：ImpactAnalysisService，基于BFS算法遍历血缘图
- **D3.js血缘图**：交互式力导向图，支持拖拽、缩放、搜索

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/governance/lineage/{tableId}/impact | GET | 影响分析 |
| /api/v1/governance/lineage/{tableId}/upstream | GET | 上游追溯 |
| /api/v1/governance/lineage/lineage-graph | GET | 完整血缘图 |

### 9.3 GIS地图增强

#### 功能概述

在已有ECharts GeoMap基础上，新增Leaflet集成、地理编码、空间查询。

#### 核心能力

- **Leaflet地图**：GisMap.vue组件，支持多图层（底图/热力图/散点图/聚类图）
- **地理编码**：GeocodingService，调用Nominatim实现地址↔经纬度
- **空间查询**：SpatialQueryService，矩形/圆形范围内数据查询

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/viz/geocoding | POST | 地理编码 |
| /api/v1/viz/reverse-geocoding | POST | 反向地理编码 |
| /api/v1/viz/spatial-query | POST | 空间查询 |

### 9.4 Excel融合增强

#### 功能概述

在已有ExcelImport基础上，新增在线编辑、导出、融合分析、多sheet支持。

#### 核心能力

- **在线Excel编辑器**：Luckysheet集成，支持公式、格式、多人协作
- **Excel导出**：ExcelExportService，模板导出+多sheet导出
- **融合分析**：ExcelFusionService，Excel数据+数据库数据INNER/LEFT JOIN

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/excel/export | POST | 导出Excel |
| /api/v1/excel/template/{templateId} | GET | 下载模板 |
| /api/v1/excel/fusion | POST | 融合查询 |

### 9.5 实时数据能力

#### 功能概述

在已有ETL batch模式基础上，新增WebSocket推送、Kafka集成、实时大屏。

#### 核心能力

- **WebSocket推送**：WebSocketConfig配置STOMP，RealtimeService转发Kafka数据
- **Kafka集成**：KafkaConsumerService消费topic，写入Redis缓存
- **实时大屏**：RealtimeDashboard.vue，WebSocket推送+实时图表

#### API端点

| 端点 | 方法 | 说明 |
|------|------|------|
| /api/v1/realtime/subscribe | POST | 订阅实时更新 |
| /api/v1/realtime/subscribe/{id} | DELETE | 取消订阅 |
| ws://host/ws/realtime | WebSocket | STOMP实时推送 |

---

## 版本历史

| 版本 | 日期 | 变更说明 |
|------|------|----------|
| V1.0 | 2026-07-27 | 初稿，基于理论架构设计（BERT/CRF模型、5个Agent、GPU基础设施） |
| V2.0 | 2026-08-06 | 更新为实际实现：LLM网关架构（LlmClient）、5大业务服务（Nl2SqlService/InsightService/CopilotService/ForecastService/RagService）、自研轻量方案 |
| V2.1 | 2026-08-10 | 新增竞品对标5大功能模块：数据质量评分（QualityScoreService）、数据血缘可视化（LineageDiscoveryService+D3.js）、GIS地图增强（Leaflet+GeocodingService）、Excel融合增强（ExcelExportService+ExcelFusionService）、实时数据能力（WebSocket STOMP+RealtimeService） |


---

## 行业对标分析（基于Top 20 BI工具）

### AI能力对标

| AI维度 | Power BI | Tableau | Qlik | ThoughtSpot | SBAI设计 | 对标分析 |
|--------|----------|---------|------|-------------|---------|---------|
| NL2SQL | Copilot(DAX/SQL) | Tableau Agent | Insight Advisor | Search AI | 多模型NL2SQL | SBAI多模型更灵活 |
| AI模型 | Azure OpenAI | Einstein AI | 有限 | ThoughtSpot AI | 多模型切换 | SBAI多模型领先 |
| Agent | Copilot Agent | Tableau Agent | 有限 | 有限 | 5大Agent | SBAI Agent深度领先 |
| 预测分析 | ✅(Einstein) | ✅(Einstein) | 有限 | 有限 | SimpleRegression | SBAI轻量级预测 |
| RAG | 有限 | 有限 | 有限 | 有限 | ✅(向量检索+LLM) | SBAI RAG为差异化 |
| Prompt管理 | ✅ | ✅ | 有限 | ✅ | ✅(模板化) | 持平 |

### SBAI AI差异化优势

| 差异化维度 | SBAI独特AI设计 | 行业对比 |
|-----------|-------------|---------|
| 5大Agent | BI/AI/数据/ETL/运维Agent | 行业Agent覆盖有限 |
| 多模型切换 | OpenAI/文心/讯飞/开源/Ollama | 行业多为单一模型 |
| RAG知识库 | 向量嵌入+余弦相似度+LLM回答 | 行业RAG能力较少 |
| NL2SQL安全 | SQL注入拦截+白名单+FROM子句校验 | 行业AI安全较少 |
| AI Copilot工具循环 | nl2sql/insight/rag/report工具链 | 行业工具循环较少 |
| 轻量级预测 | SimpleRegression无需GPU | 行业预测多依赖GPU |

