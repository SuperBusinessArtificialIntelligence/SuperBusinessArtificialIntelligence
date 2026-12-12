package ai.businessintelligence.system.controller;

import ai.businessintelligence.system.entity.Tenant;
import ai.businessintelligence.system.service.TenantService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/system/tenants")
@PreAuthorize("hasRole('ADMIN')")
public class TenantController {
    @Autowired private TenantService tenantService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(tenantService.list()); }

    @PostMapping
    public ApiResponse<?> create(@RequestBody Tenant tenant) { return ApiResponse.ok(tenantService.create(tenant)); }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) { return ApiResponse.ok(tenantService.get(id)); }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody Tenant tenant) {
        tenant.setId(id);
        return ApiResponse.ok(tenantService.update(tenant));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) { tenantService.delete(id); return ApiResponse.ok(); }
}
