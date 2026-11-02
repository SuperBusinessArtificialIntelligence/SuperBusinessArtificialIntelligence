package ai.businessintelligence.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ForecastInsightToolTest {

    private final ForecastService forecastService = new ForecastService();
    private final InsightService insightService = new InsightService();
    private final ToolExecutor toolExecutor = new ToolExecutor();

    @Test
    @DisplayName("forecast 返回 forecast 键且默认为空预测结果")
    void forecastReturnsForecastKey() {
        Map<String, Object> result = forecastService.forecast(new int[]{1, 2, 3});
        assertThat(result).containsKey("forecast");
        assertThat((List<?>) result.get("forecast")).isEmpty();
    }

    @Test
    @DisplayName("explain 返回 explanation 键")
    void explainReturnsExplanation() {
        Map<String, Object> result = insightService.explain(Map.of("rows", 10));
        assertThat(result).containsEntry("explanation", "Data insight analysis");
    }

    @Test
    @DisplayName("attribute 返回 attributes 键且默认为空归因列表")
    void attributeReturnsEmptyAttributes() {
        Map<String, Object> result = insightService.attribute(Map.of());
        assertThat(result).containsKey("attributes");
        assertThat((List<?>) result.get("attributes")).isEmpty();
    }

    @Test
    @DisplayName("ToolExecutor 回显工具名与执行状态")
    void toolExecutorEchoesToolName() {
        Map<String, Object> result = toolExecutor.execute("query_metrics", Map.of("metricId", 1L), 9L);
        assertThat(result).containsEntry("tool", "query_metrics").containsEntry("result", "executed");
    }
}
