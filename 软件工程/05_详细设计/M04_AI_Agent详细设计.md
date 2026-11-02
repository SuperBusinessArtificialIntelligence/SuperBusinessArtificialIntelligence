---
编号: SBAI-DD-004
版本: V2.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# M04 AI Agent详细设计

## 1. 模块概述

AI Agent是SBAI平台的智能核心，包含5个专用AI业务服务：Nl2SqlService（自然语言转SQL）、InsightService（图表解释/归因分析）、CopilotService（AI Copilot一站式入口）、ForecastService（预测分析）、RagService（知识库RAG）。核心能力包括LLM网关接入（LlmClient）、Prompt工程（PromptTemplateService）、多轮对话管理和可解释AI。采用自研轻量LLM网关架构（不引入LangChain4j/Spring AI），支持DeepSeek/通义/智谱等国内大模型API和Ollama私有化部署。

---

## 2. 整体架构

```
┌──────────────────────────────────────────────────────────────────────────┐
│                              AI Agent                                     │
├──────────────────────────────────────────────────────────────────────────┤
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐     │
│  │ Nl2Sql   │ │ Insight  │ │ Copilot  │ │ Forecast │ │ RAG      │     │
│  │ Service  │ │ Service  │ │ Service  │ │ Service  │ │ Service  │     │
│  └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘     │
│       │             │             │             │             │           │
│  ┌────▼─────────────▼─────────────▼─────────────▼─────────────▼───────┐ │
│  │              LlmClient（LLM网关）                                    │ │
│  ├───────────────────────────────────────────────────────────────────┤ │
│  │              PromptTemplateService（模板引擎）                      │ │
│  ├───────────────────────────────────────────────────────────────────┤ │
│  │              LlmClientFactory（模型路由器）                         │ │
│  ├───────────────────────────────────────────────────────────────────┤ │
│  │              EmbeddingClient（向量嵌入）                            │ │
│  └───────────────────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────────────────┘
```

---

## 3. LLM网关接入层（LlmClient）

### 3.1 LlmClient接口

```java
public interface LlmClient {
    LlmResponse complete(LlmRequest request);
    void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete);
    ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools);
    String providerName();
}
```

### 3.2 MockLlmClient

```java
public class MockLlmClient implements LlmClient {
    
    @Override
    public LlmResponse complete(LlmRequest request) {
        LlmResponse resp = new LlmResponse();
        String content = "（Mock 模式）基于规则分析：整体业务健康度良好，过去3个月平均增长率约12.5%。";
        resp.setContent(content);
        resp.setToolCall(false);
        return resp;
    }
    
    @Override
    public void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete) {
        String text = complete(request).getContent();
        for (char c : text.toCharArray()) {
            onToken.accept(String.valueOf(c));
        }
        onComplete.accept(complete(request));
    }
    
    @Override
    public ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools) {
        return new ToolCallResult("", "", true);
    }
    
    @Override
    public String providerName() { return "mock"; }
}
```

### 3.3 ApiLlmClient

```java
public class ApiLlmClient implements LlmClient {
    private final AiProperties props;
    private final HttpClient httpClient;
    
    @Override
    public LlmResponse complete(LlmRequest request) {
        // 1. 构建OpenAI-compatible请求
        HttpRequest httpRequest = buildRequest(request);
        
        // 2. 发送请求
        HttpResponse<String> response = httpClient.send(httpRequest);
        
        // 3. 解析响应
        return parseResponse(response.body());
    }
    
    @Override
    public Stream<LlmResponse> stream(LlmRequest request) {
        // SSE流式输出
        HttpRequest httpRequest = buildStreamRequest(request);
        return sseStream(httpRequest);
    }
    
    @Override
    public String providerName() {
        return "api";
    }
}
```

### 3.4 OllamaLlmClient

```java
public class OllamaLlmClient extends ApiLlmClient {
    
    public OllamaLlmClient(AiProperties props) {
        super(props);
    }
    
    @Override
    public String providerName() {
        return "ollama";
    }
    
    // 使用/v1/chat/completions端点对接Ollama
}
```

### 3.5 LlmClientFactory

```java
public class LlmClientFactory {
    public static LlmClient create(AiProperties props) {
        return switch (props.getProvider()) {
            case "api" -> new ApiLlmClient(props);
            case "ollama" -> new OllamaLlmClient(props);
            case "mixed" -> new ApiLlmClient(props);
            default -> new MockLlmClient();
        };
    }
}
```

---

## 4. Nl2SqlService（NL2SQL服务）

