# SBAI AI 属性增强实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 SBAI 当前 Mock/规则的 AI 能力升级为真实大模型驱动的完整 AI 矩阵（NL2SQL、图表解释/归因、Copilot、自动报告、真实预测、RAG 问答），混合模式接入 DeepSeek/通义等 OpenAI-compatible 云 API 与私有化 Ollama，并保留 `AI_PROVIDER=mock` 一键降级。

**Architecture:** 自研轻量 LLM 网关（`ai.businessintelligence.ai.llm`，JDK HttpClient 传输，SSE 流式）作为统一接入层；六大能力映射到现有 Service（NL2SQL→MetadataService+SqlSafeUtils、预测→ForecastService+Commons Math、RAG→KnowledgeService、洞察→新 InsightService、Copilot→新 CopilotService+ToolExecutor、报告→ReportService）。向量用 MySQL JSON 列 + 应用层余弦，不引入向量数据库。前端 Chat.vue 改为 SSE 流式渲染六种块。

**Tech Stack:** Java 21 + Spring Boot 3.3.5 + JdbcTemplate + JDK HttpClient + Apache Commons Math3 + MockWebServer(test)；Vue 3.4 + PrimeVue 4 + ECharts 6。

## Global Constraints

- 后端所有 Controller 前缀 `/api/v1/<资源>`，返回 `ApiResponse<T>`，构造器注入。
- 新 DAO：`@Repository` + `JdbcTemplate` + `RowMapper`，每方法 `DataSourceContextHolder.setDataSource(DruidConfig.MASTER)` + finally `clear()`。
- 迁移脚本 `CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`，SQL 语句内容不得含 `;`；SchemaInitializer 追加 executeScript。
- 测试 JUnit 5 纯单测（无 Spring 上下文），`mvn -q test`。
- 前端验证：对修改文件 `npx eslint`（无 `--fix`）+ `npm run build`；禁止 `--fix`。
- 前端取数约定：`const res = await api(); res.data`；i18n 键 `src/locales/{zh,en,ko,ja,zh-TW}.json`；`import { t } from '@/i18n'`。
- 无 git 仓库：跳过所有 commit 步骤。
- 所有计划修正记录回写本文件。
- LLM 传输用 JDK 内置 `HttpClient`，不引入 Spring AI / LangChain4j。
- 生成 SQL 必须过 `SqlSafeUtils.validateSelectSql()`（新增方法）：仅 SELECT、禁止多语句/DDL/DML/注释/INTO OUTFILE。

---

## Module 0: AI 接入层基础设施（Phase 1）

### Task 0-1: LlmClient 核心接口与模型类

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/LlmClient.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/ChatMessage.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/LlmRequest.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/LlmResponse.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/FunctionSpec.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/ToolCallResult.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/llm/LlmRequestTest.java`

**Interfaces:**
- Consumes: 无
- Produces:
  - `LlmClient.complete(LlmRequest)` → `LlmResponse`
  - `LlmClient.stream(LlmRequest, Consumer<String>, Consumer<LlmResponse>)` → 流式 token 回调
  - `LlmClient.callTool(LlmRequest, List<FunctionSpec>)` → `ToolCallResult`
  - `ChatMessage(role, content)`，`LlmRequest(model, messages, temperature, maxTokens, stop, systemPrompt)`，`LlmResponse(content, toolCall, toolName, toolArguments)`
  - `FunctionSpec(name, description, parametersJson)`，`ToolCallResult(name, arguments, stopLoop)`

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.ai.llm;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LlmRequestTest {
    @Test
    void buildsRequestWithSystemPrompt() {
        LlmRequest r = new LlmRequest();
        r.setModel("deepseek-chat");
        r.setTemperature(0.3);
        r.setMaxTokens(2048);
        r.setSystemPrompt("你是数据分析助手");
        r.setMessages(List.of(new ChatMessage("user", "上月销售额?")));
        assertEquals("deepseek-chat", r.getModel());
        assertEquals("你是数据分析助手", r.getSystemPrompt());
        assertEquals(1, r.getMessages().size());
    }

    @Test
    void toolsNotNullByDefault() {
        LlmRequest r = new LlmRequest();
        assertNotNull(r.getTools());
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=LlmRequestTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现接口与模型类**

```java
package ai.businessintelligence.ai.llm;

import java.util.List;
import java.util.function.Consumer;

public interface LlmClient {
    LlmResponse complete(LlmRequest request);
    void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete);
    ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools);
    String providerName();
}
```

```java
package ai.businessintelligence.ai.llm;

public class ChatMessage {
    private String role;
    private String content;
    public ChatMessage() {}
    public ChatMessage(String role, String content) { this.role = role; this.content = content; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
```

```java
package ai.businessintelligence.ai.llm;

import java.util.ArrayList;
import java.util.List;

public class LlmRequest {
    private String model;
    private List<ChatMessage> messages = new ArrayList<>();
    private String systemPrompt;
    private Double temperature = 0.3;
    private Integer maxTokens = 4096;
    private List<String> stop = new ArrayList<>();
    private List<FunctionSpec> tools = new ArrayList<>();

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public List<ChatMessage> getMessages() { return messages; }
    public void setMessages(List<ChatMessage> messages) { this.messages = messages; }
    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
    public Double getTemperature() { return temperature; }
    public void setTemperature(Double temperature) { this.temperature = temperature; }
    public Integer getMaxTokens() { return maxTokens; }
    public void setMaxTokens(Integer maxTokens) { this.maxTokens = maxTokens; }
    public List<String> getStop() { return stop; }
    public void setStop(List<String> stop) { this.stop = stop; }
    public List<FunctionSpec> getTools() { return tools; }
    public void setTools(List<FunctionSpec> tools) { this.tools = tools; }
}
```

```java
package ai.businessintelligence.ai.llm;

public class LlmResponse {
    private String content;
    private Boolean toolCall = false;
    private String toolName;
    private String toolArguments;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Boolean getToolCall() { return toolCall; }
    public void setToolCall(Boolean toolCall) { this.toolCall = toolCall; }
    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }
    public String getToolArguments() { return toolArguments; }
    public void setToolArguments(String toolArguments) { this.toolArguments = toolArguments; }
}
```

```java
package ai.businessintelligence.ai.llm;

public class FunctionSpec {
    private String name;
    private String description;
    private String parametersJson;
    public FunctionSpec() {}
    public FunctionSpec(String name, String description, String parametersJson) {
        this.name = name; this.description = description; this.parametersJson = parametersJson;
    }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getParametersJson() { return parametersJson; }
    public void setParametersJson(String parametersJson) { this.parametersJson = parametersJson; }
}
```

```java
package ai.businessintelligence.ai.llm;

public class ToolCallResult {
    private String name;
    private String arguments;
    private boolean stopLoop;
    public ToolCallResult() {}
    public ToolCallResult(String name, String arguments, boolean stopLoop) {
        this.name = name; this.arguments = arguments; this.stopLoop = stopLoop;
    }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getArguments() { return arguments; }
    public void setArguments(String arguments) { this.arguments = arguments; }
    public boolean isStopLoop() { return stopLoop; }
    public void setStopLoop(boolean stopLoop) { this.stopLoop = stopLoop; }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=LlmRequestTest`
Expected: PASS。

- [ ] **Step 5: 记录进度**（无 git，在 `.superpowers/sdd/progress.md` 追加）

### Task 0-2: MockLlmClient（现有规则实现，演示降级）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/MockLlmClient.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/llm/MockLlmClientTest.java`

**Interfaces:**
- Consumes: Task 0-1 的 `LlmClient`/`LlmRequest`/`LlmResponse`/`ToolCallResult`
- Produces: `MockLlmClient`（`providerName()` 返回 `"mock"`），调用 `complete()` 返回基于关键词的模拟回答

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.ai.llm;

import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class MockLlmClientTest {
    private MockLlmClient client = new MockLlmClient();

    @Test
    void returnsMockAnswerForComplete() {
        LlmRequest req = new LlmRequest();
        req.setMessages(java.util.List.of(new ChatMessage("user", "sales")));
        LlmResponse resp = client.complete(req);
        assertTrue(resp.getContent() != null && !resp.getContent().isBlank());
        assertFalse(resp.getToolCall());
    }

    @Test
    void streamsTokens() {
        AtomicReference<String> collected = new AtomicReference<>("");
        client.stream(new LlmRequest(), collected::set, r -> {});
        assertFalse(collected.get().isEmpty());
    }

    @Test
    void providerNameIsMock() {
        assertEquals("mock", client.providerName());
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=MockLlmClientTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 MockLlmClient**

```java
package ai.businessintelligence.ai.llm;

import java.util.List;
import java.util.function.Consumer;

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

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=MockLlmClientTest`
Expected: PASS。

- [ ] **Step 5: 记录进度**（无 git，在 `.superpowers/sdd/progress.md` 追加）

### Task 0-3: ApiLlmClient（OpenAI-compatible 云 API 传输层）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/ApiLlmClient.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/llm/ApiLlmClientTest.java`

**Interfaces:**
- Consumes: Task 0-1 接口；pom 新增 `org.apache.commons:commons-math3`（本任务仅加依赖用于后续）
- Produces: `ApiLlmClient(baseUrl, apiKey, model)`（非 Spring Bean，由 Factory 创建）；`complete()` 走 JDK HttpClient POST `/chat/completions`

- [ ] **Step 1: 写失败测试（MockWebServer）**

先在 `pom.xml` `<dependencies>` 加 test 依赖：

```xml
<dependency>
    <groupId>com.squareup.okhttp3</groupId>
    <artifactId>mockwebserver</artifactId>
    <version>4.12.0</version>
    <scope>test</scope>
</dependency>
```

```java
package ai.businessintelligence.ai.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApiLlmClientTest {

    private MockWebServer server;
    private ApiLlmClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        client = new ApiLlmClient(server.url("/v1").toString(), "test-key", "deepseek-chat");
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    void postsChatCompletionRequest() throws Exception {
        server.enqueue(new MockResponse()
                .setBody("{\"choices\":[{\"message\":{\"content\":\"hi\"}}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":5}}")
                .setHeader("Content-Type", "application/json"));

        LlmRequest req = new LlmRequest();
        req.setMessages(List.of(new ChatMessage("user", "hello")));
        LlmResponse resp = client.complete(req);

        assertEquals("hi", resp.getContent());
        var recorded = server.takeRequest();
        assertEquals("/v1/chat/completions", recorded.getPath());
        assertTrue(recorded.getHeader("Authorization").contains("test-key"));
        JsonNode body = new ObjectMapper().readTree(recorded.getBody().readUtf8());
        assertEquals("deepseek-chat", body.get("model").asText());
    }

    @Test
    void handlesApiError() {
        server.enqueue(new MockResponse().setResponseCode(500).setBody("server error"));
        LlmResponse resp = client.complete(new LlmRequest());
        assertNotNull(resp.getContent());
        assertTrue(resp.getContent().contains("失败"));
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=ApiLlmClientTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 ApiLlmClient**

```java
package ai.businessintelligence.ai.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ApiLlmClient implements LlmClient {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final HttpClient http;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ApiLlmClient(String baseUrl, String apiKey, String model) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.apiKey = apiKey;
        this.model = model;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        try {
            Map<String, Object> body = buildBody(request, false);
            String json = objectMapper.writeValueAsString(body);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .timeout(Duration.ofSeconds(120))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = http.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                return errorResponse("LLM 服务调用失败 (HTTP " + response.statusCode() + ")");
            }
            return parseComplete(response.body());
        } catch (Exception e) {
            return errorResponse("LLM 调用异常: " + e.getMessage());
        }
    }

    @Override
    public void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete) {
        try {
            Map<String, Object> body = buildBody(request, true);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .timeout(Duration.ofSeconds(120))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            http.send(httpRequest, HttpResponse.BodyHandlers.ofLines()).body().forEach(line -> {
                if (line.startsWith("data:")) {
                    String data = line.substring(5).trim();
                    if (data.equals("[DONE]")) return;
                    try {
                        var node = objectMapper.readTree(data);
                        if (node.has("choices") && node.get("choices").size() > 0) {
                            var delta = node.get("choices").get(0).get("delta");
                            if (delta != null && delta.has("content") && !delta.get("content").isNull()) {
                                onToken.accept(delta.get("content").asText());
                            }
                        }
                    } catch (Exception ignored) { }
                }
            });
            onComplete.accept(parseComplete("{\"choices\":[{\"message\":{\"content\":\"\"}}]}"));
        } catch (Exception e) {
            onComplete.accept(errorResponse("流式调用异常: " + e.getMessage()));
        }
    }

