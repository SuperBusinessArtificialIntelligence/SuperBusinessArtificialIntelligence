package ai.businessintelligence.visual.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.visual.dto.DashboardChartLinkRequest;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.Dashboard;
import ai.businessintelligence.visual.service.DashboardService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboards")
public class DashboardController {

    @Autowired private DashboardService dashboardService;

    @GetMapping
    public ApiResponse<List<Dashboard>> list(@RequestParam(required = false) String search) {
        return ApiResponse.ok(dashboardService.list(search));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable Long id) {
        return ApiResponse.ok(dashboardService.get(id));
    }

    @GetMapping("/{id}/charts")
    public ApiResponse<List<Chart>> charts(@PathVariable Long id) {
        return ApiResponse.ok(dashboardService.charts(id));
    }

    @PostMapping("/{id}/charts")
    public ApiResponse<List<Chart>> linkCharts(@PathVariable Long id, @RequestBody DashboardChartLinkRequest request) {
        return ApiResponse.ok(dashboardService.linkCharts(id, request == null ? null : request.getChartIds()));
    }

    @DeleteMapping("/{id}/charts/{chartId}")
    public ApiResponse<List<Chart>> unlinkChart(@PathVariable Long id, @PathVariable Long chartId) {
        return ApiResponse.ok(dashboardService.unlinkChart(id, chartId));
    }

    @PostMapping
    public ApiResponse<Dashboard> create(@RequestBody Dashboard request) {
        return ApiResponse.ok(dashboardService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Dashboard> update(@PathVariable Long id, @RequestBody Dashboard request) {
        return ApiResponse.ok(dashboardService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dashboardService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<Dashboard> publish(@PathVariable Long id) {
        return ApiResponse.ok(dashboardService.publish(id));
    }

    @PostMapping("/{id}/clone")
    public ApiResponse<Dashboard> clone(@PathVariable Long id) {
        return ApiResponse.ok(dashboardService.clone(id));
    }
}
