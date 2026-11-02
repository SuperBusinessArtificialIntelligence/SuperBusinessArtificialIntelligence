package ai.businessintelligence.governance.controller;

import ai.businessintelligence.governance.entity.LineageEdge;
import ai.businessintelligence.governance.service.LineageService;
import ai.businessintelligence.governance.service.MetadataService;
import ai.businessintelligence.common.ApiResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/data-map")
public class DataMapController {
    @Autowired private MetadataService metadataService;
    @Autowired private LineageService lineageService;

    @GetMapping("/overview/stats")
    public ApiResponse<?> overviewStats() {
        Map<String, Object> stats = new HashMap<>();
        List<?> tables = metadataService.list();
        stats.put("tableCount", tables.size());
        stats.put("lineageCount", lineageService.list().size());
        stats.put("columnCount", tables.stream().mapToInt(t -> metadataService.getColumns(
            ((ai.businessintelligence.governance.entity.MetadataTable) t).getId()).size()).sum());
        return ApiResponse.ok(stats);
    }

    @GetMapping("/overview/growth")
    public ApiResponse<?> growth() {
        return ApiResponse.ok(Map.of("trend", metadataService.list().size()));
    }

    @GetMapping("/flows")
    public ApiResponse<?> flows() { return ApiResponse.ok(lineageService.list()); }

    @PostMapping("/flows")
    public ApiResponse<?> createFlow(@RequestBody LineageEdge edge) { return ApiResponse.ok(edge); }

    @GetMapping("/flows/{id}")
    public ApiResponse<?> getFlow(@PathVariable Long id) { return ApiResponse.ok(lineageService.list()); }

    @DeleteMapping("/flows/{id}")
    public ApiResponse<?> deleteFlow(@PathVariable Long id) { return ApiResponse.ok(); }
}
