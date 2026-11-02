package ai.businessintelligence.integration.embed.controller;

import ai.businessintelligence.integration.embed.EmbedTokenService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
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
        return ApiResponse.ok(Map.of("token", embedTokenService.generateToken(dashboardId, userId, permissions)));
    }

    @PostMapping("/validate")
    public ApiResponse<?> validate(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(embedTokenService.validateToken(String.valueOf(body.get("token"))));
    }

    @GetMapping("/apps")
    public ApiResponse<?> listApps() { return ApiResponse.ok(embedTokenService.list()); }

    @PostMapping("/apps")
    public ApiResponse<?> createApp(@RequestBody Map<String, Object> app) { return ApiResponse.ok(embedTokenService.createApp(app)); }

    @PutMapping("/apps/{id}")
    public ApiResponse<?> updateApp(@PathVariable Long id, @RequestBody Map<String, Object> app) {
        return ApiResponse.ok(embedTokenService.updateApp(id, app));
    }

    @DeleteMapping("/apps/{id}")
    public ApiResponse<?> deleteApp(@PathVariable Long id) {
        return embedTokenService.deleteApp(id) ? ApiResponse.ok() : ApiResponse.fail(404, "app not found");
    }

    /** 生成 iframe / JS SDK / Web Component 嵌入代码（baseUrl 取请求 Host） */
    @PostMapping("/apps/{id}/code")
    public ApiResponse<?> generateCode(@PathVariable Long id,
                                       @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> options = body == null ? Map.of() : body;
        return ApiResponse.ok(embedTokenService.generateEmbedCode(id, options));
    }

    @GetMapping("/sdk-snippet")
    public ApiResponse<?> sdkSnippet() {
        return ApiResponse.ok(embedTokenService.sdkSnippet());
    }
}
