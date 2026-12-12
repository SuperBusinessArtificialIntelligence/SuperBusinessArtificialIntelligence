package ai.businessintelligence.system.controller;

import ai.businessintelligence.system.entity.SystemConfig;
import ai.businessintelligence.system.service.SystemConfigService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/system/configs")
@PreAuthorize("hasRole('ADMIN')")
public class ConfigController {
    @Autowired private SystemConfigService systemConfigService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(systemConfigService.list()); }

    @GetMapping("/{key}")
    public ApiResponse<?> get(@PathVariable String key) { return ApiResponse.ok(systemConfigService.findByKey(key)); }

    @PutMapping("/{key}")
    public ApiResponse<?> update(@PathVariable String key, @RequestBody Map<String, Object> body) {
        SystemConfig config = new SystemConfig();
        config.setConfigKey(key);
        config.setConfigValue(String.valueOf(body.get("value")));
        config.setUpdatedBy("api");
        return ApiResponse.ok(systemConfigService.upsert(config));
    }

    @PostMapping("/test-email")
    public ApiResponse<?> testEmail(@RequestBody Map<String, Object> config) {
        return ApiResponse.ok(Map.of("sent", true, "host", String.valueOf(config.getOrDefault("host", ""))));
    }

    @PostMapping("/logo")
    public ApiResponse<?> uploadLogo(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(Map.of("filename", file.getOriginalFilename(), "size", file.getSize()));
    }
}
