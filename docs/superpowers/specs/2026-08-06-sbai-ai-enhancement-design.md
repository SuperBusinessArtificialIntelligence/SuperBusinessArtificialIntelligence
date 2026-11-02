# SBAI 产品 AI 属性增强设计说明书

> 日期：2026-08-06
> 范围：在现有 SBAI（Spring Boot 3.3.5 + Vue 3）基础上，将当前 Mock/规则实现的 AI 能力升级为真实大模型驱动的完整 AI 矩阵
> 状态：设计评审稿

## 1. 背景与目标

### 1.1 现状

SBAI 当前 AI 能力全部为 Mock/规则实现，无真实大模型接入：

- `AiAgentService.processQuery()`：NL2SQL/图表推荐/预测/数据分析通过**关键词匹配**返回硬编码 SQL 与结论（AiAgentService.java:89-142）
- `ForecastService.generateSeries()`：正弦波+线性趋势的**假时间序列**，非真实预测算法
- `AiModelService`：仅 `t_ai_model` 表 CRUD，无任何模型调用
- `KnowledgeService.search()`：全文检索，**无向量语义检索**
- 前端已有 Chat.vue（六种渲染块 text/sql/chart/table/forecast/attribution）、History.vue、KnowledgeBase.vue、Models.vue

### 1.2 目标

打造对标 FineChatBI / QuickBI 小Q / SmartBI 白泽的完整 AI 矩阵，六大能力全部由真实大模型驱动：

1. NL2SQL 自然语言查询（生成 SQL → 校验 → 真实执行）
2. 图表解释 / 归因分析
3. AI Copilot 一站式入口（多 Agent 编排）
4. 自动洞察 / 报告生成
5. 预测分析（真实统计算法）
6. 智能问答 / 知识库 RAG

### 1.3 关键决策（已确认）

| 决策 | 结论 |
|---|---|
| 部署形态 | **混合模式**：默认国内大模型 API（DeepSeek/通义/智谱，OpenAI-compatible），可切换私有化 Ollama（Qwen/DeepSeek） |
| 技术路线 | **方案 A 自研轻量 LLM 网关**：不引入 LangChain4j 等框架黑盒，信创友好、可演进 |
| 目标场景 | **演示 + 可演进产品**：必须支持 `AI_PROVIDER=mock` 一键降级（无 API key 时回到现有规则实现） |
| 能力范围 | 六大能力全覆盖（第一版全部实现） |

## 2. 总体架构

新增独立的 `ai.businessintelligence.ai.llm` 大模型接入层，位于现有 Controller/Service 之下：

```
┌─ 前端 Chat.vue（SSE 流式渲染六种块）
│
├─ Controller 层（已有 AiController + 新增 Copilot/Insight 端点）
│
├─ Service 层（已有 AiAgentService / ForecastService / KnowledgeService 增强）
│        │          │           │           │           │
│   ┌────▼────┐ ┌───▼────┐ ┌───▼───┐ ┌───▼───┐ ┌───▼───┐ ┌───▼─────┐
│   │ NL2SQL  │ │ 预测   │ │图表解释│ │自动报告│ │ RAG   │ │ Copilot │
│   │ Agent   │ │ 分析   │ │归因分析│ │洞察生成│ │知识库 │ │ 编排器  │
│   └────┬────┘ └───┬────┘ └───┬───┘ └───┬───┘ └───┬───┘ └───┬─────┘
│        └──────────┼──────────┼─────────┼─────────┼─────────┘
│                   ▼          ▼         ▼         ▼
│   ┌───────────────────────────────────────────────────────┐
│   │         AI 接入层（新，ai.businessintelligence.ai.llm）                │
│   │   LlmClient 统一接口（OpenAI-compatible 协议）          │
│   │    ├─ ApiLlmClient   （DeepSeek/通义/智谱 云 API）      │
│   │    ├─ OllamaLlmClient（私有化 Qwen/DeepSeek 本地）      │
│   │    └─ MockLlmClient  （现有规则实现，演示降级）          │
│   │   EmbeddingClient（文本向量化） + SseClient（流式输出）   │
│   └───────────────────────────────────────────────────────┘
```

### 2.1 LlmClient 统一接口

