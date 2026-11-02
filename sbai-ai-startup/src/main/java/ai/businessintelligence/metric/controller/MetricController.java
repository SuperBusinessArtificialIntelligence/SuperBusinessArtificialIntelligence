package ai.businessintelligence.metric.controller;

import ai.businessintelligence.metric.entity.MetricDefinition;
import ai.businessintelligence.metric.service.MetricService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/metrics")
public class MetricController {
    @Autowired private MetricService metricService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(metricService.list()); }

    @PostMapping
    public ApiResponse<?> create(@RequestBody MetricDefinition m) { return ApiResponse.ok(metricService.create(m)); }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) { return ApiResponse.ok(metricService.get(id)); }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody MetricDefinition m) {
        m.setId(id);
        return ApiResponse.ok(metricService.update(m));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) { metricService.delete(id); return ApiResponse.ok(); }

    @PostMapping("/{id}/calculate")
    public ApiResponse<?> calculate(@PathVariable Long id) { metricService.calculate(id); return ApiResponse.ok(); }

    @GetMapping("/{id}/values")
    public ApiResponse<?> values(@PathVariable Long id,
                                 @RequestParam(required = false) String periodType,
                                 @RequestParam(required = false) String start,
                                 @RequestParam(required = false) String end) {
        return ApiResponse.ok(metricService.getValues(id));
    }
}
