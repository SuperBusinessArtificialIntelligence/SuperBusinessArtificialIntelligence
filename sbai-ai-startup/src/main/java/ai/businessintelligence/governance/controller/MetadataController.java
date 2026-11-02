package ai.businessintelligence.governance.controller;

import ai.businessintelligence.governance.service.MetadataService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/governance/metadata")
public class MetadataController {
    @Autowired private MetadataService metadataService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(metadataService.list()); }

    @GetMapping("/search")
    public ApiResponse<?> search(@RequestParam String q) { return ApiResponse.ok(metadataService.search(q)); }

    @PostMapping("/sync/{datasourceId}")
    public ApiResponse<?> sync(@PathVariable Long datasourceId) { metadataService.sync(datasourceId); return ApiResponse.ok(); }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) { return ApiResponse.ok(metadataService.getById(id)); }

    @GetMapping("/{id}/columns")
    public ApiResponse<?> columns(@PathVariable Long id) { return ApiResponse.ok(metadataService.getColumns(id)); }
}
