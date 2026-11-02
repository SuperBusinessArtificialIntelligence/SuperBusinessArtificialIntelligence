package ai.businessintelligence.integration.embed;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class EmbedTokenService {
    @Value("${embed.secret:change-this-to-a-random-secret}") private String secret;
    @Value("${embed.expire_hours:24}") private long expireHours;

    private final Map<Long, Map<String, Object>> apps = new ConcurrentHashMap<>();
    private final AtomicLong appSeq = new AtomicLong(0);

    public String generateToken(Long dashboardId, Long userId, String permissions) {
        return "token-" + dashboardId + "-" + userId + "-" + Long.toHexString(System.currentTimeMillis());
    }

    public Map<String, Object> validateToken(String token) {
        Map<String, Object> r = new HashMap<>();
        boolean valid = token != null && token.startsWith("token-");
        r.put("valid", valid);
        r.put("expireHours", expireHours);
        return r;
    }

    public List<Map<String, Object>> list() { return new ArrayList<>(apps.values()); }

    public Map<String, Object> createApp(Map<String, Object> app) {
        long id = appSeq.incrementAndGet();
        app.put("id", id);
        apps.put(id, app);
        return app;
    }

    public Map<String, Object> updateApp(Long id, Map<String, Object> app) {
        Map<String, Object> existing = apps.get(id);
        if (existing == null) return null;
        app.put("id", id);
        apps.put(id, app);
        return app;
    }

    public boolean deleteApp(Long id) { return apps.remove(id) != null; }

    /** 按应用类型生成可复制的嵌入代码 */
    public Map<String, Object> generateEmbedCode(Long appId, Map<String, Object> options) {
        Map<String, Object> app = apps.get(appId);
        if (app == null) {
            throw new IllegalArgumentException("嵌入应用不存在：" + appId);
        }
        String baseUrl = String.valueOf(options.getOrDefault("baseUrl", "https://sbai.example.com"));
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        String token = options.get("token") != null
            ? String.valueOf(options.get("token"))
            : generateToken(appId, 1L, "view");
        String type = String.valueOf(app.getOrDefault("type", "iframe"));
        String dashboardId = String.valueOf(app.getOrDefault("dashboardId", appId));
        String title = String.valueOf(app.getOrDefault("name", "SBAI Embed"));
        String theme = String.valueOf(app.getOrDefault("theme", "light"));
        int height = Integer.parseInt(String.valueOf(options.getOrDefault("height", 640)));

        String embedUrl = baseUrl + "/embed/view?dashboardId=" + dashboardId + "&token=" + token + "&theme=" + theme;
        String iframe = "<iframe src=\"" + embedUrl + "\"\n"
            + "        title=\"" + title + "\"\n"
            + "        width=\"100%\" height=\"" + height + "\"\n"
            + "        frameborder=\"0\" allowfullscreen></iframe>";

        String jsSdk = "<div id=\"sbai-embed\" style=\"width:100%;height:" + height + "px\"></div>\n"
            + "<script src=\"" + baseUrl + "/embed/sbai-embed.js\"></script>\n"
            + "<script>\n"
            + "  SbaiEmbed.mount('#sbai-embed', {\n"
            + "    baseUrl: '" + baseUrl + "',\n"
            + "    dashboardId: " + dashboardId + ",\n"
            + "    token: '" + token + "',\n"
            + "    theme: '" + theme + "'\n"
            + "  });\n"
            + "</script>";

        String webComponent = "<script src=\"" + baseUrl + "/embed/sbai-embed.js\"></script>\n"
            + "<sbai-dashboard\n"
            + "  base-url=\"" + baseUrl + "\"\n"
            + "  dashboard-id=\"" + dashboardId + "\"\n"
            + "  token=\"" + token + "\"\n"
            + "  theme=\"" + theme + "\"></sbai-dashboard>";

        String code = switch (type.toLowerCase()) {
            case "js sdk", "js-sdk", "sdk" -> jsSdk;
            case "web component", "web-component", "webcomponent" -> webComponent;
            default -> iframe;
        };

        Map<String, Object> result = new HashMap<>();
        result.put("appId", appId);
        result.put("type", type);
        result.put("baseUrl", baseUrl);
        result.put("embedUrl", embedUrl);
        result.put("token", token);
        result.put("code", code);
        result.put("snippets", Map.of("iframe", iframe, "jsSdk", jsSdk, "webComponent", webComponent));
        result.put("note", "生产环境请将 baseUrl 替换为实际 SBAI 站点地址，并在服务端校验 Token 与域名白名单");
        return result;
    }

    /** 客户端 SDK 桩（供前端拷贝到静态资源目录） */
    public Map<String, Object> sdkSnippet() {
        String js = """
            (function (global) {
              function mount(selector, options) {
                var el = document.querySelector(selector);
                if (!el) throw new Error('SbaiEmbed.mount: selector not found: ' + selector);
                var base = (options.baseUrl || '').replace(/\\/$/, '');
                var iframe = document.createElement('iframe');
                iframe.src = base + '/embed/view?dashboardId=' + options.dashboardId
                  + '&token=' + encodeURIComponent(options.token || '')
                  + '&theme=' + (options.theme || 'light');
                iframe.width = '100%';
                iframe.height = (options.height || 640) + 'px';
                iframe.style.border = '0';
                iframe.allowFullscreen = true;
                el.innerHTML = '';
                el.appendChild(iframe);
                return iframe;
              }
              global.SbaiEmbed = { mount: mount, version: '1.0.0' };
              if (typeof customElements !== 'undefined') {
                customElements.define('sbai-dashboard', class extends HTMLElement {
                  connectedCallback() {
                    mount(this, {
                      baseUrl: this.getAttribute('base-url'),
                      dashboardId: this.getAttribute('dashboard-id'),
                      token: this.getAttribute('token'),
                      theme: this.getAttribute('theme') || 'light',
                      height: parseInt(this.getAttribute('height') || '640', 10)
                    });
                    this.style.display = 'block';
                    this.style.minHeight = '320px';
                  }
                });
              }
            })(window);
            """;
        Map<String, Object> result = new HashMap<>();
        result.put("file", "sbai-embed.js");
        result.put("content", js);
        return result;
    }
}
