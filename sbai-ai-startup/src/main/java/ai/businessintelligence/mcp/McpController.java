package ai.businessintelligence.mcp;

import ai.businessintelligence.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

/**
 * MCP（Model Context Protocol）端点：POST /api/v1/mcp（JSON-RPC 2.0，Streamable HTTP 单端点）。
 *
 * <p>外部 AI 客户端（Claude/ChatGPT 等）配置方式：
 * {@code {"mcpServers": {"sbai": {"url": "http://<host>:8080/api/v1/mcp", "headers": {"Authorization": "Bearer <用户JWT>"}}}}}
 *
 * <p>认证与既有平台一致（JwtAuthFilter）；工具调用全部走 数据源 ACL / RLS / 列级权限 /
 * 租户隔离 / SqlGuard 链路，无旁路。
 */
@RestController
@RequestMapping("/api/v1/mcp")
public class McpController {

    private final McpService mcpService;

    public McpController(McpService mcpService) {
        this.mcpService = mcpService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> handle(@RequestBody(required = false) Map<String, Object> message) {
        Map<String, Object> response = mcpService.handle(message);
        if (response == null) {
            // JSON-RPC 通知（无 id）：202 无响应体
            return ResponseEntity.accepted().build();
        }
        return ResponseEntity.ok(response);
    }

    /** Streamable HTTP 的 GET/SSE 长连接本版不支持：明确 405，客户端走 POST 轮询语义。 */
    @GetMapping
    public ResponseEntity<Void> sseNotSupported() {
        return ResponseEntity.status(405).header("Allow", "POST").build();
    }

    /** 供前端/网关探测 MCP 能力是否开放（登录即可读）。 */
    @PostMapping("/ping-rest")
    public ApiResponse<?> pingRest() {
        return ApiResponse.ok(Map.of("server", McpProtocol.SERVER_NAME, "version", McpProtocol.SERVER_VERSION));
    }
}
