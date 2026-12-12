package ai.businessintelligence.ai.service;

import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 高级分析·基础版（对齐 Superset 内置高级分析的真实统计口径，零第三方依赖）：
 *
 * <ul>
 *   <li><b>forecast</b>：最小二乘线性回归外推 + 残差标准差 95% 置信区间（±1.96σ）；
 *       输入按时间序的等间隔数值序列（x 取序号），输出逐步 {@code yhat/lower/upper}；</li>
 *   <li><b>detectAnomalies</b>：z-score（默认阈值 3.0）与 IQR（1.5 倍四分位距）双口径，
 *       任一命中即标记；输出逐点 z 分数与命中方法，绝不返回编造数值。</li>
 * </ul>
 *
 * <p>输入宽容解析：数值数组 / 数值字符串数组 / {@code [{y|value}]} 对象数组 /
 * {@code {values:[...], horizon:n}} / {@code {series:[{...}]}}；非数值项跳过，
 * 有效点不足时返回明确 error，不降级到演示输出。
 */
@Service
public class ForecastService {

    private static final int DEFAULT_HORIZON = 7;
    private static final int MAX_HORIZON = 90;
    private static final int MIN_POINTS = 3;
    private static final double Z_95 = 1.959963985;
    private static final double DEFAULT_ANOMALY_THRESHOLD = 3.0;

    public Map<String, Object> forecast(Object data) {
        Map<String, Object> result = new HashMap<>();
        List<Double> values = extractValues(data);
        if (values.size() < MIN_POINTS) {
            result.put("error", "预测至少需要 " + MIN_POINTS + " 个有效数值点，当前 " + values.size());
            result.put("forecast", List.of());
            return result;
        }
        int horizon = extractHorizon(data);

        int n = values.size();
        // 最小二乘：y = a + b*x，x 取 0..n-1
        double sumX = 0, sumY = 0, sumXY = 0, sumXX = 0;
        for (int i = 0; i < n; i++) {
            double x = i, y = values.get(i);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumXX += x * x;
        }
        double slope = (n * sumXY - sumX * sumY) / (n * sumXX - sumX * sumX);
        double intercept = (sumY - slope * sumX) / n;

        // 残差标准差（n-2 自由度）
        double residualSq = 0;
        for (int i = 0; i < n; i++) {
            double e = values.get(i) - (intercept + slope * i);
            residualSq += e * e;
        }
        double sigma = Math.sqrt(residualSq / Math.max(1, n - 2));

        List<Map<String, Object>> forecast = new ArrayList<>();
        for (int h = 1; h <= horizon; h++) {
            double xStar = n - 1 + h;
            double yhat = intercept + slope * xStar;
            Map<String, Object> point = new HashMap<>();
            point.put("index", n - 1 + h);
            point.put("yhat", round(yhat));
            point.put("lower", round(yhat - Z_95 * sigma));
            point.put("upper", round(yhat + Z_95 * sigma));
            forecast.add(point);
        }

        Map<String, Object> model = new HashMap<>();
        model.put("method", "linear-regression");
        model.put("confidence", 0.95);
        model.put("count", n);
        model.put("horizon", horizon);
        model.put("slope", round(slope));
        model.put("intercept", round(intercept));
        model.put("residualStdDev", round(sigma));
        result.put("model", model);
        result.put("forecast", forecast);
        return result;
    }

    public Map<String, Object> detectAnomalies(Object data) {
        Map<String, Object> result = new HashMap<>();
        List<Double> values = extractValues(data);
        if (values.size() < MIN_POINTS) {
            result.put("error", "异常检测至少需要 " + MIN_POINTS + " 个有效数值点，当前 " + values.size());
            result.put("anomalies", List.of());
            return result;
        }
        double threshold = extractThreshold(data);

        int n = values.size();
        double mean = 0;
        for (double v : values) mean += v;
        mean /= n;
        double variance = 0;
        for (double v : values) variance += (v - mean) * (v - mean);
        double stdDev = Math.sqrt(variance / Math.max(1, n - 1));

        List<Double> sorted = new ArrayList<>(values);
        sorted.sort(Double::compare);
        double q1 = percentile(sorted, 0.25);
        double q3 = percentile(sorted, 0.75);
        double median = percentile(sorted, 0.5);
        double iqr = q3 - q1;
        double lowerFence = q1 - 1.5 * iqr;
        double upperFence = q3 + 1.5 * iqr;

        List<Map<String, Object>> anomalies = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double v = values.get(i);
            double z = stdDev > 0 ? (v - mean) / stdDev : 0;
            boolean byZ = stdDev > 0 && Math.abs(z) >= threshold;
            boolean byIqr = v < lowerFence || v > upperFence;
            if (byZ || byIqr) {
                Map<String, Object> point = new HashMap<>();
                point.put("index", i);
                point.put("value", v);
                point.put("zScore", round(z));
                point.put("byZ", byZ);
                point.put("byIqr", byIqr);
                anomalies.add(point);
            }
        }

        result.put("anomalies", anomalies);
        result.put("total", n);
        result.put("mean", round(mean));
        result.put("stdDev", round(stdDev));
        result.put("median", round(median));
        result.put("q1", round(q1));
        result.put("q3", round(q3));
        result.put("iqr", round(iqr));
        result.put("zThreshold", threshold);
        return result;
    }

    // ---------- 输入解析（宽容口径） ----------

    private List<Double> extractValues(Object data) {
        List<Double> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        if (data instanceof Collection<?> collection) {
            for (Object item : collection) collectItem(item, out);
            return out;
        }
        if (data instanceof Map<?, ?> map) {
            Object values = map.containsKey("values") ? map.get("values") : map.get("series");
            if (values instanceof Collection<?> collection) {
                for (Object item : collection) collectItem(item, out);
            }
        }
        return out;
    }

    private void collectItem(Object item, List<Double> out) {
        if (item == null) {
            return;
        }
        if (item instanceof Number number) {
            out.add(number.doubleValue());
            return;
        }
        if (item instanceof Map<?, ?> map) {
            for (String key : List.of("y", "value", "v")) {
                Object v = map.get(key);
                if (v instanceof Number number) {
                    out.add(number.doubleValue());
                    return;
                }
            }
            return;
        }
        if (item instanceof String s && !s.isBlank()) {
            try {
                out.add(Double.parseDouble(s.trim()));
            } catch (NumberFormatException ignored) {
                // 非数值字符串跳过，不编造数据
            }
        }
    }

    private int extractHorizon(Object data) {
        if (data instanceof Map<?, ?> map && map.get("horizon") instanceof Number number) {
            return Math.max(1, Math.min(MAX_HORIZON, number.intValue()));
        }
        return DEFAULT_HORIZON;
    }

    private double extractThreshold(Object data) {
        if (data instanceof Map<?, ?> map && map.get("threshold") instanceof Number number) {
            return Math.max(1.0, Math.min(10.0, number.doubleValue()));
        }
        return DEFAULT_ANOMALY_THRESHOLD;
    }

    /** 线性插值百分位（与 Excel PERCENTILE.INC 一致）。 */
    private static double percentile(List<Double> sorted, double p) {
        int n = sorted.size();
        if (n == 1) {
            return sorted.get(0);
        }
        double pos = p * (n - 1);
        int low = (int) Math.floor(pos);
        int high = (int) Math.ceil(pos);
        if (low == high) {
            return sorted.get(low);
        }
        double frac = pos - low;
        return sorted.get(low) * (1 - frac) + sorted.get(high) * frac;
    }

    private static double round(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return 0;
        }
        return Math.round(v * 10000.0) / 10000.0;
    }
}
