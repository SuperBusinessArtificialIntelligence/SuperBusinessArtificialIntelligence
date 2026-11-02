package ai.businessintelligence.visual.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.service.ChartService;
import java.util.List;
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
@RequestMapping("/api/v1/charts")
public class ChartController {

    @Autowired private ChartService chartService;

    @GetMapping
    public ApiResponse<List<Chart>> list() {
        return ApiResponse.ok(chartService.list());
    }

    @GetMapping("/types")
    public ApiResponse<List<Map<String, Object>>> types() {
        return ApiResponse.ok(chartService.types());
    }

    @GetMapping("/{id}")
    public ApiResponse<Chart> get(@PathVariable Long id) {
        return ApiResponse.ok(chartService.get(id));
    }

    @PostMapping
    public ApiResponse<Chart> create(@RequestBody Chart request) {
        return ApiResponse.ok(chartService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Chart> update(@PathVariable Long id, @RequestBody Chart request) {
        return ApiResponse.ok(chartService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        chartService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/data")
    public ApiResponse<Map<String, Object>> data(@PathVariable Long id, @RequestBody(required = false) ChartDataRequest request) {
        return ApiResponse.ok(chartService.getData(id, request));
    }
}
