package ai.businessintelligence.metric.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.metric.entity.MetricAlertRule;
import ai.businessintelligence.metric.service.MetricAlertService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/metrics/alerts")
public class MetricAlertController {

    @Autowired private MetricAlertService metricAlertService;

    @GetMapping
    public ApiResponse<?> list() {
        return ApiResponse.ok(metricAlertService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) {
        return ApiResponse.ok(metricAlertService.get(id));
    }

    @GetMapping("/{id}/logs")
    public ApiResponse<?> logs(@PathVariable Long id) {
        return ApiResponse.ok(metricAlertService.logs(id));
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody MetricAlertRule rule) {
        return ApiResponse.ok(metricAlertService.create(rule));
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody MetricAlertRule rule) {
        return ApiResponse.ok(metricAlertService.update(id, rule));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        metricAlertService.delete(id);
        return ApiResponse.ok();
    }

    /** 手动触发一次评估（也用于前端“立即检测”按钮）。 */
    @PostMapping("/{id}/evaluate")
    public ApiResponse<?> evaluate(@PathVariable Long id) {
        return ApiResponse.ok(metricAlertService.evaluate(id));
    }
}