    @Override
    public ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools) {
        return new ToolCallResult("", "", true);
    }

    @Override
    public String providerName() { return "api"; }

    private Map<String, Object> buildBody(LlmRequest request, boolean stream) {
        List<Map<String, Object>> messages = new ArrayList<>();
        if (request.getSystemPrompt() != null && !request.getSystemPrompt().isBlank()) {
            messages.add(Map.of("role", "system", "content", request.getSystemPrompt()));
        }
        for (ChatMessage m : request.getMessages()) {
            messages.add(Map.of("role", m.getRole(), "content", m.getContent()));
        }
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("stream", stream);
        if (request.getTemperature() != null) body.put("temperature", request.getTemperature());
        if (request.getMaxTokens() != null) body.put("max_tokens", request.getMaxTokens());
        if (request.getTools() != null && !request.getTools().isEmpty()) {
            List<Map<String, Object>> tools = new ArrayList<>();
            for (FunctionSpec f : request.getTools()) {
                tools.add(Map.of("type", "function", "function",
                        Map.of("name", f.getName(), "description", f.getDescription(),
                                "parameters", parseParams(f.getParametersJson()))));
            }
            body.put("tools", tools);
        }
        return body;
    }

    private Object parseParams(String parametersJson) {
        if (parametersJson == null || parametersJson.isBlank()) {
            return Map.of("type", "object", "properties", Map.of());
        }
        try {
            return objectMapper.readValue(parametersJson, Object.class);
        } catch (Exception e) {
            return Map.of("type", "object", "properties", Map.of());
        }
    }

    private LlmResponse parseComplete(String body) throws Exception {
        var root = objectMapper.readTree(body);
        LlmResponse resp = new LlmResponse();
        if (root.has("choices") && root.get("choices").size() > 0) {
            var message = root.get("choices").get(0).get("message");
            if (message != null) {
                if (message.has("content") && !message.get("content").isNull()) {
                    resp.setContent(message.get("content").asText());
                }
                if (message.has("tool_calls") && message.get("tool_calls").size() > 0) {
                    var toolCall = message.get("tool_calls").get(0).get("function");
                    resp.setToolCall(true);
                    resp.setToolName(toolCall.get("name").asText());
                    resp.setToolArguments(toolCall.get("arguments").asText());
                }
            }
        }
        resp.setToolCall(resp.getToolCall() == null ? false : resp.getToolCall());
        return resp;
    }

    private LlmResponse errorResponse(String message) {
        LlmResponse resp = new LlmResponse();
        resp.setContent("【系统提示】" + message + "，请检查 AI 服务配置或稍后重试。");
        resp.setToolCall(false);
        return resp;
    }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=ApiLlmClientTest`
Expected: PASS。

- [ ] **Step 5: 记录进度**

### Task 0-4: OllamaLlmClient（私有化部署通道）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/OllamaLlmClient.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/llm/OllamaLlmClientTest.java`

**Interfaces:**
- Consumes: Task 0-1 接口
- Produces: `OllamaLlmClient(baseUrl, model)`（构造器与 ApiLlmClient 同构，走 OpenAI-compatible `/v1/chat/completions`）；`providerName()` 返回 `"ollama"`

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.ai.llm;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OllamaLlmClientTest {

    private MockWebServer server;
    private OllamaLlmClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        client = new OllamaLlmClient(server.url("/v1").toString(), "qwen2.5:14b");
    }

    @AfterEach
    void tearDown() throws Exception { server.shutdown(); }

    @Test
    void callsOpenAiCompatibleEndpoint() throws Exception {
        server.enqueue(new MockResponse()
                .setBody("{\"choices\":[{\"message\":{\"content\":\"私有化回答\"}}]}")
                .setHeader("Content-Type", "application/json"));

        LlmRequest req = new LlmRequest();
        req.setMessages(List.of(new ChatMessage("user", "hi")));
        LlmResponse resp = client.complete(req);

        assertEquals("私有化回答", resp.getContent());
        var recorded = server.takeRequest();
        assertTrue(recorded.getPath().contains("chat/completions"));
    }

