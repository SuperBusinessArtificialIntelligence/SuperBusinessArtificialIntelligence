package ai.businessintelligence.ai.controller;

import ai.businessintelligence.ai.entity.AiModel;
import ai.businessintelligence.ai.service.AiModelService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai/models")
@PreAuthorize("hasRole('ADMIN')")
public class AiModelController {
    @Autowired private AiModelService aiModelService;
    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(aiModelService.list()); }
    @PostMapping
    public ApiResponse<?> create(@RequestBody AiModel m) { return ApiResponse.ok(aiModelService.create(m)); }
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody AiModel m) { m.setId(id); return ApiResponse.ok(aiModelService.update(m)); }
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) { aiModelService.delete(id); return ApiResponse.ok(); }
}
