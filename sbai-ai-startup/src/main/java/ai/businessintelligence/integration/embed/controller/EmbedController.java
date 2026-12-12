package ai.businessintelligence.integration.embed.controller;

import ai.businessintelligence.integration.embed.EmbedTokenService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/embed")
public class EmbedController {
    @Autowired private EmbedTokenService embedTokenService;

    @PostMapping("/token")
    public ApiResponse<?> generateToken(@RequestBody Map<String, Object> body) {
        Long dashboardId = Long.valueOf(String.valueOf(body.getOrDefault("dashboardId", 0)));
        Long userId = Long.valueOf(String.valueOf(body.getOrDefault("userId", 1)));
        String permissions = String.valueOf(body.getOrDefault("permissions", "view"));
        Long appId = body.get("appId") == null ? null
            : Long.valueOf(String.valueOf(body.get("appId")));
        String token = appId != null
            ? embedTokenService.generateToken(appId, dashboardId, userId, permissions)
            : embedTokenService.generateToken(dashboardId, userId, permissions);
        return ApiResponse.ok(Map.of("token", token, "appId", appId == null ? "global" : appId));
    }

    @PostMapping("/validate")
    public ApiResponse<?> validate(@RequestBody Map<String, Object> body) {
        Long dashboardId = body.get("dashboardId") == null ? null
            : Long.valueOf(String.valueOf(body.get("dashboardId")));
        return ApiResponse.ok(embedTokenService.validateToken(String.valueOf(body.get("token")), dashboardId));
    }

    @GetMapping("/apps")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> listApps() { return ApiResponse.ok(embedTokenService.list()); }

    @PostMapping("/apps")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> createApp(@RequestBody Map<String, Object> app) { return ApiResponse.ok(embedTokenService.createApp(app)); }

    @PutMapping("/apps/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> updateApp(@PathVariable Long id, @RequestBody Map<String, Object> app) {
        return ApiResponse.ok(embedTokenService.updateApp(id, app));
    }

    @DeleteMapping("/apps/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> deleteApp(@PathVariable Long id) {
        return embedTokenService.deleteApp(id) ? ApiResponse.ok() : ApiResponse.fail(404, "app not found");
    }

    /** 生成 iframe / JS SDK / Web Component 嵌入代码（baseUrl 取请求 Host） */
    @PostMapping("/apps/{id}/code")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> generateCode(@PathVariable Long id,
                                       @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> options = body == null ? Map.of() : body;
        return ApiResponse.ok(embedTokenService.generateEmbedCode(id, options));
    }

    @GetMapping("/sdk-snippet")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> sdkSnippet() {
        return ApiResponse.ok(embedTokenService.sdkSnippet());
    }
}