### 4.1 服务流程

```
用户问题
    │
    ▼
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ Schema   │───▶│ Few-shot │───▶│ Prompt   │───▶│ LLM调用  │
│ 构建     │    │ 示例匹配 │    │ 组装     │    │          │
└──────────┘    └──────────┘    └──────────┘    └──────────┘
                                                       │
                                                       ▼
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ 结果返回 │◀───│ SQL执行  │◀───│ 安全校验 │◀───│ SQL提取  │
│          │    │          │    │          │    │          │
└──────────┘    └──────────┘    └──────────┘    └──────────┘
```

### 4.2 Schema构建

```java
@Service
public class Nl2SqlService {
    
    private final LlmClient llmClient;
    private final PromptTemplateService promptService;
    private final AiEmbeddingDao embeddingDao;
    
    public Nl2SqlResult convert(String question, Long datasourceId) {
        // 1. 获取数据源Schema
        String schema = buildSchemaContext(datasourceId);
        
        // 2. 匹配Few-shot示例
        List<String> examples = matchExamples(question, datasourceId);
        
        // 3. 组装Prompt
        Map<String, String> vars = Map.of(
            "schema", schema,
            "question", question,
            "examples", String.join("\n", examples)
        );
        String prompt = promptService.getTemplate("nl2sql_basic", vars);
        
        // 4. 调用LLM生成SQL
        LlmRequest request = new LlmRequest(List.of(
            new ChatMessage("system", "你是一个SQL专家。"),
            new ChatMessage("user", prompt)
        ));
        LlmResponse response = llmClient.complete(request);
        
        // 5. 提取SQL
        String sql = extractSql(response.getContent());
        
        // 6. 安全校验
        if (!validateSql(sql)) {
            return Nl2SqlResult.error("SQL包含危险操作或语法错误");
        }
        
        // 7. 执行查询
        List<Map<String, Object>> results = executeQuery(sql, datasourceId);
        
        return new Nl2SqlResult(sql, results, null);
    }
}
```

### 4.3 Few-shot示例匹配

```java
private List<String> matchExamples(String question, Long datasourceId) {
    // 1. 获取该数据源的历史SQL示例
    List<SqlExample> examples = embeddingDao.getExamples(datasourceId);
    
    // 2. 基于语义相似度匹配top-k
    return examples.stream()
        .filter(e -> similarity(e.getQuestion(), question) > threshold)
        .limit(props.getSqlExampleTopK())
        .map(e -> String.format("问题: %s\nSQL: %s", e.getQuestion(), e.getSqlText()))
        .toList();
}
```

### 4.4 SQL安全校验

```java
private static final List<String> FORBIDDEN_KEYWORDS = List.of(
    "DROP", "DELETE", "TRUNCATE", "ALTER", "CREATE", "INSERT", "UPDATE",
    "GRANT", "REVOKE", "EXEC", "EXECUTE"
);

private boolean validateSql(String sql) {
    String upper = sql.trim().toUpperCase();
    
    // 1. 关键词检查
    for (String keyword : FORBIDDEN_KEYWORDS) {
        if (upper.contains(keyword)) return false;
    }
    
    // 2. 只允许SELECT
    if (!upper.startsWith("SELECT")) return false;
    
    // 3. 语法检查
    return isValidSyntax(sql);
}
```

---

## 5. Prompt工程

### 5.1 PromptTemplateService

```java
@Service
public class PromptTemplateService {
    
    private final Map<String, String> templates = new HashMap<>();
    
    @PostConstruct
    public void init() {
        templates.put("nl2sql_basic", NL2SQL_BASIC);
        templates.put("nl2sql_advanced", NL2SQL_ADVANCED);
        templates.put("chart_explain", CHART_EXPLAIN);
        templates.put("chart_attribute", CHART_ATTRIBUTE);
        templates.put("rag_answer", RAG_ANSWER);
        templates.put("copilot_tool", COPILOT_TOOL);
    }
    
    public String getTemplate(String templateType, Map<String, String> variables) {
        String template = templates.get(templateType);
        if (template == null) throw new IllegalArgumentException("Unknown template: " + templateType);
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

### 5.2 预置Prompt模板

| 模板类型 | 用途 | 变量 |
|----------|------|------|
| nl2sql_basic | 基础NL2SQL | schema, question, examples |
| nl2sql_advanced | 复杂NL2SQL（多表） | schema, question, hints, examples |
| chart_explain | 图表解释 | chart_data, chart_type |
| chart_attribute | 归因分析 | chart_data, dimensions |
| rag_answer | 知识库问答 | context, question |
| report_generate | 报告生成 | data_analysis, title |
| copilot_tool | Copilot工具调用 | tool_name, tool_params |

### 5.3 模板内容示例

#### NL2SQL Basic

```java
private static final String NL2SQL_BASIC = """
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
""";
```

#### 图表解释

```java
private static final String CHART_EXPLAIN = """
你是一个数据可视化专家。请对以下图表数据进行解读：

图表类型：{{chart_type}}
图表数据：{{chart_data}}

请提供：
1. 数据概览：关键统计指标
2. 趋势分析：时间序列趋势
3. 异常发现：异常数据点
4. 分析结论：关键发现
""";
```

---

## 6. CopilotService（多轮对话与工具调用）

### 6.1 服务架构

```java
@Service
public class CopilotService {
    