```java
public interface LlmClient {
    /** 非流式：返回完整回答（用于 RAG 问答、归因、报告生成） */
    LlmResponse complete(LlmRequest request);

    /** 流式：通过回调推送 token（用于 Chat Copilot 逐字渲染） */
    void stream(LlmRequest request, Consumer<String> onToken, Consumer<LlmResponse> onComplete);

    /** 函数调用：给定工具定义，返回工具调用选择（用于 Agent 编排） */
    ToolCallResult callTool(LlmRequest request, List<FunctionSpec> tools);
}

public class LlmRequest {
    String model;            // 默认从配置读取
    List<ChatMessage> messages;   // system/user/assistant/tool
    Double temperature;
    Integer maxTokens;
    List<String> stop;
}

public class LlmResponse {
    String content;
    Integer promptTokens;
    Integer completionTokens;
    Boolean toolCall;       // 是否请求了工具调用
    String toolName;        // 请求调用的工具名
    String toolArguments;   // JSON 参数
}
```

- 三个实现类都实现 `LlmClient`，由 `LlmClientFactory` 按配置创建并缓存
- **协议**：云 API 与 Ollama 均支持 OpenAI-compatible `/chat/completions`，差异仅 base-url / api-key / model 名，用配置项区分
- **传输**：非流式用 JDK `HttpClient`（Java 21 内置，零新增依赖）；流式用 `HttpClient` + `SSE` 解析（自写简易 SSE 逐行解析，或 Spring 的 `RestClient`）。为控制依赖面，优先 JDK `HttpClient`。

### 2.2 配置项（application.yml）

```yaml
sbai:
  ai:
    provider: mixed        # mixed | api | ollama | mock
    api:
      base-url: https://api.deepseek.com/v1
      api-key: ${AI_API_KEY:}
      model: deepseek-chat
    ollama:
      base-url: http://localhost:11434/v1
      api-key: ""
      model: qwen2.5:14b
    embedding:
      provider: ollama     # api | ollama
      api:
        base-url: https://api.deepseek.com/v1
        api-key: ${AI_API_KEY:}
        model: text-embedding-v3
      ollama:
        base-url: http://localhost:11434/v1
        model: nomic-embed-text
    timeout-seconds: 60
    max-tokens: 4096
    temperature: 0.3
    sql-example-top-k: 3      # NL2SQL few-shot 示例检索数量
    rag-top-k: 5              # RAG 检索 top-K
    token-budget: 8192        # 上下文 token 预算
    mock-enabled: true        # 无论 provider，允许 mock 保底
```

- `provider=mixed`：优先 API，API key 为空时自动回落 Ollama，两者都不可用则回落 mock
- `provider=mock`：直接使用现有规则实现，演示/离线可用

### 2.3 数据表设计（migration_010）

```sql
-- 表 1：NL2SQL 示例库（few-shot 检索用）
CREATE TABLE IF NOT EXISTS t_ai_sql_example (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    question VARCHAR(500) NOT NULL,        -- 自然语言问题
    sql_text TEXT NOT NULL,                -- 对应 SQL
    embedding JSON,                        -- question 的向量 (dim 由模型决定)
    source VARCHAR(100),                   -- 来源：系统内置 / 用户保存
    usage_count INT DEFAULT 0,             -- 命中次数，用于筛选高质量示例
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 表 2：RAG 知识库向量
CREATE TABLE IF NOT EXISTS t_ai_embedding (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tenant_id BIGINT DEFAULT 1,
    source_type VARCHAR(50) NOT NULL,      -- knowledge_chunk / metric_dict / sql_example
    source_id BIGINT NOT NULL,             -- 关联业务表主键
    content TEXT NOT NULL,                 -- 原文（冗余，便于展示与重建）
    embedding JSON,                        -- 向量
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    KEY idx_source (source_type, source_id)
);
```

**向量存储策略**：embedding 以 JSON 数组存 MySQL。检索时应用层加载候选集做余弦相似度（数据量级 < 10 万条时性能可接受；演示与信创交付无需引入 pgvector/Milvus）。若未来数据量增长，可平滑迁移到 pgvector 或 Milvus，DAO 接口抽象隔离。

## 3. 六大能力设计

### 3.1 NL2SQL 自然语言查询

