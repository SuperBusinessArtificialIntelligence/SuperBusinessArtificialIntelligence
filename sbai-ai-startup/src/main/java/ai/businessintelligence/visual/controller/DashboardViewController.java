package ai.businessintelligence.visual.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.visual.service.DashboardViewStatsService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboards")
public class DashboardViewController {

    @Autowired private DashboardViewStatsService viewStatsService;

    @PostMapping("/{id}/view")
    public ApiResponse<Map<String, Object>> recordView(@PathVariable Long id) {
        return ApiResponse.ok(viewStatsService.recordView(id));
    }

    @GetMapping("/{id}/stats")
    public ApiResponse<Map<String, Object>> stats(@PathVariable Long id) {
        return ApiResponse.ok(viewStatsService.stats(id));
    }
}
