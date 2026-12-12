package ai.businessintelligence.screenshot;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 截图 sidecar 客户端（sbai-shot，Playwright + Chromium 独立容器）。
 *
 * <p>配置（env 注入）：
 * <ul>
 *   <li>{@code sbai.screenshot.enabled}（{env:SBAI_SHOT_ENABLED}，默认 false）——sidecar 未部署时功能整体关闭；</li>
 *   <li>{@code sbai.screenshot.base-url}（{env:SBAI_SHOT_URL}，默认 http://localhost:9500）；</li>
 *   <li>{@code sbai.screenshot.secret}（{env:SBAI_SHOT_SECRET}）——必须与 sidecar 一致，未配置视为不可用；</li>
 *   <li>{@code sbai.screenshot.app-url}（{env:SBAI_SHOT_APP_URL}）——前端可访问地址，用于拼看板渲染 URL。</li>
 * </ul>
 * 所有失败以 IllegalStateException 抛出（调用方降级处理，绝不阻塞主链路）。
 */
@Component
public class ScreenshotClient {

    private static final Logger log = LoggerFactory.getLogger(ScreenshotClient.class);

    @Value("${sbai.screenshot.enabled:false}")
    private boolean enabled;

    @Value("${sbai.screenshot.base-url:http://localhost:9500}")
    private String baseUrl;

    @Value("${sbai.screenshot.secret:}")
    private String secret;

    @Value("${sbai.screenshot.app-url:http://localhost/}")
    private String appUrl;

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build();

    public boolean isAvailable() {
        return enabled && secret != null && !secret.isBlank();
    }

    public String appUrl() {
        return appUrl == null || appUrl.isBlank() ? "http://localhost/" : appUrl;
    }

    /** 看板渲染 URL（history 路由：{app}/visualize/view/{id}）。 */
    public String dashboardViewUrl(Long dashboardId) {
        String base = appUrl();
        return base.replaceAll("/$", "") + "/visualize/view/" + dashboardId;
    }

    /** 页面截图 → 图像字节（png）。 */
    public byte[] screenshot(String url, String token, int width, int height, boolean fullPage, long waitMs) {
        Map<String, Object> body = new HashMap<>();
        body.put("url", url);
        body.put("width", width);
        body.put("height", height);
        body.put("format", "png");
        body.put("fullPage", fullPage);
        body.put("waitMs", waitMs);
        if (token != null && !token.isBlank()) {
            body.put("token", token);
        }
        return post("/shot", body);
    }

    /** 页面 PDF 字节（报表截图附件预留）。 */
    public byte[] pdf(String url, String token, long waitMs) {
        Map<String, Object> body = new HashMap<>();
        body.put("url", url);
        body.put("waitMs", waitMs);
        if (token != null && !token.isBlank()) {
            body.put("token", token);
        }
        return post("/pdf", body);
    }

    private byte[] post(String path, Map<String, Object> body) {
        if (!isAvailable()) {
            throw new IllegalStateException("截图服务未启用（SBAI_SHOT_ENABLED/SBAI_SHOT_SECRET）");
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl.replaceAll("/$", "") + path))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("x-shot-key", secret)
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("截图服务返回 " + response.statusCode());
            }
            return response.body();
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("截图 sidecar 调用失败 url={} : {}", body.get("url"), e.getMessage());
            throw new IllegalStateException("截图服务不可用：" + e.getMessage());
        }
    }
}