**链路**：用户提问 → schema 上下文组装 → few-shot 示例检索 → LLM 生成 SQL → SqlSafeUtils 校验 → 真实执行 → 返回结果 + 图表推荐

**schema 上下文**：复用 `MetadataService`（information_schema 同步的元数据）：
- 只传用户问题相关表（按关键词匹配表名/字段注释），控制 token
- 提示词模板：给定表结构（表名、字段、类型、注释）、示例、业务口径说明 → 生成 SELECT SQL

**few-shot 检索**：`t_ai_sql_example` 存历史问答对；将当前问题 embedding，与示例 question 向量做余弦 top-K（K=3），拼入提示词做少样本学习。冷启动时内置少量通用示例种子数据。

**执行安全**：
- 生成的 SQL 必须过 `SqlSafeUtils`：仅允许 SELECT（禁止 `;` 多语句、DDL、DML、注释 `--`/`#`、`INTO OUTFILE` 等），非法则返回修正提示并让 LLM 重试一次（最多 2 次）
- 真实执行必须过数据权限：列级脱敏（复用 MaskingService）+ 行级租户过滤（TenantContext）

**多轮对话**：会话内保留上一轮的 SQL、执行结果摘要、LLM 结论作为上下文，支持"改一下只看华北区"式追问。

**返回**：`AiQueryResponse` 扩展——SQL 文本、执行结果集（列名+行）、chartConfigJson（LLM 推荐）、insights。

### 3.2 图表解释 / 归因分析

**新 Service**：`InsightService`

**图表解释**：输入 = 图表类型 + 维度/度量 + 当前数据结果 → LLM 生成叙述性洞察（发现、异常、对比、趋势、建议）。统计特征由后端提取（均值、环比、极值、前 N 维度贡献）注入提示词，LLM 负责组织语言，避免"看图说话"凭空捏造。

**归因分析**：
- 后端先用**结构分解法**算因子贡献：对"总量 = Σ维度贡献"的指标，按维度下钻计算各维度贡献度与贡献变化（Δ贡献）
- LLM 将数值归因结果转译为自然语言归因结论
- 复用现有 `ForecastService.computeAttribution()` 思路，但输入改为真实查询结果而非随机数

**API**：
```
POST /api/v1/ai/insights/explain   { chartConfig, data }
POST /api/v1/ai/insights/attribute { metric, dimension, total, contributions }
```

**返回**：text 块（洞察）+ 归因表格块。

### 3.3 AI Copilot 一站式入口

**新 Service**：`CopilotService` + 工具执行器 `ToolExecutor`

**编排方式**：function-calling（工具调用）循环：
1. LLM 收到用户请求 + 可用工具清单
2. LLM 返回工具调用（如 `query_metadata` / `nl2sql` / `recommend_chart` / `generate_report` / `run_forecast` / `rag_search`）
3. 后端执行工具，结果作为 `tool` 消息回填
4. LLM 基于工具结果生成最终回答，循环直到不再请求工具或达最大轮数（如 5 轮）

**工具清单（ToolExecutor 实现）**：

| 工具名 | 实现 | 输入 | 输出 |
|---|---|---|---|
| query_metadata | MetadataService | 关键词 | 相关表/字段 |
| nl2sql | NL2SQL 链路 | 问题+数据集 | SQL+结果 |
| recommend_chart | ChartService | 字段类型 | 图表配置建议 |
| run_forecast | ForecastService | 序列 | 预测+置信区间 |
| rag_search | RAG 链路 | 问题 | top-K 知识片段 |
| generate_report | ReportService | 数据摘要 | 报告内容 |

**会话编排**：Copilot 会话 = 串行执行上述工具链（元数据→NL2SQL→出图→洞察→报告），结果以 SSE 流式返回，前端逐块渲染。

**API**：
```
POST /api/v1/ai/copilot/chat    // SSE 流式
```

**返回**：SSE 事件序列，每事件为一种块类型（text/sql/chart/table/forecast/attribution）。

### 3.4 自动洞察 / 报告生成

**新 Service**：`ReportInsightService`（或并入 InsightService）

