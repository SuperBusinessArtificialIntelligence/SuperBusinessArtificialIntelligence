package ai.businessintelligence.ai.controller;

import ai.businessintelligence.ai.entity.*;
import ai.businessintelligence.ai.service.*;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {
    @Autowired private AiAgentService aiAgentService;
    @Autowired private Nl2SqlService nl2SqlService;
    @Autowired private RagService ragService;
    @Autowired private InsightService insightService;
    @Autowired private ForecastService forecastService;
    @Autowired private CopilotService copilotService;
    @Autowired private AiInvestigateService aiInvestigateService;

    @PostMapping("/sessions")
    public ApiResponse<?> createSession(@RequestBody AiSessionCreateRequest req) {
        return ApiResponse.ok(aiAgentService.createSession(1L, req.getTitle(), req.getAgentType()));
    }
    @GetMapping("/sessions")
    public ApiResponse<?> listSessions() { return ApiResponse.ok(aiAgentService.listSessions(1L)); }
    @GetMapping("/sessions/{id}")
    public ApiResponse<?> getSession(@PathVariable Long id) { return ApiResponse.ok(aiAgentService.getSession(id)); }
    @DeleteMapping("/sessions/{id}")
    public ApiResponse<?> deleteSession(@PathVariable Long id) { aiAgentService.deleteSession(id); return ApiResponse.ok(); }
    @PostMapping("/sessions/{id}/messages")
    public ApiResponse<?> sendMessage(@PathVariable Long id, @RequestBody AiMessageRequest req) {
        return ApiResponse.ok(aiAgentService.sendMessage(id, req.getContent()));
    }
    @GetMapping("/sessions/{id}/messages")
    public ApiResponse<?> getMessages(@PathVariable Long id) { return ApiResponse.ok(aiAgentService.getMessages(id)); }
    @PostMapping("/nl2sql")
    public ApiResponse<?> nl2sql(@RequestBody AiQueryRequest req) {
        return ApiResponse.ok(nl2SqlService.execute(req.getDataSourceId(), req.getQuestion()));
    }
    @PostMapping("/insight/explain")
    public ApiResponse<?> explain(@RequestBody Object data) { return ApiResponse.ok(insightService.explain(data)); }
    @PostMapping("/insights/explain")
    public ApiResponse<?> explainAlias(@RequestBody Object data) { return ApiResponse.ok(insightService.explain(data)); }
    @PostMapping("/insights/attribute")
    public ApiResponse<?> attribute(@RequestBody Object data) { return ApiResponse.ok(insightService.attribute(data)); }
    @PostMapping("/forecast")
    public ApiResponse<?> forecast(@RequestBody Object data) { return ApiResponse.ok(forecastService.forecast(data)); }
    @GetMapping("/forecast")
    public ApiResponse<?> forecastGet() { return ApiResponse.ok(forecastService.forecast(null)); }
    /** 异常检测（z-score + IQR 双口径，真实统计） */
    @PostMapping("/anomalies")
    public ApiResponse<?> anomalies(@RequestBody Object data) { return ApiResponse.ok(forecastService.detectAnomalies(data)); }
    @GetMapping("/attribution")
    public ApiResponse<?> attribution() { return ApiResponse.ok(insightService.attribute(null)); }
    @PostMapping("/query")
    public ApiResponse<?> query(@RequestBody AiQueryRequest req) {
        return ApiResponse.ok(nl2SqlService.execute(req.getDataSourceId(), req.getQuestion()));
    }
    @PostMapping("/rag/ask")
    public ApiResponse<?> ragAsk(@RequestBody Map<String, Object> body) {
        Long dsId = body.get("dataSourceId") == null ? null : Long.valueOf(String.valueOf(body.get("dataSourceId")));
        String question = String.valueOf(body.getOrDefault("question", body.getOrDefault("query", "")));
        return ApiResponse.ok(ragService.answer(dsId, question));
    }
    @PostMapping("/copilot/chat")
    public ApiResponse<?> copilotChat(@RequestBody Map<String,String> req) {
        return ApiResponse.ok(copilotService.chat(req.get("question"), 1L));
    }

    /** Agentic 自动调查：NL2SQL + 异常扫描 + 归因提示 + 结论 */
    @PostMapping("/investigate")
    public ApiResponse<?> investigate(@RequestBody Map<String, Object> body) {
        Long dsId = body.get("dataSourceId") == null ? null : Long.valueOf(String.valueOf(body.get("dataSourceId")));
        String question = String.valueOf(body.getOrDefault("question", body.getOrDefault("query", "")));
        Integer maxSteps = body.get("maxSteps") == null ? null : Integer.valueOf(String.valueOf(body.get("maxSteps")));
        return ApiResponse.ok(aiInvestigateService.investigate(dsId, question, maxSteps));
    }
}