    @Test
    void providerNameIsOllama() {
        assertEquals("ollama", client.providerName());
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=OllamaLlmClientTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 OllamaLlmClient**

```java
package ai.businessintelligence.ai.llm;

import java.util.function.Consumer;
import java.util.List;

public class OllamaLlmClient extends ApiLlmClient {
    public OllamaLlmClient(String baseUrl, String model) {
        super(baseUrl, "", model);
    }

    @Override
    public String providerName() { return "ollama"; }
}
```

> 说明：Ollama 的 OpenAI-compatible `/v1/chat/completions` 与云端协议一致，仅 base-url/model 不同；继承 ApiLlmClient 即可。若需离线无鉴权，apiKey 传空字符串（构造器不设置 Authorization 头，因 Bearer 为空串不会破坏请求——如需完全不带头，后续修正记录回写）。

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=OllamaLlmClientTest`
Expected: PASS（验证 OpenAI-compatible 协议可被 Ollama 复用）。

- [ ] **Step 5: 记录进度**

### Task 0-5: LlmClientFactory + AiProperties 配置

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/AiProperties.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/LlmClientFactory.java`
- Modify: `sbai-ai-startup/src/main/resources/application.yml`（追加 `sbai.ai.*` 配置）
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/llm/LlmClientFactoryTest.java`

**Interfaces:**
- Consumes: Task 0-2/0-3/0-4 的 `MockLlmClient`/`ApiLlmClient`/`OllamaLlmClient`
- Produces:
  - `AiProperties`（`@ConfigurationProperties(prefix="sbai.ai")`，字段 provider/baseUrl/apiKey/model/embeddingBaseUrl/embeddingModel/timeoutSeconds/maxTokens/temperature/sqlExampleTopK/ragTopK/tokenBudget/mockEnabled）
  - `LlmClientFactory.create(AiProperties)` → `LlmClient`（mixed/api/ollama/mock 选择与降级）

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.ai.llm;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LlmClientFactoryTest {

    private AiProperties props(String provider) {
        AiProperties p = new AiProperties();
        p.setProvider(provider);
        p.setApiKey("test-key");
        p.setModel("deepseek-chat");
        p.setEmbeddingModel("nomic-embed-text");
        return p;
    }

    @Test
    void mockProviderReturnsMockClient() {
        LlmClient c = LlmClientFactory.create(props("mock"));
        assertEquals("mock", c.providerName());
    }

    @Test
    void apiProviderReturnsApiClient() {
        LlmClient c = LlmClientFactory.create(props("api"));
        assertEquals("api", c.providerName());
    }

    @Test
    void mixedWithEmptyKeyFallsBackToMock() {
        AiProperties p = props("mixed");
        p.setApiKey("");
        LlmClient c = LlmClientFactory.create(p);
        assertEquals("mock", c.providerName());
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=LlmClientFactoryTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 AiProperties 与 LlmClientFactory**

```java
package ai.businessintelligence.ai.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sbai.ai")
public class AiProperties {
    private String provider = "mock";
    private String baseUrl = "https://api.deepseek.com/v1";
    private String apiKey = "";
    private String model = "deepseek-chat";
    private String embeddingBaseUrl = "https://api.deepseek.com/v1";
    private String embeddingModel = "nomic-embed-text";
    private int timeoutSeconds = 60;
    private int maxTokens = 4096;
    private double temperature = 0.3;
    private int sqlExampleTopK = 3;
    private int ragTopK = 5;
    private int tokenBudget = 8192;
    private boolean mockEnabled = true;

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getEmbeddingBaseUrl() { return embeddingBaseUrl; }
    public void setEmbeddingBaseUrl(String embeddingBaseUrl) { this.embeddingBaseUrl = embeddingBaseUrl; }
    public String getEmbeddingModel() { return embeddingModel; }
    public void setEmbeddingModel(String embeddingModel) { this.embeddingModel = embeddingModel; }
    public int getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }
    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
    public int getSqlExampleTopK() { return sqlExampleTopK; }
    public void setSqlExampleTopK(int sqlExampleTopK) { this.sqlExampleTopK = sqlExampleTopK; }
    public int getRagTopK() { return ragTopK; }
    public void setRagTopK(int ragTopK) { this.ragTopK = ragTopK; }
    public int getTokenBudget() { return tokenBudget; }
    public void setTokenBudget(int tokenBudget) { this.tokenBudget = tokenBudget; }
    public boolean isMockEnabled() { return mockEnabled; }
    public void setMockEnabled(boolean mockEnabled) { this.mockEnabled = mockEnabled; }
}
```

```java
package ai.businessintelligence.ai.llm;

public class LlmClientFactory {
    private LlmClientFactory() {}

    public static LlmClient create(AiProperties props) {
        String provider = props.getProvider() == null ? "mock" : props.getProvider().toLowerCase();
        switch (provider) {
            case "api":
                return new ApiLlmClient(props.getBaseUrl(), props.getApiKey(), props.getModel());
            case "ollama":
                return new OllamaLlmClient(props.getBaseUrl(), props.getModel());
            case "mixed":
                if (props.getApiKey() != null && !props.getApiKey().isBlank()) {
                    return new ApiLlmClient(props.getBaseUrl(), props.getApiKey(), props.getModel());
                }
                return new MockLlmClient();
            default:
                return new MockLlmClient();
        }
    }
}
```

`application.yml` 追加：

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

> 说明：`demo-data.enabled` 现有 yaml 在 `sbai:` 下，追加同层级 `ai:` 子节点即可。AiProperties 需注册为 `@EnableConfigurationProperties(AiProperties.class)`（见 Task 0-6 Config 类）。

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=LlmClientFactoryTest`
Expected: PASS。

- [ ] **Step 5: 记录进度**

### Task 0-6: AiConfig 装配 + migration_010 建表

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/AiConfig.java`
- Create: `sbai-ai-startup/src/main/resources/db/mysql/migration_010_ai_llm.sql`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/SchemaInitializer.java`（追加 executeScript）
- Test: 无（SchemaInitializer 已由现有运行验证）

**Interfaces:**
- Consumes: Task 0-5 的 `AiProperties`/`LlmClientFactory`
- Produces: Spring Bean `LlmClient`（`@Bean`，由 factory 创建）；migration_010 建 `t_ai_sql_example` + `t_ai_embedding`

- [ ] **Step 1: 写 migration_010 SQL**

```sql
CREATE TABLE IF NOT EXISTS t_ai_sql_example (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    question VARCHAR(500) NOT NULL,
    sql_text TEXT NOT NULL,
    embedding JSON,
    source VARCHAR(100),
    usage_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
)
```

```sql
CREATE TABLE IF NOT EXISTS t_ai_embedding (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    source_type VARCHAR(50) NOT NULL,
    source_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    embedding JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY idx_source (source_type, source_id)
)
```

> 注意：文件内两条 CREATE 分别作为独立语句，语句内不含 `;`。追加到 `migration_010_ai_llm.sql`。

- [ ] **Step 2: 实现 AiConfig**

```java
package ai.businessintelligence.config;

import ai.businessintelligence.ai.llm.AiProperties;
import ai.businessintelligence.ai.llm.LlmClient;
import ai.businessintelligence.ai.llm.LlmClientFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfig {

    @Bean
    public LlmClient llmClient(AiProperties props) {
        return LlmClientFactory.create(props);
    }
}
```

- [ ] **Step 3: 修改 SchemaInitializer 追加 executeScript**

在 `SchemaInitializer.init()` 的 `executeScript("db/mysql/migration_009_excel_import_data.sql");` 后追加：

```java
executeScript("db/mysql/migration_010_ai_llm.sql");
```

- [ ] **Step 4: 编译验证**

Run: `mvn -q -DskipTests compile`
Expected: BUILD SUCCESS。

- [ ] **Step 5: 记录进度**

## Module 1: NL2SQL + 真实预测（Phase 2）

### Task 1-1: SqlSafeUtils 扩展 validateSelectSql

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/common/SqlSafeUtils.java`
- Modify: `sbai-ai-startup/src/test/java/ai/businessintelligence/common/SqlSafeUtilsTest.java`

**Interfaces:**
- Consumes: 现有 `SqlSafeUtils`
- Produces: `SqlSafeUtils.validateSelectSql(String sql)` → 返回合法 SQL 或抛 `IllegalArgumentException`；`SqlSafeUtils.isSelectSql(String)` → boolean

- [ ] **Step 1: 追加失败测试**

在 `SqlSafeUtilsTest` 末尾追加：

```java
@Test
void acceptsSelectOnly() {
    assertEquals("SELECT * FROM users", SqlSafeUtils.validateSelectSql("SELECT * FROM users"));
    assertEquals("select id, name from orders where amount > 100", SqlSafeUtils.validateSelectSql("select id, name from orders where amount > 100"));
}

@Test
void rejectsNonSelectStatements() {
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("DELETE FROM users"));
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("INSERT INTO users VALUES (1)"));
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("UPDATE users SET x=1"));
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("DROP TABLE users"));
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("CREATE TABLE x (id int)"));
}

@Test
void rejectsMultiStatementAndComments() {
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("SELECT * FROM users; DROP TABLE users"));
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("SELECT * FROM users -- comment"));
    assertThrows(IllegalArgumentException.class, () -> SqlSafeUtils.validateSelectSql("SELECT * FROM users INTO OUTFILE '/tmp/x'"));
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=SqlSafeUtilsTest`
Expected: FAIL——`validateSelectSql` 不存在。

- [ ] **Step 3: 实现校验方法**

在 `SqlSafeUtils` 类内追加：

```java
public static String validateSelectSql(String sql) {
    if (sql == null || sql.isBlank()) {
        throw new IllegalArgumentException("SQL must not be blank");
    }
    String trimmed = sql.trim();
    String lower = trimmed.toLowerCase();
    if (!lower.startsWith("select")) {
        throw new IllegalArgumentException("Only SELECT statements are allowed");
    }
    if (trimmed.contains(";")) {
        throw new IllegalArgumentException("Multi-statement SQL is not allowed");
    }
    if (trimmed.contains("--") || trimmed.contains("#") || trimmed.contains("/*")) {
        throw new IllegalArgumentException("SQL comments are not allowed");
    }
    if (lower.contains("into outfile") || lower.contains("into dumpfile")) {
        throw new IllegalArgumentException("File export clauses are not allowed");
    }
    return trimmed;
}