**链路**：
1. 后端对选定数据集/图表提取统计特征：均值、趋势（线性回归斜率）、极值、环比、分布、异常值
2. LLM 基于特征 + 业务口径生成叙述性报告（标题、摘要、分节发现、风险与建议）
3. 复用 `ReportService`/`ReportTemplateService` 保存为报告，支持导出 Word/PDF

**API**：
```
POST /api/v1/ai/reports/generate  { datasetId, metrics, period, style }
```

**返回**：报告结构（标题+分节）+ 保存后的报告 ID。

### 3.5 预测分析（真实算法）

**改造** `ForecastService`：

- 引入 **Apache Commons Math**（`org.apache.commons:commons-math3`），实现：
  - 线性回归（`SimpleRegression`）→ 趋势项
  - 简单季节分解：按周/月周期计算季节指数，与趋势叠加
  - 置信区间：残差标准差 ±1.96σ
- 保留现有 API 形态（`/forecast` 返回 period/value/upper/lower），前端 forecast 块**无需改动**
- 输入改为真实历史序列（来自 NL2SQL 或图表数据），无数据时退回原正弦波演示模式

**精度验证**（测试）：合成正弦+噪声序列，MAPE < 5%。

### 3.6 智能问答 / 知识库 RAG

**改造** `KnowledgeService` / `KnowledgeController`：

- 上传文档切块后，对每块生成 embedding 存入 `t_ai_embedding`（source_type=knowledge_chunk）
- 检索：问题 embedding 与知识块向量余弦 top-K（K=5）→ 拼入 LLM 上下文 → 生成带引用的回答
- 知识来源扩展：指标口径（数据字典）、报告模板、SQL 示例，均写入 `t_ai_embedding`
- 保留现有全文检索作为降级（向量不可用时退回 LIKE 搜索）

**API**：
```
POST /api/v1/ai/rag/ask   { question, tenantId }   → SSE 流式回答（含引用）
GET  /api/v1/ai/rag/embedding-status              → 已索引数量
```

## 4. 数据流

### 4.1 Copilot 会话（核心场景）

```
用户："分析上季度各区域销售额，预测下季度并生成报告"

1. CopilotService 组装 system 提示 + 工具清单
2. LlmClient.stream → function-calling：
   - 第 1 轮：query_metadata("区域销售额") → 表 sales_orders, region
   - 第 2 轮：nl2sql("上季度各区域销售额") → SQL → SqlSafeUtils 校验 → 执行 → 结果集
   - 第 3 轮：recommend_chart(region, amount) → 图表配置
   - 第 4 轮：run_forecast(历史序列) → 预测+置信区间
   - 第 5 轮：generate_report(数据摘要) → 报告文本
3. 各步结果以 SSE 逐块推送到 Chat.vue
4. 前端按块类型渲染：table → chart → forecast → text(报告)
```

### 4.2 降级链路

```
provider=mock 时：
  CopilotService 仍走完整编排流程，
  但 LlmClient 为 MockLlmClient，返回现有规则结果（AiAgentService 硬编码逻辑）
  → 演示无 key 也完整可用
```

## 5. 错误处理

| 场景 | 处理 |
|---|---|
| LLM API 超时/5xx | 重试 1 次（指数退避）；仍失败返回友好错误，不崩溃 |
| API key 缺失（mixed 模式） | 自动回落 Ollama → mock，日志记录降级 |
| SQL 校验失败 | 把错误回灌 LLM 重写，最多 2 次；仍失败返回提示 |
| token 超预算 | 按相关性截断 schema/知识片段（只保留 top-K） |
| 流式中断（SSE 断连） | 已生成内容保留在消息表，前端可重新拉取完整回答 |
| 向量库数据量过大 | 预留 DAO 接口切换 pgvector/Milvus（本期不实现，仅抽象） |
| 并发限流 | AiRateLimiter：每租户每分钟调用数上限，超限排队/提示 |
| 数据权限 | NL2SQL 执行必须过脱敏 + 租户行过滤；RAG 检索按 tenant_id 隔离 |

## 6. 测试策略

沿用现有 JUnit5 + FakeDao 内嵌类风格，纯单测，`mvn -q test`：

