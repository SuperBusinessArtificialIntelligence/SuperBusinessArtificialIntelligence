package ai.businessintelligence.system.controller;

import ai.businessintelligence.system.service.LicenseService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/license")
@PreAuthorize("hasRole('ADMIN')")
public class LicenseController {
    @Autowired private LicenseService licenseService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(licenseService.list()); }

    /** 导入签名授权密钥（仅 ADMIN）：{licenseKey}，签名校验失败 400 */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> importLicense(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(licenseService.importLicenseKey(String.valueOf(body.get("licenseKey"))));
    }
}
