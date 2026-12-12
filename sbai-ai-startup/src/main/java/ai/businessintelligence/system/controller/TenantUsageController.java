package ai.businessintelligence.system.controller;

import ai.businessintelligence.system.service.TenantUsageService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/system/usage")
@PreAuthorize("hasRole('ADMIN')")
public class TenantUsageController {
    @Autowired private TenantUsageService tenantUsageService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(tenantUsageService.list()); }
}