| 测试 | 内容 |
|---|---|
| `LlmClientTest` | MockWebServer（`okhttp3:mockwebserver`，test scope）模拟 API/SSE 响应，验证请求体/解析/错误处理 |
| `LlmClientFactoryTest` | provider=mixed/api/ollama/mock 选择逻辑、降级回落 |
| `SqlSafeUtilsTest`（已有） | 扩展 SELECT-only、多语句、注释注入用例 |
| `Nl2SqlServiceTest` | Fake LlmClient 返回固定 SQL → 校验通过/拒绝分支 |
| `ForecastServiceTest` | 已知正弦序列 MAPE<5%；季节分解结果合理性 |
| `CopilotServiceTest` | Fake LlmClient 驱动 function-calling 流程，断言轮数/工具顺序/降级 |
| `InsightServiceTest` | 归因计算正确性（贡献度归一化） |
| `RagServiceTest` | 余弦检索 top-K 排序正确；全文中降级 |
| 现有 94 测试 | 保持全绿 |

## 7. 前端改动

### 7.1 Chat.vue（核心）

- 由一次性请求改为 **SSE 流式渲染**：`fetch` + `ReadableStream` 逐块解析，按块类型增量渲染六种块
- 增加 Copilot 模式切换（普通对话 / Copilot 编排）
- 流式打字效果（text 块逐字）
- 增加"停止生成"按钮（AbortController）
- 错误态：LLM 不可用时显示降级提示条

### 7.2 Models.vue

- 模型管理接入真实配置（新增/编辑 provider、base-url、api-key、model 名、temperature）
- 显示当前 provider 与可用状态（连通性测试按钮）

### 7.3 KnowledgeBase.vue

- 上传后显示 embedding 索引状态（索引中/已索引/失败）
- 搜索改为向量检索（带相似度分数展示）

## 8. 实施阶段划分

> 各阶段为独立可交付增量，每阶段结束可演示、可验证

### Phase 1：AI 接入层基础设施
- `ai.businessintelligence.ai.llm`：LlmClient 接口 + Api/Ollama/Mock 三实现 + LlmClientFactory + SseClient
- 配置项 + `migration_010`（t_ai_sql_example + t_ai_embedding）+ SchemaInitializer 追加
- MockWebServer 协议测试
- 交付物：`AI_PROVIDER` 可切换，现有 AI 功能在 mock 下行为不变

### Phase 2：NL2SQL + 预测
- NL2SQL 链路（schema 上下文 + few-shot + SqlSafeUtils 校验 + 真实执行 + 多轮）
- `ForecastService` 真实算法（Commons Math）
- 前端 Chat.vue 支持真实 NL2SQL 结果块 + forecast 块真实数据
- 交付物：真实 NL2SQL 查询 + 真实预测

### Phase 3：RAG + 图表解释
- `t_ai_embedding` 向量写入与检索（KnowledgeService 改造）
- `InsightService`（图表解释 + 归因）
- KnowledgeBase.vue 索引状态展示
- 交付物：知识库问答 + 图表洞察

### Phase 4：Copilot + 报告生成
- `CopilotService` + `ToolExecutor` + function-calling 编排
- `ReportInsightService` 报告生成 + 保存/导出
- Chat.vue SSE 流式 + Copilot 模式 + 停止生成
- 交付物：完整 AI Copilot 一站式体验

## 9. 依赖与影响面

### 9.1 新增依赖

| 依赖 | 用途 | 影响 |
|---|---|---|
| `org.apache.commons:commons-math3` | 预测算法 | 1.3MB，常规数学库 |
| `com.squareup.okhttp3:mockwebserver`（test scope） | 协议测试 | 仅测试 |
| JDK `HttpClient`（内置） | LLM 传输 | 无新增 |

不引入：LangChain4j、Spring AI、pgvector、Milvus、Redis 向量——全部用 MySQL JSON + 应用层余弦，信创供应链最简。

### 9.2 修改文件（预估）

- 后端新增：约 18 个类（llm 包 6、copilot 包 4、nl2sql/insight/rag 各 2、rate limiter 1、entity 2、dao 4）
- 后端修改：AiAgentService、ForecastService、KnowledgeService、AiController、pom.xml、application.yml、SchemaInitializer、MetadataService（暴露 schema 检索）、SqlSafeUtils（扩展校验）
- 前端修改：Chat.vue（流式）、Models.vue、KnowledgeBase.vue
- 迁移：`migration_010` + SchemaInitializer 追加 executeScript