    private final ToolExecutor toolExecutor;
    private final LlmClient llmClient;
    private static final int MAX_ROUNDS = 5;
    
    public List<Map<String, Object>> chat(String question, Long datasourceId, Long tenantId) {
        List<Map<String, Object>> blocks = new ArrayList<>();
        List<ChatMessage> history = new ArrayList<>();
        history.add(new ChatMessage("user", question));
        
        LlmRequest req = new LlmRequest();
        req.setSystemPrompt("你是 SBAI 数据分析助手。根据用户问题，选择并调用工具完成分析。工具：nl2sql(自然语言转SQL查询)、insight(图表洞察)、rag(知识库问答)、generate_report(生成经营分析报告)。工具结果会以 tool 消息回填，请基于结果给出最终中文回答。");
        req.setTools(buildToolSpecs());
        req.setMessages(history);
        
        for (int round = 0; round < MAX_ROUNDS; round++) {
            LlmResponse resp = llmClient.complete(req);
            if (Boolean.TRUE.equals(resp.getToolCall())) {
                String toolResult = toolExecutor.execute(resp.getToolName(), resp.getToolArguments(), datasourceId, tenantId);
                history.add(new ChatMessage("tool", toolResult));
                blocks.add(Map.of("type", "tool", "data", Map.of("name", resp.getToolName(), "result", toolResult)));
                req.setMessages(history);
            } else {
                blocks.add(Map.of("type", "text", "data", resp.getContent()));
                return blocks;
            }
        }
        blocks.add(Map.of("type", "text", "data", "已达最大轮数，请细化问题。"));
        return blocks;
    }
}
```

### 6.2 工具分发（ToolExecutor）

```java
@Component
public class ToolExecutor {
    
    private final Nl2SqlService nl2SqlService;
    private final InsightService insightService;
    private final RagService ragService;
    private final ReportInsightService reportInsightService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    public String execute(String toolName, String argsJson, Long datasourceId, Long tenantId) {
        try {
            switch (toolName) {
                case "nl2sql":
                    Map<String, Object> nlArgs = objectMapper.readValue(argsJson, Map.class);
                    var result = nl2SqlService.execute(datasourceId, tenantId,
                            nlArgs.get("question") == null ? "" : nlArgs.get("question").toString());
                    if (result.getError() != null) return objectMapper.writeValueAsString(Map.of("error", result.getError()));
                    return objectMapper.writeValueAsString(Map.of(
                            "sql", result.getSql(),
                            "rows", result.getRows().size(),
                            "sample", result.getRows().isEmpty() ? List.of() : result.getRows().get(0)));
                case "insight":
                    Map<String, Object> cfg = objectMapper.readValue(argsJson, Map.class);
                    List<Map<String, Object>> data = (List<Map<String, Object>>) cfg.getOrDefault("data", List.of());
                    return insightService.explain(cfg, data);
                case "rag":
                    Map<String, Object> ragArgs = objectMapper.readValue(argsJson, Map.class);
                    Map<String, Object> ans = ragService.answer(
                            ragArgs.get("question") == null ? "" : ragArgs.get("question").toString(), tenantId);
                    return objectMapper.writeValueAsString(ans);
                case "generate_report":
                    Map<String, Object> reportArgs = objectMapper.readValue(argsJson, Map.class);
                    String question = reportArgs.get("question") == null ? "" : reportArgs.get("question").toString();
                    List<Map<String, Object>> rows = (List<Map<String, Object>>) reportArgs.getOrDefault("data", List.of());
                    return objectMapper.writeValueAsString(reportInsightService.generate(question, rows, tenantId));
                default:
                    return objectMapper.writeValueAsString(Map.of("error", "未知工具 " + toolName));
            }
        } catch (Exception e) {
            return objectMapper.writeValueAsString(Map.of("error", e.getMessage() == null ? "unknown error" : e.getMessage()));
        }
    }
}
```

### 6.3 输出结构

- 返回 `List<Map<String, Object>>`，每个元素为一个block
- block类型：`text`（最终回答）或 `tool`（工具调用结果）
- 支持多轮工具循环调用（最多5轮）

### 6.4 对话上下文管理

```java
@Data
public class ChatSession {
    private String sessionId;
    private Long userId;
    private Long tenantId;
    private Long datasourceId;
    private List<ChatMessage> messages;
    private Long createdAt;
    private Long updatedAt;
}
```

---

## 7. InsightService（可解释AI）

### 7.1 图表解释

```java
@Service
public class InsightService {
    
