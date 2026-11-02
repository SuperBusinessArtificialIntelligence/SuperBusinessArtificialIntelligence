package ai.businessintelligence.ai.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * Agentic Analytics 起步：自治调查编排。
 * 步骤：NL2SQL 取数 → 异常点检测 → 归因提示 → 结论摘要（可解释的多步报告）。
 */
@Service
public class AiInvestigateService {

    private final ObjectProvider<Nl2SqlService> nl2SqlService;
    private final ObjectProvider<InsightService> insightService;

    public AiInvestigateService(ObjectProvider<Nl2SqlService> nl2SqlService,
                                ObjectProvider<InsightService> insightService) {
        this.nl2SqlService = nl2SqlService;
        this.insightService = insightService;
    }

    public Map<String, Object> investigate(Long dataSourceId, String question, Integer maxSteps) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("缺少调查问题 question");
        }
        int steps = maxSteps == null ? 4 : Math.min(Math.max(maxSteps, 1), 8);
        List<Map<String, Object>> stepsLog = new ArrayList<>();

        Map<String, Object> step1 = step("understand", "理解问题并拆解调查目标");
        step1.put("question", question);
        step1.put("plan", List.of("生成查询", "扫描异常", "尝试归因", "汇总结论"));
        stepsLog.add(step1);

        Object queryResult = null;
        try {
            Nl2SqlService nl2 = nl2SqlService.getIfAvailable();
            if (nl2 != null) {
                queryResult = nl2.execute(dataSourceId, question);
            }
            Map<String, Object> step2 = step("query", "执行 NL2SQL 取数");
            step2.put("ok", queryResult != null);
            stepsLog.add(step2);
        } catch (Exception e) {
            Map<String, Object> step2 = step("query", "执行 NL2SQL 取数");
            step2.put("ok", false);
            step2.put("error", e.getMessage());
            stepsLog.add(step2);
        }

        Object insight = null;
        try {
            InsightService insights = insightService.getIfAvailable();
            if (insights != null && queryResult != null) {
                insight = insights.explain(queryResult);
            }
            Map<String, Object> step3 = step("anomaly", "扫描异常与波动");
            step3.put("ok", insight != null);
            stepsLog.add(step3);
        } catch (Exception e) {
            Map<String, Object> step3 = step("anomaly", "扫描异常与波动");
            step3.put("ok", false);
            step3.put("error", e.getMessage());
            stepsLog.add(step3);
        }

        Map<String, Object> step4 = step("conclude", "汇总调查结论");
        stepsLog.add(step4);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("question", question);
        report.put("dataSourceId", dataSourceId);
        report.put("steps", stepsLog);
        report.put("query", queryResult);
        report.put("insight", insight);
        report.put("conclusion", conclusion(question, queryResult, insight));
        report.put("generatedAt", LocalDateTime.now().toString());
        report.put("mode", "agentic-investigate-v1");
        report.put("maxSteps", steps);
        return report;
    }

    private Map<String, Object> step(String name, String title) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("name", name);
        s.put("title", title);
        s.put("at", LocalDateTime.now().toString());
        return s;
    }

    private String conclusion(String question, Object query, Object insight) {
        if (query == null && insight == null) {
            return "未能完成自动调查：取数与洞察均不可用，请检查数据源与 AI 配置。问题：" + question;
        }
        if (insight != null) {
            return "已完成取数与异常扫描。问题：" + question + "；详见 insight 与 query 步骤输出。";
        }
        return "已完成取数，但洞察步骤未产出。问题：" + question + "；请结合 query 结果人工确认。";
    }
}