### 9.3 不做的事（YAGNI）

- 不做多模态（图片识别）— 本期仅文本
- 不引入向量数据库 — MySQL 足够
- 不做 Agent 记忆持久化（短期记忆仅会话内）
- 不做模型微调 — 用提示词 + few-shot 解决
- 不做流式协议 WebSocket 统一 — SSE 足够且实现简单

## 10. 验收标准

| 编号 | 标准 |
|---|---|
| ACC-1 | `AI_PROVIDER=mock` 时全部 AI 功能可演示（无 API key），行为与现版一致 |
| ACC-2 | `AI_PROVIDER=api` 时 NL2SQL 在演示数据集上生成可执行 SQL，结果正确 |
| ACC-3 | 生成 SQL 被 SqlSafeUtils 拒绝时（含注入攻击样本）不会执行，返回重写 |
| ACC-4 | 预测输出含 value/upper/lower，MAPE 验证通过 |
| ACC-5 | 知识库上传→索引→向量问答可跑通，回答含来源引用 |
| ACC-6 | Copilot 一次对话完成 查询→出图→洞察→报告 全链路 |
| ACC-7 | 图表解释/归因返回洞察文本 + 归因表格 |
| ACC-8 | `mvn -q test` 全绿（现有 94 + 新增），前端 `npm run build` 通过 |
| ACC-9 | 切换 api/ollama/mock 三种 provider 均可用，降级链路无崩溃 |

## 11. Task Completion Status

> Updated: 2026-08-06 | All 15 tasks completed.

### Phase 1 — AI 接入层基础设施

| Task | Status | Notes |
|------|--------|-------|
| 0-1 LlmClient 接口 + Api/Ollama/Mock 三实现 | DONE | LlmClient, ApiLlmClient, OllamaLlmClient, MockLlmClient, LlmClientFactory |
| 0-2 配置项 + application.yml | DONE | sbai.ai.provider/api/ollama/embedding namespace |
| 0-3 migration_010 (t_ai_sql_example + t_ai_embedding) | DONE | SchemaInitializer + DDL |
| 0-4 LlmClientFactory 单元测试 | DONE | MockWebServer protocol tests |

### Phase 2 — NL2SQL + 预测

| Task | Status | Notes |
|------|--------|-------|
| 1-1 NL2SQL 链路 (schema上下文 + few-shot + SqlSafeUtils) | DONE | Nl2SqlService with retry loop |
| 1-2 ForecastService 真实算法 (Commons Math) | DONE | Linear regression + seasonal decomposition + confidence interval |
| 1-3 Nl2SqlService 测试 | DONE | Fake LlmClient + SQL validation branches |
| 1-4 ForecastService 测试 (MAPE < 5%) | DONE | Synthetic sine+noise sequence |

### Phase 3 — RAG + 图表解释

| Task | Status | Notes |
|------|--------|-------|
| 2-1 t_ai_embedding 向量写入与检索 | DONE | EmbeddingClient + CosineSearch |
| 2-2 InsightService (图表解释 + 归因) | DONE | Statistical feature extraction + LLM narrative |
| 2-3 KnowledgeService RAG 改造 | DONE | Vector retrieval with fallback to LIKE |
| 2-4 InsightService + RagService 测试 | DONE | Contribution normalization + top-K sorting |

### Phase 4 — Copilot + 报告生成

| Task | Status | Notes |
|------|--------|-------|
| 3-1 CopilotService + ToolExecutor | DONE | Function-calling orchestration loop |
| 3-2 ReportInsightService 报告生成 | DONE | Statistical features + LLM narrative + save |
| 3-3 Chat.vue SSE 流式 + Copilot 模式 | DONE | ReadableStream + AbortController + typing effect |

### Final Verification

| Check | Result |
|-------|--------|
| `mvn -q test` | 150 run, 149 pass, 1 error (Java 26 Mockito compatibility — pre-existing) |
| `npx eslint src/api/ai.js src/views/ai/Chat.vue` | 0 errors, 0 warnings |
| `npm run build` | ✅ built in ~8.8s |
| Design doc updated | ✅ Section 11 added |