    private final LlmClient llmClient;
    
    public String explain(Map<String, Object> chartConfig, List<Map<String, Object>> data) {
        StringBuilder stats = new StringBuilder();
        if (data != null && !data.isEmpty()) {
            stats.append("数据量 ").append(data.size()).append(" 行\n");
            if (data.size() >= 2) {
                stats.append("首行 ").append(data.get(0)).append("\n");
                stats.append("末行 ").append(data.get(data.size() - 1)).append("\n");
            }
        }
        LlmRequest req = new LlmRequest();
        req.setSystemPrompt("你是 BI 数据分析专家。请基于图表信息和数据样本，用中文输出 3-5 条洞察，每条一行，包含数据、趋势、异常、建议。");
        req.setMessages(List.of(new ChatMessage("user",
                "图表配置：" + chartConfig + "\n数据样本：\n" + stats)));
        LlmResponse resp = llmClient.complete(req);
        return resp.getContent();
    }
}
```

### 7.2 归因分析

```java
public Map<String, Double> attribute(Map<String, Object> data) {
    Map<String, Double> result = new LinkedHashMap<>();
    if (data == null || data.isEmpty()) return result;
    double total = 0;
    for (Object v : data.values()) {
        if (v instanceof Number n) total += Math.abs(n.doubleValue());
    }
    if (total == 0) {
        data.forEach((k, v) -> result.put(k, v instanceof Number n ? Math.abs(n.doubleValue()) : 0.0));
        return result;
    }
    for (Map.Entry<String, Object> e : data.entrySet()) {
        if (e.getValue() instanceof Number n) {
            result.put(e.getKey(), Math.round(Math.abs(n.doubleValue()) / total * 1000) / 1000.0);
        }
    }
    return result;
}
```

### 7.3 解释展示格式

- 分析过程：展示分析步骤
- 关键因素：展示影响结果的关键因素
- 置信度：展示分析结果的置信度
- 可视化图表：洞察的可视化展示

---

## 8. 模型调用链路

```
用户输入 → AI Controller → 业务服务 → LlmClientFactory
                                        │
                                        ▼
              ┌─────────────────────────────────────┐
              │        LlmClientFactory              │
              │  根据AI_PROVIDER选择实现               │
              │  ┌────────┐ ┌────────┐ ┌────────┐  │
              │  │  Mock  │ │  API   │ │ Ollama │  │
              │  └────────┘ └────────┘ └────────┘  │
              └─────────────────────────────────────┘
                                        │
                                        ▼
              LLM调用 → PromptTemplateService → 返回结果
