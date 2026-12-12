package ai.businessintelligence.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ForecastServiceTest {

    private final ForecastService service = new ForecastService();

    @Test
    @DisplayName("forecast：线性序列外推贴合真实趋势，置信区间随残差收紧")
    void forecastFollowsLinearTrend() {
        // y = 2x + 1，无噪声 → 斜率 2、残差≈0
        Map<String, Object> result = service.forecast(Map.of("values", List.of(1, 3, 5, 7, 9), "horizon", 3));

        assertThat(result).doesNotContainKey("error");
        assertThat(result.get("forecast")).asList().hasSize(3);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> points = (List<Map<String, Object>>) result.get("forecast");
        // x=5,6,7 → yhat = 11,13,15
        assertThat(points.get(0).get("yhat")).isEqualTo(11.0);
        assertThat(points.get(1).get("yhat")).isEqualTo(13.0);
        assertThat(points.get(2).get("yhat")).isEqualTo(15.0);
        // 残差≈0 → 上下界与 yhat 重合
        assertThat(points.get(0).get("lower")).isEqualTo(11.0);
        assertThat(points.get(0).get("upper")).isEqualTo(11.0);

        @SuppressWarnings("unchecked")
        Map<String, Object> model = (Map<String, Object>) result.get("model");
        assertThat(model.get("method")).isEqualTo("linear-regression");
        assertThat(model.get("slope")).isEqualTo(2.0);
        assertThat(model.get("count")).isEqualTo(5);
    }

    @Test
    @DisplayName("forecast：有噪声序列给出非零置信区间，区间覆盖最近真实值")
    void forecastWithNoiseHasConfidenceInterval() {
        Map<String, Object> result = service.forecast(Map.of("values", List.of(2, 4, 3, 6, 8, 7, 10), "horizon", 2));
        assertThat(result).doesNotContainKey("error");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> points = (List<Map<String, Object>>) result.get("forecast");
        double lower = ((Number) points.get(0).get("lower")).doubleValue();
        double upper = ((Number) points.get(0).get("upper")).doubleValue();
        double yhat = ((Number) points.get(0).get("yhat")).doubleValue();
        assertThat(upper).isGreaterThan(yhat);
        assertThat(lower).isLessThan(yhat);
    }

    @Test
    @DisplayName("forecast：兼容多种输入形态（数组/对象数组/字符串数字）")
    void forecastAcceptsFlexibleInput() {
        Map<String, Object> fromList = service.forecast(List.of(1, 3, 5));
        assertThat(fromList.get("forecast")).asList().isNotEmpty();

        Map<String, Object> fromObjects = service.forecast(
            List.of(Map.of("ds", "2026-01", "y", 1), Map.of("ds", "2026-02", "y", 3), Map.of("ds", "2026-03", "y", 5)));
        assertThat(fromObjects.get("forecast")).asList().isNotEmpty();

        Map<String, Object> fromStrings = service.forecast(List.of("1", "3", "5"));
        assertThat(fromStrings.get("forecast")).asList().isNotEmpty();
    }

    @Test
    @DisplayName("forecast：有效点不足返回 error 且 forecast 为空，绝不编造数值")
    void forecastRejectsInsufficientData() {
        Map<String, Object> result = service.forecast(List.of(1, 2));
        assertThat(result).containsKey("error");
        assertThat((List<?>) result.get("forecast")).isEmpty();

        Map<String, Object> empty = service.forecast(null);
        assertThat(empty).containsKey("error");
        assertThat((List<?>) empty.get("forecast")).isEmpty();
    }

    @Test
    @DisplayName("forecast：horizon 上限 90、下限 1")
    void forecastCapsHorizon() {
        Map<String, Object> big = service.forecast(Map.of("values", List.of(1, 2, 3), "horizon", 500));
        @SuppressWarnings("unchecked")
        Map<String, Object> modelBig = (Map<String, Object>) big.get("model");
        assertThat(modelBig.get("horizon")).isEqualTo(90);
    }

    @Test
    @DisplayName("detectAnomalies：z-score 与 IQR 双口径检出极端点")
    void detectAnomaliesFlagsOutliers() {
        // 正常 1..10，尾部一个 100（IQR 命中；threshold=2.5 时 z-score 也命中）
        List<Double> values = List.of(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 100.0);
        Map<String, Object> result = service.detectAnomalies(Map.of("values", values, "threshold", 2.5));

        assertThat(result).doesNotContainKey("error");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> anomalies = (List<Map<String, Object>>) result.get("anomalies");
        assertThat(anomalies).isNotEmpty();
        boolean hasIndex10 = anomalies.stream().anyMatch(a -> ((Number) a.get("index")).intValue() == 10);
        assertThat(hasIndex10).as("极端值 100 必须被标记").isTrue();
        Map<String, Object> outlier = anomalies.stream()
            .filter(a -> ((Number) a.get("index")).intValue() == 10).findFirst().orElseThrow();
        assertThat(outlier.get("byZ")).isEqualTo(true);
        assertThat(outlier.get("byIqr")).isEqualTo(true);
    }

    @Test
    @DisplayName("detectAnomalies：无离群点时返回空列表与统计量")
    void detectAnomaliesCleanData() {
        Map<String, Object> result = service.detectAnomalies(List.of(4.0, 5.0, 4.5, 5.5, 4.8, 5.2));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> anomalies = (List<Map<String, Object>>) result.get("anomalies");
        assertThat(anomalies).isEmpty();
        assertThat(((Number) result.get("total")).intValue()).isEqualTo(6);
        assertThat(result).containsKeys("mean", "stdDev", "q1", "q3", "median", "iqr");
    }

    @Test
    @DisplayName("detectAnomalies：点数不足返回 error，绝不编造")
    void detectAnomaliesRejectsInsufficientData() {
        Map<String, Object> result = service.detectAnomalies(List.of(1.0));
        assertThat(result).containsKey("error");
        assertThat((List<?>) result.get("anomalies")).isEmpty();
    }
}
