package ai.businessintelligence.governance.controller;

import ai.businessintelligence.governance.service.LineageService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/governance/lineage")
public class LineageController {
    @Autowired private LineageService lineageService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(lineageService.list()); }

    @GetMapping("/{tableId}")
    public ApiResponse<?> byTable(@PathVariable Long tableId) { return ApiResponse.ok(lineageService.getLineage(tableId)); }
}