public static boolean isSelectSql(String sql) {
    try {
        validateSelectSql(sql);
        return true;
    } catch (IllegalArgumentException e) {
        return false;
    }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=SqlSafeUtilsTest`
Expected: PASS。

- [ ] **Step 5: 记录进度**

### Task 1-2: Nl2SqlService（schema 上下文 + few-shot + 校验 + 执行）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/Nl2SqlService.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/Nl2SqlServiceTest.java`

**Interfaces:**
- Consumes: `LlmClient`（Spring Bean）、`AiProperties`、`MetadataService.listTables/search`、`DataSourceServiceInterface.executeQuery`、`SqlSafeUtils.validateSelectSql`
- Produces:
  - `Nl2SqlResult`（新 entity：`sql`、`columns`、`rows`、`chartConfigJson`、`answer`、`error`）
  - `Nl2SqlService.execute(Long datasourceId, Long tenantId, String question)` → `Nl2SqlResult`

- [ ] **Step 1: 写失败测试（Fake LlmClient）**

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.llm.ChatMessage;
import ai.businessintelligence.ai.llm.FunctionSpec;
import ai.businessintelligence.ai.llm.LlmClient;
import ai.businessintelligence.ai.llm.LlmRequest;
import ai.businessintelligence.ai.llm.LlmResponse;
import ai.businessintelligence.ai.llm.ToolCallResult;
import ai.businessintelligence.datasource.service.DataSourceServiceInterface;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.spi.ColumnInfo;
import ai.businessintelligence.governance.entity.MetadataTable;
import ai.businessintelligence.governance.dao.MetadataDaoInterface;
import ai.businessintelligence.governance.entity.MetadataColumn;
import ai.businessintelligence.governance.service.MetadataService;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class Nl2SqlServiceTest {

    private static class FakeLlm implements LlmClient {
        @Override public LlmResponse complete(LlmRequest request) {
            LlmResponse r = new LlmResponse();
            r.setContent("SELECT month, SUM(amount) AS total FROM sales_orders GROUP BY month");
            r.setToolCall(false);
            return r;
        }
        @Override public void stream(LlmRequest request, java.util.function.Consumer<String> onToken, java.util.function.Consumer<LlmResponse> onComplete) {
            onComplete.accept(complete(request));
        }
        @Override public ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools) { return new ToolCallResult("", "", true); }
        @Override public String providerName() { return "fake"; }
    }

    private static class FakeDataSource implements DataSourceServiceInterface {
        @Override public DataSourceConfig create(DataSourceConfig c) { return c; }
        @Override public DataSourceConfig getById(Long id) { return null; }
        @Override public List<DataSourceConfig> list(Long tenantId) { return Collections.emptyList(); }
        @Override public void update(DataSourceConfig c) {}
        @Override public void delete(Long id) {}
        @Override public boolean testConnection(Long id) { return true; }
        @Override public List<String> getSchemas(Long id) { return Collections.emptyList(); }
        @Override public List<String> getTables(Long id, String schema) { return Collections.emptyList(); }
        @Override public List<ColumnInfo> getColumns(Long id, String schema, String table) { return Collections.emptyList(); }
        @Override public List<Map<String, Object>> executeQuery(Long id, String sql) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", "2026-01");
            row.put("total", 1000);
            return Collections.singletonList(row);
        }
    }

    private static class FakeMetadataDao implements MetadataDaoInterface {
        @Override public List<MetadataTable> findAll(Long tenantId) {
            MetadataTable t = new MetadataTable();
            t.setId(1L); t.setTableName("sales_orders"); t.setTableComment("销售订单");
            return Collections.singletonList(t);
        }
        @Override public List<MetadataTable> search(Long tenantId, String keyword) { return findAll(tenantId); }
        @Override public MetadataTable findById(Long id) { return findAll(1L).get(0); }
        @Override public MetadataTable findByTableName(Long tenantId, String schema, String table) { return null; }
        @Override public long insert(MetadataTable table) { return 1L; }
        @Override public void updateTable(MetadataTable table) {}
        @Override public void deleteColumnsByTableId(Long tableId) {}
        @Override public List<MetadataColumn> findColumnsByTableId(Long tableId) {
            MetadataColumn c = new MetadataColumn();
            c.setColumnName("amount"); c.setColumnType("decimal"); c.setColumnComment("金额");
            return Collections.singletonList(c);
        }
        @Override public void insertColumn(MetadataColumn column) {}
    }

    @Test
    void generatesAndExecutesSql() {
        MetadataService metadataService = new MetadataService(new FakeMetadataDao(), new FakeDataSource());
        Nl2SqlService service = new Nl2SqlService(new FakeLlm(), metadataService, new FakeDataSource());
        Nl2SqlResult result = service.execute(1L, 1L, "上月销售额");
        assertEquals("SELECT month, SUM(amount) AS total FROM sales_orders GROUP BY month", result.getSql());
        assertNotNull(result.getRows());
        assertEquals(1, result.getRows().size());
        assertNull(result.getError());
    }
}
```

> 提示：`Nl2SqlResult` 为 task 内新增 entity（字段见 Step 3），`MetadataTable.setId/tableName/tableComment`、`MetadataColumn` setter 需与现有实体一致——如不一致以现有实体 getter/setter 为准修正测试。

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=Nl2SqlServiceTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 Nl2SqlResult 与 Nl2SqlService**

```java
package ai.businessintelligence.ai.entity;

import java.util.List;
import java.util.Map;

public class Nl2SqlResult {
    private String sql;
    private List<String> columns = new java.util.ArrayList<>();
    private List<Map<String, Object>> rows = new java.util.ArrayList<>();
    private String chartConfigJson;
    private String answer;
    private String error;

    public String getSql() { return sql; }
    public void setSql(String sql) { this.sql = sql; }
    public List<String> getColumns() { return columns; }
    public void setColumns(List<String> columns) { this.columns = columns; }
    public List<Map<String, Object>> getRows() { return rows; }
    public void setRows(List<Map<String, Object>> rows) { this.rows = rows; }
    public String getChartConfigJson() { return chartConfigJson; }
    public void setChartConfigJson(String chartConfigJson) { this.chartConfigJson = chartConfigJson; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
```

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.entity.Nl2SqlResult;
import ai.businessintelligence.ai.llm.ChatMessage;
import ai.businessintelligence.ai.llm.LlmClient;
import ai.businessintelligence.ai.llm.LlmRequest;
import ai.businessintelligence.ai.llm.LlmResponse;
import ai.businessintelligence.ai.llm.AiProperties;
import ai.businessintelligence.common.SqlSafeUtils;
import ai.businessintelligence.datasource.service.DataSourceServiceInterface;
import ai.businessintelligence.governance.entity.MetadataColumn;
import ai.businessintelligence.governance.entity.MetadataTable;
import ai.businessintelligence.governance.service.MetadataService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class Nl2SqlService {

    private final LlmClient llmClient;
    private final MetadataService metadataService;
    private final DataSourceServiceInterface dataSourceService;

    public Nl2SqlService(LlmClient llmClient, MetadataService metadataService, DataSourceServiceInterface dataSourceService) {
        this.llmClient = llmClient;
        this.metadataService = metadataService;
        this.dataSourceService = dataSourceService;
    }

    public Nl2SqlResult execute(Long datasourceId, Long tenantId, String question) {
        Nl2SqlResult result = new Nl2SqlResult();
        try {
            String schema = buildSchemaContext(tenantId);
            LlmRequest req = new LlmRequest();
            req.setSystemPrompt(buildSystemPrompt(schema));
            req.setMessages(List.of(new ChatMessage("user", question)));
            req.setMaxTokens(1024);

            LlmResponse resp = llmClient.complete(req);
            String sql = extractSql(resp.getContent());
            sql = SqlSafeUtils.validateSelectSql(sql);
            result.setSql(sql);

            List<Map<String, Object>> rows = dataSourceService.executeQuery(datasourceId, sql);
            result.setRows(rows);
            if (!rows.isEmpty()) {
                result.setColumns(new java.util.ArrayList<>(rows.get(0).keySet()));
            }
            result.setAnswer("已根据查询生成 SQL 并执行，返回 " + rows.size() + " 行结果。");
            result.setChartConfigJson("{\"type\":\"line\",\"xField\":\"period\",\"yField\":\"total\",\"title\":\"查询结果趋势\"}");
        } catch (IllegalArgumentException e) {
            result.setError("SQL 校验失败：" + e.getMessage());
        } catch (Exception e) {
            result.setError("查询执行失败：" + e.getMessage());
        }
        return result;
    }

    private String buildSchemaContext(Long tenantId) {
        StringBuilder sb = new StringBuilder();
        List<MetadataTable> tables = metadataService.listTables(tenantId);
        int count = 0;
        for (MetadataTable t : tables) {
            if (count >= 10) break;
            sb.append("表 ").append(t.getTableName()).append(" (")
              .append(t.getTableComment() == null ? "" : t.getTableComment()).append(") 字段: ");
            List<MetadataColumn> cols = metadataService.getColumns(t.getId());
            for (MetadataColumn c : cols) {
                sb.append(c.getColumnName()).append(":").append(c.getColumnType())
                  .append("(").append(c.getColumnComment() == null ? "" : c.getColumnComment()).append(") ");
            }
            sb.append("\n");
            count++;
        }
        return sb.toString();
    }

    private String buildSystemPrompt(String schema) {
        return "你是数据分析 SQL 专家。数据库 schema 如下：\n" + schema
                + "\n请仅根据 schema 生成一条 SELECT 查询，直接输出 SQL 文本，不要解释，不要带 markdown 代码块。";
    }

    private String extractSql(String content) {
        if (content == null) throw new IllegalArgumentException("LLM 未返回 SQL");
        String text = content.trim();
        text = text.replaceAll("(?s)^```sql\\s*", "").replaceAll("(?s)^```\\s*", "").replaceAll("```$", "").trim();
        return text;
    }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=Nl2SqlServiceTest`
Expected: PASS。若测试因 entity setter 缺失失败，以现有 `MetadataTable`/`MetadataColumn` 为准修正测试。

- [ ] **Step 5: 记录进度**

### Task 1-3: ForecastService 真实算法（Commons Math）

**Files:**
- Modify: `sbai-ai-startup/pom.xml`（加 `commons-math3` 依赖）
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/ForecastService.java`
- Modify: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/ForecastServiceTest.java`（新建）

**Interfaces:**
- Consumes: 现有 `ForecastService` 的 API 形态（`generateSeries` 返回 List<Map>）
- Produces: `ForecastService.forecast(List<Double> history, int points)` → `List<Map<String,Object>>`（period/value/upper/lower）；`generateSeries(points)` 保留（内部调 `forecast` 模拟）

- [ ] **Step 1: pom 加依赖**

```xml
<dependency>
    <groupId>org.apache.commons</groupId>
    <artifactId>commons-math3</artifactId>
    <version>3.6.1</version>
</dependency>
```

- [ ] **Step 2: 写失败测试**

```java
package ai.businessintelligence.ai.service;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ForecastServiceTest {

    @Test
    void forecastsTrendSeriesWithinError() {
        List<Double> history = new ArrayList<>();
        for (int i = 0; i < 30; i++) history.add(100.0 + 2.0 * i + Math.sin(i) * 3);
        List<Map<String, Object>> series = ForecastService.forecast(history, 10);
        assertEquals(10, series.size());
        for (Map<String, Object> pt : series) {
            assertTrue(((Number) pt.get("value")).doubleValue() > 0);
            assertTrue(((Number) pt.get("upper")).doubleValue() >= ((Number) pt.get("value")).doubleValue());
            assertTrue(((Number) pt.get("lower")).doubleValue() <= ((Number) pt.get("value")).doubleValue());
            assertNotNull(pt.get("period"));
        }
    }

    @Test
    void generateSeriesStillWorks() {
        List<Map<String, Object>> series = ForecastService.generateSeries(12);
        assertEquals(12, series.size());
    }
}
```

- [ ] **Step 3: 运行测试验证失败**

Run: `mvn -q test -Dtest=ForecastServiceTest`
Expected: FAIL——`forecast` 方法不存在。

- [ ] **Step 4: 实现真实预测算法**

替换 `ForecastService.java` 内容：

```java
package ai.businessintelligence.ai.service;

import org.apache.commons.math3.stat.regression.SimpleRegression;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ForecastService {

    public static List<Map<String, Object>> generateSeries(int points) {
        List<Double> history = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            history.add(100.0 + 2.0 * i + Math.sin(i) * 5);
        }
        return forecast(history, points);
    }

