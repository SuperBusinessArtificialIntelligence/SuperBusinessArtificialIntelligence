package ai.businessintelligence.monitor.controller;

import ai.businessintelligence.monitor.service.MonitorService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/monitor")
public class MonitorController {
    @Autowired private MonitorService monitorService;

    @GetMapping("/health")
    public ApiResponse<?> health() { return ApiResponse.ok(monitorService.getHealth()); }
    @GetMapping("/stats")
    public ApiResponse<?> stats() { return ApiResponse.ok(monitorService.getStats()); }
    @GetMapping("/cluster")
    public ApiResponse<?> cluster() { return ApiResponse.ok(monitorService.getCluster()); }
}
