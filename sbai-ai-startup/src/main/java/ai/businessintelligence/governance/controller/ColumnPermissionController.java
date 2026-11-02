package ai.businessintelligence.governance.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.governance.entity.ColumnPermission;
import ai.businessintelligence.governance.service.ColumnPermissionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/governance/column-permissions")
public class ColumnPermissionController {

    @Autowired private ColumnPermissionService columnPermissionService;

    @GetMapping
    public ApiResponse<?> list() {
        return ApiResponse.ok(columnPermissionService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) {
        return ApiResponse.ok(columnPermissionService.get(id));
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody ColumnPermission rule) {
        return ApiResponse.ok(columnPermissionService.create(rule));
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ColumnPermission rule) {
        rule.setId(id);
        return ApiResponse.ok(columnPermissionService.update(rule));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        columnPermissionService.delete(id);
        return ApiResponse.ok();
    }
}
