package ai.businessintelligence.system.controller;

import ai.businessintelligence.system.service.LicenseService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/license")
public class LicenseController {
    @Autowired private LicenseService licenseService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(licenseService.list()); }
}