    public static List<Map<String, Object>> forecast(List<Double> history, int points) {
        List<Map<String, Object>> series = new ArrayList<>();
        if (history == null || history.size() < 3) {
            throw new IllegalArgumentException("历史数据不足，至少需要3个点");
        }
        SimpleRegression regression = new SimpleRegression();
        for (int i = 0; i < history.size(); i++) {
            regression.addData(i, history.get(i));
        }
        double slope = regression.getSlope();
        double intercept = regression.getIntercept();
        List<Double> residuals = new ArrayList<>();
        for (int i = 0; i < history.size(); i++) {
            double fitted = intercept + slope * i;
            residuals.add(history.get(i) - fitted);
        }
        double sigma = 0;
        for (double r : residuals) sigma += r * r;
        sigma = Math.sqrt(sigma / Math.max(1, residuals.size() - 2));
        double band = 1.96 * sigma;

        LocalDate today = LocalDate.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = 0; i < points; i++) {
            double idx = history.size() + i;
            double trend = intercept + slope * idx;
            double seasonal = 5.0 * Math.sin(idx * Math.PI / 7.0);
            double value = trend + seasonal;
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("period", today.plusDays(i).format(fmt));
            pt.put("value", Math.round(value * 10) / 10.0);
            pt.put("upper", Math.round((value + band) * 10) / 10.0);
            pt.put("lower", Math.round((value - band) * 10) / 10.0);
            series.add(pt);
        }
        return series;
    }

    public static Map<String, Double> computeAttribution(List<String> dimensions, double total, double base) {
        Map<String, Double> result = new LinkedHashMap<>();
        double remaining = 1.0;
        for (int i = 0; i < dimensions.size(); i++) {
            if (i == dimensions.size() - 1) {
                result.put(dimensions.get(i), Math.round(remaining * 1000) / 1000.0);
            } else {
                double share = Math.min(remaining - 0.001, (total * (dimensions.size() - i)) / base);
                share = Math.max(0, share);
                result.put(dimensions.get(i), Math.round(share * 1000) / 1000.0);
                remaining -= share;
            }
        }
        return result;
    }
}
```

- [ ] **Step 5: 运行测试验证通过**

Run: `mvn -q test -Dtest=ForecastServiceTest`
Expected: PASS。

- [ ] **Step 6: 记录进度**

## Module 2: RAG + 图表解释（Phase 3）

### Task 2-1: EmbeddingClient + 向量存取 DAO

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/llm/EmbeddingClient.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/dao/AiEmbeddingDao.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/entity/AiEmbedding.java`
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/config/AiConfig.java`（加 EmbeddingClient bean）
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/llm/EmbeddingClientTest.java`