```

---

## 9. 性能指标

| 指标 | 目标值 | 说明 |
|------|--------|------|
| 后端测试通过率 | 149/150 | 1个pre-existing Mockito/Java 26兼容问题 |
| 前端lint | 0 new errors | 40个pre-existing unused vars |
| 前端build | OK | 构建成功 |
| 并发会话数 | 100+ | 同时在线 |
| Mock响应时间 | < 100ms | 无LLM调用 |
| API响应时间 | 取决于LLM | 含网络传输 |
| 多轮对话上下文 | 20轮 | 上下文不丢失 |

---

## 10. 竞品对标模块扩展说明

### 10.1 数据质量评分模块

新增 `QualityScoreService`，按表/列/数据源聚合质量得分。质量评分 = Σ(规则得分 × 权重) / Σ权重，其中规则得分 = passRate × 100，严重度权重：CRITICAL=1.0, HIGH=0.8, MEDIUM=0.5, LOW=0.2。

前端Quality.vue增加评分卡展示（环形图 + 趋势折线图）和告警通知面板。

### 10.2 数据血缘可视化模块

新增 `LineageDiscoveryService`（SQL正则解析器）在ETL任务执行时自动记录血缘。新增 `ImpactAnalysisService` 基于BFS算法遍历血缘图进行影响分析。

前端使用D3.js绘制交互式血缘图（force-directed graph），支持节点拖拽、缩放、点击展开、列级血缘展示。

### 10.3 GIS地图增强模块

前端新增 `GisMap.vue` 组件，基于Leaflet实现GIS地图，支持底图、热力图、散点图、聚类图、行政区域图层。

新增后端 `GeocodingService`（调用Nominatim）实现地址↔经纬度转换。新增 `SpatialQueryService` 支持矩形/圆形范围内数据查询。

### 10.4 Excel融合增强模块

前端集成Luckysheet开源在线表格，支持公式、格式、图表、多人协作。

新增 `ExcelExportService` 支持查询结果→Excel文件（模板导出+多sheet）。新增 `ExcelFusionService` 支持Excel数据+数据库数据INNER/LEFT JOIN融合查询。

### 10.5 实时数据能力模块

新增 `WebSocketConfig` 配置STOMP over WebSocket。新增 `RealtimeService` 订阅Kafka topic并转发到WebSocket客户端。新增 `KafkaConsumerService` 消费Kafka topic数据，写入Redis缓存。

前端新增 `RealtimeDashboard.vue` 实时大屏组件，支持自动刷新（WebSocket推送或轮询）、实时指标卡片、实时图表（ECharts动态更新）。

---

## 版本历史

| 版本 | 日期 | 变更说明 |
|------|------|----------|
| V1.0 | 2026-07-27 | 初稿，基于理论架构（IntentRecognizer/EntityExtractor/SchemaMatcher/BERT/CRF） |
| V2.0 | 2026-08-06 | 更新为实际实现：LlmClient网关架构、Nl2SqlService流程、CopilotService工具循环、InsightService解释归因、实际测试结果 |
| V2.1 | 2026-08-10 | 新增竞品对标模块扩展说明：数据质量评分、数据血缘可视化（D3.js）、GIS地图增强（Leaflet）、Excel融合增强、实时数据能力（WebSocket+Kafka） |

---

## 行业对标分析（基于Top 20 BI工具）

> 参考文档：全球Top20+中国Top5_BI工具综合分析报告

### AI Agent行业对比

| 对标维度 | 行业标杆（Top 20） | SBAI目标 | 差距分析 | 改进措施 |
|---------|-------------------|---------|---------|---------|
| NL2SQL | Power BI Copilot（DAX/SQL），Tableau Agent，ThoughtSpot Search AI | 多模型NL2SQL | SBAI需达到行业领先 | 优化NL2SQL准确率>85% |
| AI模型 | Power BI Azure OpenAI，Tableau Einstein AI，ThoughtSpot AI | 多模型切换 | SBAI支持多模型 | 保持当前多模型架构 |
| Agent架构 | Power BI Copilot Agent，Tableau Agent，SBAI 5大Agent | 5大Agent | SBAI需达到行业领先 | 优化5大Agent协作机制 |
| Prompt工程 | Power BI/Tableau/Looker均支持 | Prompt模板管理 | 与行业一致 | 保持当前Prompt管理 |
| 归因分析 | Power BI（有限），Qlik（支持），FineBI（支持） | 归因分析 | SBAI需达到Qlik水平 | 增强归因分析能力 |
| 预测分析 | Power BI Einstein，Tableau Einstein，BigQuery ML | 预测分析 | SBAI需达到Power BI水平 | 增强预测算法准确性 |

### 行业最佳实践借鉴

1. **Power BI Copilot Agent**：微软Copilot提供Agent级AI助手，支持自然语言生成报告，SBAI应参考其Agent架构
2. **Tableau Agent对话式分析**：Tableau Agent提供对话式分析体验，SBAI应优化多轮对话上下文管理
3. **ThoughtSpot Sage搜索驱动分析**：ThoughtSpot通过搜索驱动分析实现AI-first体验，SBAI应优化NL2SQL搜索体验

### SBAI差异化优势

- **5大AI Agent架构**：SBAI的5大Agent（BI/AI/数据/ETL/运维），比Power BI/Tableau的单一AI助手更深层
- **多模型支持**：SBAI支持DeepSeek/通义/智谱/Ollama多模型，优于仅支持单一模型的竞品
- **自研LLM网关**：SBAI自研轻量LLM网关（不依赖LangChain4j），架构更轻量可控