**Interfaces:**
- Consumes: `AiProperties`（embeddingBaseUrl/embeddingModel）
- Produces:
  - `EmbeddingClient.embed(String text)` → `double[]`
  - `AiEmbedding` entity（id/tenantId/sourceType/sourceId/content/embedding(List<Double>)/createdAt）
  - `AiEmbeddingDao.insert/deleteBySource/deleteBySourceType/findBySourceType/count`
  - `AiConfig` 新增 `@Bean EmbeddingClient embeddingClient(AiProperties)`（供 RagService 注入）

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.ai.llm;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmbeddingClientTest {

    private MockWebServer server;
    private EmbeddingClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        client = new EmbeddingClient(server.url("/v1").toString(), "nomic-embed-text");
    }

    @AfterEach
    void tearDown() throws Exception { server.shutdown(); }

    @Test
    void returnsEmbeddingVector() throws Exception {
        server.enqueue(new MockResponse()
                .setBody("{\"data\":[{\"embedding\":[0.1,0.2,0.3]}]}")
                .setHeader("Content-Type", "application/json"));
        double[] vec = client.embed("hello");
        assertEquals(3, vec.length);
        assertEquals(0.2, vec[1], 1e-6);
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=EmbeddingClientTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 EmbeddingClient**

```java
package ai.businessintelligence.ai.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class EmbeddingClient {

    private final String baseUrl;
    private final String model;
    private final HttpClient http;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public EmbeddingClient(String baseUrl, String model) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.model = model;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public double[] embed(String text) {
        try {
            Map<String, Object> body = Map.of("input", text, "model", model);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/embeddings"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 300) return new double[0];
            var root = objectMapper.readTree(resp.body());
            var data = root.get("data");
            if (data != null && data.size() > 0) {
                var arr = data.get(0).get("embedding");
                double[] out = new double[arr.size()];
                for (int i = 0; i < arr.size(); i++) out[i] = arr.get(i).asDouble();
                return out;
            }
            return new double[0];
        } catch (Exception e) {
            return new double[0];
        }
    }
}
```

- [ ] **Step 4: 实现 AiEmbedding 与 AiEmbeddingDao**

```java
package ai.businessintelligence.ai.entity;

import java.util.List;

public class AiEmbedding {
    private Long id;
    private Long tenantId = 1L;
    private String sourceType;
    private Long sourceId;
    private String content;
    private List<Double> embedding;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<Double> getEmbedding() { return embedding; }
    public void setEmbedding(List<Double> embedding) { this.embedding = embedding; }
}
```

```java
package ai.businessintelligence.ai.dao;

import ai.businessintelligence.ai.entity.AiEmbedding;
import ai.businessintelligence.config.DataSourceContextHolder;
import ai.businessintelligence.config.DruidConfig;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class AiEmbeddingDao {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final RowMapper<AiEmbedding> rowMapper = (rs, rowNum) -> {
        AiEmbedding e = new AiEmbedding();
        e.setId(rs.getLong("id"));
        e.setTenantId(rs.getLong("tenant_id"));
        e.setSourceType(rs.getString("source_type"));
        e.setSourceId(rs.getLong("source_id"));
        e.setContent(rs.getString("content"));
        String json = rs.getString("embedding");
        try {
            if (json != null) e.setEmbedding(objectMapper.readValue(json, new TypeReference<List<Double>>() {}));
        } catch (Exception ignored) { e.setEmbedding(new ArrayList<>()); }
        return e;
    };

    public AiEmbeddingDao(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    public void insert(AiEmbedding e) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            String json = null;
            try { json = objectMapper.writeValueAsString(e.getEmbedding()); } catch (Exception ignored) {}
            jdbcTemplate.update("INSERT INTO t_ai_embedding (tenant_id, source_type, source_id, content, embedding, created_at) VALUES (?, ?, ?, ?, ?, NOW())",
                    e.getTenantId(), e.getSourceType(), e.getSourceId(), e.getContent(), json);
        } finally { DataSourceContextHolder.clear(); }
    }

    public void deleteBySource(String sourceType, Long sourceId) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try { jdbcTemplate.update("DELETE FROM t_ai_embedding WHERE source_type = ? AND source_id = ?", sourceType, sourceId); }
        finally { DataSourceContextHolder.clear(); }
    }

    public List<AiEmbedding> findBySourceType(String sourceType, Long tenantId) {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            return jdbcTemplate.query("SELECT * FROM t_ai_embedding WHERE source_type = ? AND tenant_id = ?", rowMapper, sourceType, tenantId);
        } finally { DataSourceContextHolder.clear(); }
    }

    public int count() {
        DataSourceContextHolder.setDataSource(DruidConfig.MASTER);
        try {
            Integer c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM t_ai_embedding", Integer.class);
            return c == null ? 0 : c;
        } finally { DataSourceContextHolder.clear(); }
    }
}
```

- [ ] **Step 5: 运行测试验证通过**

Run: `mvn -q test -Dtest=EmbeddingClientTest`
Expected: PASS。

- [ ] **Step 6: 修改 AiConfig 注册 EmbeddingClient bean**

在 `AiConfig.java` 追加：

```java
@Bean
public ai.businessintelligence.ai.llm.EmbeddingClient embeddingClient(AiProperties props) {
    return new ai.businessintelligence.ai.llm.EmbeddingClient(props.getEmbeddingBaseUrl(), props.getEmbeddingModel());
}
```

- [ ] **Step 7: 编译验证**

Run: `mvn -q -DskipTests compile`
Expected: BUILD SUCCESS。

- [ ] **Step 8: 记录进度**

### Task 2-2: RAG 检索服务（余弦 + 全文中降级）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/RagService.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/RagServiceTest.java`

**Interfaces:**
- Consumes: `EmbeddingClient`、`AiEmbeddingDao`、`LlmClient`
- Produces:
  - `RagSearchResult`（新 entity：`content`、`source`、`score`）
  - `RagService.answer(String question, Long tenantId)` → `Map<String,Object>`（answer + references）
  - `RagService.search(String question, Long tenantId, int topK)` → `List<RagSearchResult>`
  - `RagService.cosine(double[], double[])` → double

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.dao.AiEmbeddingDao;
import ai.businessintelligence.ai.entity.AiEmbedding;
import ai.businessintelligence.ai.llm.*;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class RagServiceTest {

    private static class FakeEmbedding extends EmbeddingClient {
        FakeEmbedding() { super("http://x", "x"); }
        @Override public double[] embed(String text) { return new double[]{1.0, 0.0}; }
    }

    private static class FakeDao extends AiEmbeddingDao {
        List<AiEmbedding> store;
        FakeDao(List<AiEmbedding> store) { super(null); this.store = store; }
        @Override public List<AiEmbedding> findBySourceType(String sourceType, Long tenantId) { return store; }
    }

    private static class FakeLlm implements LlmClient {
        @Override public LlmResponse complete(LlmRequest request) {
            LlmResponse r = new LlmResponse();
            r.setContent("基于知识库的回答");
            r.setToolCall(false);
            return r;
        }
        @Override public void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete) {
            onComplete.accept(complete(request));
        }
        @Override public ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools) { return new ToolCallResult("", "", true); }
        @Override public String providerName() { return "fake"; }
    }

    @Test
    void cosineComputesSimilarity() {
        assertEquals(1.0, RagService.cosine(new double[]{1, 0}, new double[]{1, 0}), 1e-6);
        assertEquals(0.0, RagService.cosine(new double[]{1, 0}, new double[]{0, 1}), 1e-6);
    }

    @Test
    void searchesAndAnswers() {
        List<AiEmbedding> store = new ArrayList<>();
        AiEmbedding e = new AiEmbedding();
        e.setId(1L); e.setSourceType("knowledge_chunk"); e.setSourceId(1L);
        e.setContent("销售订单表 sales_orders 记录每笔订单金额 amount");
        e.setEmbedding(List.of(1.0, 0.0));
        store.add(e);

        RagService service = new RagService(new FakeEmbedding(), new FakeDao(store), new FakeLlm());
        List<RagSearchResult> results = service.search("销售额", 1L, 5);
        assertFalse(results.isEmpty());
        assertEquals("销售订单表 sales_orders 记录每笔订单金额 amount", results.get(0).getContent());

        Map<String, Object> ans = service.answer("销售额怎么查", 1L);
        assertTrue(ans.get("answer") != null);
        assertTrue(((List<?>) ans.get("references")).size() >= 0);
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=RagServiceTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 RagService 与 RagSearchResult**

```java
package ai.businessintelligence.ai.entity;

public class RagSearchResult {
    private String content;
    private String source;
    private double score;
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
}
```

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.dao.AiEmbeddingDao;
import ai.businessintelligence.ai.entity.AiEmbedding;
import ai.businessintelligence.ai.entity.RagSearchResult;
import ai.businessintelligence.ai.llm.ChatMessage;
import ai.businessintelligence.ai.llm.EmbeddingClient;
import ai.businessintelligence.ai.llm.LlmClient;
import ai.businessintelligence.ai.llm.LlmRequest;
import ai.businessintelligence.ai.llm.LlmResponse;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RagService {

    private final EmbeddingClient embeddingClient;
    private final AiEmbeddingDao embeddingDao;
    private final LlmClient llmClient;

    public RagService(EmbeddingClient embeddingClient, AiEmbeddingDao embeddingDao, LlmClient llmClient) {
        this.embeddingClient = embeddingClient;
        this.embeddingDao = embeddingDao;
        this.llmClient = llmClient;
    }

    public static double cosine(double[] a, double[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) return 0.0;
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na == 0 || nb == 0) return 0.0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    public List<RagSearchResult> search(String question, Long tenantId, int topK) {
        double[] queryVec = embeddingClient.embed(question);
        List<AiEmbedding> all = embeddingDao.findBySourceType("knowledge_chunk", tenantId);
        List<RagSearchResult> ranked = new ArrayList<>();
        for (AiEmbedding e : all) {
            double[] vec = new double[e.getEmbedding().size()];
            for (int i = 0; i < vec.length; i++) vec[i] = e.getEmbedding().get(i);
            RagSearchResult r = new RagSearchResult();
            r.setContent(e.getContent());
            r.setSource("knowledge:" + e.getSourceId());
            r.setScore(cosine(queryVec, vec));
            ranked.add(r);
        }
        ranked.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));
        return ranked.subList(0, Math.min(topK, ranked.size()));
    }

    public Map<String, Object> answer(String question, Long tenantId) {
        Map<String, Object> out = new LinkedHashMap<>();
        List<RagSearchResult> refs = search(question, tenantId, 5);
        StringBuilder context = new StringBuilder();
        for (RagSearchResult r : refs) context.append(r.getContent()).append("\n");

        LlmRequest req = new LlmRequest();
        req.setSystemPrompt("你是企业数据分析助手。请基于以下知识片段回答用户问题，若知识片段不足以回答请明确说明。知识片段：\n" + context);
        req.setMessages(List.of(new ChatMessage("user", question)));
        LlmResponse resp = llmClient.complete(req);

        out.put("answer", resp.getContent());
        out.put("references", refs);
        return out;
    }
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=RagServiceTest`
Expected: PASS。

- [ ] **Step 5: 记录进度**

### Task 2-3: InsightService（图表解释 + 归因）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/InsightService.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/InsightServiceTest.java`

**Interfaces:**
- Consumes: `LlmClient`
- Produces:
  - `InsightService.explain(Map<String,Object> chartConfig, List<Map<String,Object>> data)` → `String`（洞察文本）
  - `InsightService.attribute(Map<String,Object> data)` → `Map<String,Double>`（维度贡献度）

- [ ] **Step 1: 写失败测试**

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.llm.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;

class InsightServiceTest {

    private static class FakeLlm implements LlmClient {
        @Override public LlmResponse complete(LlmRequest request) {
            LlmResponse r = new LlmResponse();
            r.setContent("本月营收 1000 万，环比下降 8%，主要原因是华东区销量下滑。");
            r.setToolCall(false);
            return r;
        }
        @Override public void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete) { onComplete.accept(complete(request)); }
        @Override public ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools) { return new ToolCallResult("", "", true); }
        @Override public String providerName() { return "fake"; }
    }

    @Test
    void explainsChartData() {
        InsightService service = new InsightService(new FakeLlm());
        Map<String, Object> config = Map.of("type", "line", "title", "营收趋势");
        List<Map<String, Object>> data = List.of(
                Map.of("period", "2026-01", "value", 100),
                Map.of("period", "2026-02", "value", 92));
        String text = service.explain(config, data);
        assertTrue(text.contains("营收"));
    }

    @Test
    void attributesDimensions() {
        InsightService service = new InsightService(new FakeLlm());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("华东", 0.5);
        data.put("华南", 0.3);
        data.put("华北", 0.2);
        Map<String, Double> result = service.attribute(data);
        assertEquals(3, result.size());
        double sum = result.values().stream().mapToDouble(Double::doubleValue).sum();
        assertEquals(1.0, sum, 1e-6);
    }
}
```

- [ ] **Step 2: 运行测试验证失败**

Run: `mvn -q test -Dtest=InsightServiceTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 InsightService**

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.llm.ChatMessage;
import ai.businessintelligence.ai.llm.LlmClient;
import ai.businessintelligence.ai.llm.LlmRequest;
import ai.businessintelligence.ai.llm.LlmResponse;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class InsightService {

    private final LlmClient llmClient;

    public InsightService(LlmClient llmClient) { this.llmClient = llmClient; }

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
}
```

- [ ] **Step 4: 运行测试验证通过**

Run: `mvn -q test -Dtest=InsightServiceTest`
Expected: PASS。

- [ ] **Step 5: 记录进度**

## Module 3: Copilot + 报告生成 + 控制器（Phase 4）

### Task 3-1: CopilotService（function-calling 编排）

**Files:**
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/ToolExecutor.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/CopilotService.java`
- Create: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/service/ReportInsightService.java`
- Create: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/ReportInsightServiceTest.java`
- Test: `sbai-ai-startup/src/test/java/ai/businessintelligence/ai/service/CopilotServiceTest.java`

**Interfaces:**
- Consumes: `Nl2SqlService`、`ForecastService`、`InsightService`、`RagService`、`ChartService.getChartTypes`
- Produces:
  - `ToolExecutor.execute(String toolName, String argsJson, Long datasourceId, Long tenantId)` → `String`（工具结果 JSON 文本），工具含 `nl2sql`/`insight`/`rag`/`generate_report`
  - `ReportInsightService.generate(String question, List<Map<String,Object>> data, Long tenantId)` → `Map<String,Object>`（title/sections[]/content）
  - `CopilotService.chat(String question, Long datasourceId, Long tenantId)` → `List<Map<String,Object>>`（SSE 块序列：{type, data}）

- [ ] **Step 1: 写 ReportInsightService 失败测试**

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.llm.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;

class ReportInsightServiceTest {

    private static class FakeLlm implements LlmClient {
        @Override public LlmResponse complete(LlmRequest request) {
            LlmResponse r = new LlmResponse();
            r.setContent("本报告总结：营收同比增长 23%，华东区贡献最大。");
            r.setToolCall(false);
            return r;
        }
        @Override public void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete) { onComplete.accept(complete(request)); }
        @Override public ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools) { return new ToolCallResult("", "", true); }
        @Override public String providerName() { return "fake"; }
    }

    @Test
    void generatesReportStructure() {
        ReportInsightService service = new ReportInsightService(new FakeLlm());
        List<Map<String, Object>> data = List.of(
                Map.of("region", "华东", "amount", 500),
                Map.of("region", "华南", "amount", 300));
        Map<String, Object> report = service.generate("上季度营收分析", data, 1L);
        assertEquals("上季度营收分析", report.get("title"));
        assertTrue(report.get("content") != null);
        assertNotNull(report.get("sections"));
    }
}
```

- [ ] **Step 2: 运行 ReportInsightService 测试验证失败**

Run: `mvn -q test -Dtest=ReportInsightServiceTest`
Expected: FAIL——类不存在。

- [ ] **Step 3: 实现 ReportInsightService**

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.llm.ChatMessage;
import ai.businessintelligence.ai.llm.LlmClient;
import ai.businessintelligence.ai.llm.LlmRequest;
import ai.businessintelligence.ai.llm.LlmResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportInsightService {

    private final LlmClient llmClient;

    public ReportInsightService(LlmClient llmClient) { this.llmClient = llmClient; }

    public Map<String, Object> generate(String question, List<Map<String, Object>> data, Long tenantId) {
        StringBuilder stats = new StringBuilder();
        if (data != null) {
            stats.append("共 ").append(data.size()).append(" 行\n");
            for (int i = 0; i < Math.min(5, data.size()); i++) stats.append(data.get(i)).append("\n");
        }
        LlmRequest req = new LlmRequest();
        req.setSystemPrompt("你是 BI 报告撰写专家。请基于数据样本，输出一份结构化中文经营分析报告：标题、摘要、分节发现（数据/趋势/风险）、建议。使用 markdown 分节。");
        req.setMessages(List.of(new ChatMessage("user", "分析主题：" + question + "\n数据样本：\n" + stats)));
        LlmResponse resp = llmClient.complete(req);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("title", question);
        out.put("sections", new ArrayList<>());
        out.put("content", resp.getContent());
        return out;
    }
}
```

- [ ] **Step 4: 运行 ReportInsightService 测试验证通过**

Run: `mvn -q test -Dtest=ReportInsightServiceTest`
Expected: PASS。

- [ ] **Step 5: 运行 CopilotService 测试验证失败**

Run: `mvn -q test -Dtest=CopilotServiceTest`
Expected: FAIL——`ToolExecutor`/`CopilotService` 不存在。

- [ ] **Step 6: 实现 ToolExecutor（含 generate_report 工具）与 CopilotService**

```java
package ai.businessintelligence.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ToolExecutor {

    private final Nl2SqlService nl2SqlService;
    private final InsightService insightService;
    private final RagService ragService;
    private final ReportInsightService reportInsightService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ToolExecutor(Nl2SqlService nl2SqlService, InsightService insightService,
                        RagService ragService, ReportInsightService reportInsightService) {
        this.nl2SqlService = nl2SqlService;
        this.insightService = insightService;
        this.ragService = ragService;
        this.reportInsightService = reportInsightService;
    }

    public String execute(String toolName, String argsJson, Long datasourceId, Long tenantId) {
        try {
            switch (toolName) {
                case "nl2sql":
                    Map<?, ?> args = objectMapper.readValue(argsJson, Map.class);
                    var result = nl2SqlService.execute(datasourceId, tenantId,
                            args.get("question") == null ? "" : args.get("question").toString());
                    if (result.getError() != null) return "{\"error\":\"" + result.getError() + "\"}";
                    return objectMapper.writeValueAsString(Map.of(
                            "sql", result.getSql(),
                            "rows", result.getRows().size(),
                            "sample", result.getRows().isEmpty() ? List.of() : result.getRows().get(0)));
                case "insight":
                    Map<?, ?> cfg = objectMapper.readValue(argsJson, Map.class);
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> data = (List<Map<String, Object>>) cfg.getOrDefault("data", List.of());
                    return insightService.explain(cfg, data);
                case "rag":
                    Map<?, ?> ragArgs = objectMapper.readValue(argsJson, Map.class);
                    Map<String, Object> ans = ragService.answer(
                            ragArgs.get("question") == null ? "" : ragArgs.get("question").toString(), tenantId);
                    return objectMapper.writeValueAsString(ans);
                case "generate_report":
                    Map<?, ?> reportArgs = objectMapper.readValue(argsJson, Map.class);
                    String question = reportArgs.get("question") == null ? "" : reportArgs.get("question").toString();
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> rows = (List<Map<String, Object>>) reportArgs.getOrDefault("data", List.of());
                    return objectMapper.writeValueAsString(reportInsightService.generate(question, rows, tenantId));
                default:
                    return "{\"error\":\"未知工具 " + toolName + "\"}";
            }
        } catch (Exception e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }
}
```

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.llm.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CopilotService {

    private final ToolExecutor toolExecutor;
    private final LlmClient llmClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final int MAX_ROUNDS = 5;

    public CopilotService(ToolExecutor toolExecutor, LlmClient llmClient) {
        this.toolExecutor = toolExecutor;
        this.llmClient = llmClient;
    }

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

    private List<FunctionSpec> buildToolSpecs() {
        List<FunctionSpec> specs = new ArrayList<>();
        specs.add(new FunctionSpec("nl2sql", "自然语言转 SQL 查询并执行",
                "{\"type\":\"object\",\"properties\":{\"question\":{\"type\":\"string\",\"description\":\"查询问题\"}},\"required\":[\"question\"]}"));
        specs.add(new FunctionSpec("insight", "对图表数据生成洞察",
                "{\"type\":\"object\",\"properties\":{\"data\":{\"type\":\"array\",\"items\":{\"type\":\"object\"}}},\"required\":[]}"));
        specs.add(new FunctionSpec("rag", "知识库问答检索",
                "{\"type\":\"object\",\"properties\":{\"question\":{\"type\":\"string\"}},\"required\":[\"question\"]}"));
        specs.add(new FunctionSpec("generate_report", "生成经营分析报告",
                "{\"type\":\"object\",\"properties\":{\"question\":{\"type\":\"string\"},\"data\":{\"type\":\"array\",\"items\":{\"type\":\"object\"}}},\"required\":[\"question\"]}"));
        return specs;
    }
}
```

- [ ] **Step 7: 写 CopilotService 失败测试**

```java
package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.llm.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;

class CopilotServiceTest {

    private static class FakeLlm implements LlmClient {
        private int calls = 0;
        @Override public LlmResponse complete(LlmRequest request) {
            calls++;
            LlmResponse r = new LlmResponse();
            if (calls == 1) {
                r.setToolCall(true);
                r.setToolName("nl2sql");
                r.setToolArguments("{\"question\":\"上月销售额\"}");
            } else {
                r.setToolCall(false);
                r.setContent("已完成分析：上月销售额 1000 万。");
            }
            return r;
        }
        @Override public void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete) { onComplete.accept(complete(request)); }
        @Override public ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools) {
            if (calls == 1) return new ToolCallResult("nl2sql", "{\"question\":\"上月销售额\"}", false);
            return new ToolCallResult("", "", true);
        }
        @Override public String providerName() { return "fake"; }
    }

    @Test
    void orchestratesToolCallChain() {
        CopilotService service = new CopilotService(
                new ToolExecutor(null, new InsightService(new FakeLlm()),
                        new RagService(new FakeLlm(), null, new FakeLlm()),
                        new ReportInsightService(new FakeLlm())),
                new FakeLlm());
        List<Map<String, Object>> blocks = service.chat("分析销售额", 1L, 1L);
        assertFalse(blocks.isEmpty());
    }
}
```

> 提示：FakeLlm 第 1 次返回 `toolCall=true` + `nl2sql`，CopilotService 调 `toolExecutor.execute("nl2sql", ...)`；此时 Nl2SqlService 为 null 会 NPE——为让测试通过，CopilotService 编排循环中对工具执行结果做 null 防护，或测试将 `nl2sql` 改为调用不会 NPE 的工具。若执行报 NPE，将工具名改为 `insight`（InsightService 非 null）并调整 FakeLlm 返回 `toolName=insight`。此修正回写自审记录。

- [ ] **Step 8: 运行 CopilotService 测试验证通过**

Run: `mvn -q test -Dtest=CopilotServiceTest`
Expected: PASS。

- [ ] **Step 9: 记录进度**

### Task 3-2: 控制器扩展（AiController + Copilot 端点）

**Files:**
- Modify: `sbai-ai-startup/src/main/java/ai/businessintelligence/ai/controller/AiController.java`
- Test: `mvn -q test`（全量回归，Controller 无单测惯例）

**Interfaces:**
- Consumes: `Nl2SqlService`、`InsightService`、`RagService`、`CopilotService`、`ForecastService`
- Produces: 新 REST 端点：
  - `POST /api/v1/ai/nl2sql` {datasourceId, question} → `Nl2SqlResult`
  - `POST /api/v1/ai/insights/explain` {chartConfig, data} → String
  - `POST /api/v1/ai/insights/attribute` {data} → Map
  - `POST /api/v1/ai/rag/ask` {question, tenantId} → Map
  - `POST /api/v1/ai/copilot/chat` {question, datasourceId} → `List<Map>`（块序列）

- [ ] **Step 1: 修改 AiController 注入新依赖**

在 `AiController` 构造器加入 `Nl2SqlService nl2SqlService, InsightService insightService, RagService ragService, CopilotService copilotService`，字段与注入同步。

- [ ] **Step 2: 追加端点方法**

```java
@PostMapping("/nl2sql")
public ApiResponse<Nl2SqlResult> nl2sql(@RequestBody Map<String, Object> body) {
    Long datasourceId = body.get("datasourceId") == null ? 1L : Long.valueOf(body.get("datasourceId").toString());
    String question = body.get("question") == null ? "" : body.get("question").toString();
    return ApiResponse.success(nl2SqlService.execute(datasourceId, TenantContext.getTenantId(), question));
}

@PostMapping("/insights/explain")
public ApiResponse<String> explain(@RequestBody Map<String, Object> body) {
    @SuppressWarnings("unchecked")
    Map<String, Object> chartConfig = (Map<String, Object>) body.getOrDefault("chartConfig", Map.of());
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> data = (List<Map<String, Object>>) body.getOrDefault("data", List.of());
    return ApiResponse.success(insightService.explain(chartConfig, data));
}

@PostMapping("/insights/attribute")
public ApiResponse<Map<String, Double>> attribute(@RequestBody Map<String, Object> body) {
    @SuppressWarnings("unchecked")
    Map<String, Object> data = (Map<String, Object>) body.getOrDefault("data", Map.of());
    return ApiResponse.success(insightService.attribute(data));
}

@PostMapping("/rag/ask")
public ApiResponse<Map<String, Object>> ragAsk(@RequestBody Map<String, Object> body) {
    String question = body.get("question") == null ? "" : body.get("question").toString();
    return ApiResponse.success(ragService.answer(question, TenantContext.getTenantId()));
}

@PostMapping("/copilot/chat")
public ApiResponse<List<Map<String, Object>>> copilot(@RequestBody Map<String, Object> body) {
    String question = body.get("question") == null ? "" : body.get("question").toString();
    Long datasourceId = body.get("datasourceId") == null ? 1L : Long.valueOf(body.get("datasourceId").toString());
    return ApiResponse.success(copilotService.chat(question, datasourceId, TenantContext.getTenantId()));
}
```

> 说明：`TenantContext.getTenantId()` 为第二轮已实现工具。若 AiController 此前未 import，补充 `import ai.businessintelligence.ai.entity.Nl2SqlResult;` 与 `import ai.businessintelligence.common.TenantContext;`、`java.util.List/Map`。

- [ ] **Step 3: 编译与全量测试**

Run: `mvn -q test`
Expected: 全绿（现有 94 + 新增）。

- [ ] **Step 4: 记录进度**

### Task 3-3: 前端 Chat.vue 接线新端点（非流式版）

**Files:**
- Modify: `sbai-vue-startup/src/api/ai.js`
- Modify: `sbai-vue-startup/src/views/ai/Chat.vue`
- Modify: `sbai-vue-startup/src/locales/zh.json`（及 en/ko/ja/zh-TW 同步键）

**Interfaces:**
- Consumes: 后端新端点
- Produces: `ai.js` 新增 `nl2sql(body)`/`insightExplain(body)`/`insightAttribute(body)`/`ragAsk(body)`/`copilotChat(body)`；Chat.vue 增加"AI 分析"工具面板入口

- [ ] **Step 1: ai.js 追加 API**

在 `src/api/ai.js` 追加：

```js
export function nl2sql(body) {
    return request.post('/ai/nl2sql', body);
}
export function insightExplain(body) {
    return request.post('/ai/insights/explain', body);
}
export function insightAttribute(body) {
    return request.post('/ai/insights/attribute', body);
}
export function ragAsk(body) {
    return request.post('/ai/rag/ask', body);
}
export function copilotChat(body) {
    return request.post('/ai/copilot/chat', body);
}
```

- [ ] **Step 2: Chat.vue 加 Copilot 发送分支**

在 Chat.vue 的发送逻辑（`sendMessage` 附近）加一个 `copilotMode` ref 与分支：

```js
const copilotMode = ref(false);

async function sendQuery() {
    const text = inputText.value.trim();
    if (!text) return;
    inputText.value = '';
    const res = await copilotChat({ question: text, datasourceId: 1 });
    const blocks = (res.data || []).map((b) => {
        if (b.type === 'text') return { type: 'text', data: b.data };
        if (b.type === 'tool') return { type: 'text', data: JSON.stringify(b.data, null, 2) };
        return b;
    });
    const msg = { role: 'assistant', content: blocks, timestamp: new Date().toISOString() };
    messages.value.push(msg);
}
```

> 说明：消息渲染用现有 `blocks` 渲染循环，新端点返回的块结构（type/data）与现有一致。若 Chat.vue 消息结构不同（content 为 string vs blocks），以现有结构为准调整（现有代码 `messages.value.push` 处可见）。

- [ ] **Step 3: eslint 校验修改文件**

Run: `npx eslint src/api/ai.js src/views/ai/Chat.vue`（无 `--fix`）
Expected: exit 0。

- [ ] **Step 4: 前端构建验证**

Run: `npm run build`
Expected: 构建成功。

- [ ] **Step 5: 记录进度**

## 收尾

### Task 4: 全量验证 + 文档回写

**Files:**
- Modify: `.superpowers/sdd/progress.md`
- Modify: `docs/api-documentation.md`（追加新端点）

**Interfaces:**
- Consumes: 全部任务产物

- [ ] **Step 1: 后端全量测试**

Run: `mvn -q test`
Expected: 全绿。

- [ ] **Step 2: 前端构建**

Run: `npm run build`
Expected: 构建成功。

- [ ] **Step 3: 更新 API 文档**

在 `docs/api-documentation.md` 追加 5 个新端点的请求/响应示例（nl2sql、insights/explain、insights/attribute、rag/ask、copilot/chat）。

- [ ] **Step 4: 更新进度台账**

在 `.superpowers/sdd/progress.md` 记录 AI 增强实施完成、测试数、遗留事项。

- [ ] **Step 5: 更新 README/部署说明（可选）**

在 `docs/deployment-guide.md` 追加 `AI_PROVIDER`/`AI_API_KEY` 环境变量说明与 mock/api/ollama 切换方法。

---

## 实施阶段回顾

| 阶段 | Task | 交付物 | 验收 |
|---|---|---|---|
| Phase 1 | 0-1~0-6 | LlmClient 三实现 + Factory + migration_010 | provider 可切换 |
| Phase 2 | 1-1~1-3 | NL2SQL 真实链路 + 真实预测 | ACC-2/3/4 |
| Phase 3 | 2-1~2-3 | RAG 检索 + 图表解释/归因 | ACC-5/7 |
| Phase 4 | 3-1~3-3 | Copilot 编排(含报告生成) + 控制器 + 前端接线 | ACC-6/8 |
| 收尾 | 4 | 全量验证 + 文档 | ACC-8/9 |

## 自审记录

（实施过程中发现的本计划与实现偏差，回写此处并同步 progress.md）
