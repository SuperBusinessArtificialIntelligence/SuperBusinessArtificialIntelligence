package ai.businessintelligence.integration.embed;

import ai.businessintelligence.integration.embed.dao.EmbedAppDao;
import ai.businessintelligence.integration.embed.entity.EmbedApp;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 嵌入令牌：HMAC-SHA256 签名的紧凑令牌（形如 {@code v1.<payload>.<sig>}）。
 *
 * <p>对齐 Superset guest token 的核心属性：
 * <ul>
 *   <li>签名防伪造：payload 被篡改即校验失败；</li>
 *   <li>过期时间：默认 {@code embed.expire_hours}（24h）；</li>
 *   <li>绑定资源：claims 含 dashboardId/appId，校验时核对；</li>
 *   <li>密钥来源：优先使用嵌入应用（t_embed_app）的 app_secret，未建应用时回落全局 embed.secret。</li>
 * </ul>
 */
@Service
public class EmbedTokenService {

    private static final String VERSION = "v1";

    @Value("${embed.secret:change-this-to-a-random-secret}") private String globalSecret;
    @Value("${embed.expire_hours:24}") private long expireHours;

    @Autowired(required = false)
    private EmbedAppDao embedAppDao;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<Long, Map<String, Object>> apps = new ConcurrentHashMap<>();
    private final AtomicLong appSeq = new AtomicLong(0);

    /** 按应用签名；无应用时回落全局密钥。 */
    public String generateToken(Long dashboardId, Long userId, String permissions) {
        EmbedApp app = null;
        if (embedAppDao != null && dashboardId != null) {
            List<EmbedApp> matched = embedAppDao.findEnabledByDashboardId(dashboardId);
            app = (matched == null || matched.isEmpty()) ? null : matched.get(0);
        }
        return sign(app == null ? null : app.getAppSecret(), app == null ? null : app.getId(), dashboardId, userId, permissions);
    }

    /** 指定应用签名；应用必须存在且启用。 */
    public String generateToken(Long appId, Long dashboardId, Long userId, String permissions) {
        EmbedApp app = appId == null ? null : (embedAppDao == null ? null : embedAppDao.findById(appId));
        if (app != null && app.getEnabled() != null && app.getEnabled() != 1) {
            throw new IllegalArgumentException("嵌入应用已停用：" + appId);
        }
        return sign(app == null ? null : app.getAppSecret(), appId, dashboardId, userId, permissions);
    }

    /**
     * 校验令牌：签名、过期时间与 dashboardId 绑定。
     * 返回 {valid, expired, reason, dashboardId, userId, permissions, appId}。
     */
    public Map<String, Object> validateToken(String token, Long expectedDashboardId) {
        Map<String, Object> result = new HashMap<>();
        result.put("valid", false);
        if (token == null || !token.startsWith(VERSION + ".")) {
            result.put("reason", "格式非法");
            return result;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            result.put("reason", "格式非法");
            return result;
        }
        Map<String, Object> claims;
        try {
            claims = objectMapper.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
        } catch (Exception e) {
            result.put("reason", "payload 不可解析");
            return result;
        }
        String secret = resolveSecret(claims.get("appId"));
        if (secret == null) {
            result.put("reason", "应用不存在或已停用");
            return result;
        }
        String expectedSig = hmac(parts[1], secret);
        if (!MessageDigest.isEqual(
            expectedSig.getBytes(StandardCharsets.UTF_8),
            parts[2].getBytes(StandardCharsets.UTF_8))) {
            result.put("reason", "签名不匹配");
            return result;
        }
        long exp = claims.get("exp") instanceof Number number ? number.longValue() : 0;
        if (exp > 0 && exp < System.currentTimeMillis() / 1000) {
            result.put("expired", true);
            result.put("reason", "已过期");
            return result;
        }
        Long dashboardId = toLong(claims.get("dashboardId"));
        if (expectedDashboardId != null && !expectedDashboardId.equals(dashboardId)) {
            result.put("reason", "与目标看板不匹配");
            return result;
        }
        result.put("valid", true);
        result.put("dashboardId", dashboardId);
        result.put("userId", toLong(claims.get("userId")));
        result.put("permissions", claims.get("permissions"));
        result.put("appId", toLong(claims.get("appId")));
        result.put("expireHours", expireHours);
        return result;
    }

    /** 兼容旧接口：不校验看板绑定，仅验签与过期。 */
    public Map<String, Object> validateToken(String token) {
        return validateToken(token, null);
    }

    public List<Map<String, Object>> list() {
        if (embedAppDao != null) {
            List<Map<String, Object>> out = new ArrayList<>();
            for (EmbedApp app : embedAppDao.findAll()) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", app.getId());
                item.put("name", app.getName());
                item.put("description", app.getDescription());
                item.put("dashboardId", app.getDashboardId());
                item.put("appKey", app.getAppKey());
                item.put("allowedDomains", app.getAllowedDomains());
                item.put("enabled", app.getEnabled());
                out.add(item);
            }
            return out;
        }
        return new ArrayList<>(apps.values());
    }

    public Map<String, Object> createApp(Map<String, Object> app) {
        if (embedAppDao != null) {
            EmbedApp entity = toEntity(app);
            if (isBlank(entity.getAppKey())) entity.setAppKey(UUID.randomUUID().toString().replace("-", ""));
            if (isBlank(entity.getAppSecret())) entity.setAppSecret(UUID.randomUUID().toString().replace("-", ""));
            Long id = embedAppDao.insert(entity);
            Map<String, Object> out = new HashMap<>(app);
            out.put("id", id);
            out.put("appKey", entity.getAppKey());
            out.put("appSecret", entity.getAppSecret());
            return out;
        }
        long id = appSeq.incrementAndGet();
        app.put("id", id);
        apps.put(id, app);
        return app;
    }

    public Map<String, Object> updateApp(Long id, Map<String, Object> app) {
        if (embedAppDao != null) {
            EmbedApp existing = embedAppDao.findById(id);
            if (existing == null) return null;
            apply(existing, app);
            embedAppDao.update(existing);
            Map<String, Object> out = new HashMap<>(app);
            out.put("id", id);
            return out;
        }
        Map<String, Object> existing = apps.get(id);
        if (existing == null) return null;
        app.put("id", id);
        apps.put(id, app);
        return app;
    }

    public boolean deleteApp(Long id) {
        if (embedAppDao != null) {
            return embedAppDao.delete(id) > 0;
        }
        return apps.remove(id) != null;
    }

    /** 按应用类型生成可复制的嵌入代码。 */
    public Map<String, Object> generateEmbedCode(Long appId, Map<String, Object> options) {
        Map<String, Object> app = findApp(appId);
        if (app == null) {
            throw new IllegalArgumentException("嵌入应用不存在：" + appId);
        }
        String baseUrl = String.valueOf(options.getOrDefault("baseUrl", "https://sbai.example.com"));
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        String token = options.get("token") != null
            ? String.valueOf(options.get("token"))
            : generateToken(appId, toLong(app.get("dashboardId")), 1L, "view");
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
        result.put("note", "生产环境请将 baseUrl 替换为实际 SBAI 站点地址；Token 为 HMAC 签名，服务端校验签名、过期与看板绑定");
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
              global.SbaiEmbed = { mount: mount, version: '1.1.0' };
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

    private Map<String, Object> findApp(Long appId) {
        if (embedAppDao != null) {
            EmbedApp app = embedAppDao.findById(appId);
            if (app == null) {
                return null;
            }
            Map<String, Object> out = new HashMap<>();
            out.put("id", app.getId());
            out.put("name", app.getName());
            out.put("description", app.getDescription());
            out.put("dashboardId", app.getDashboardId());
            out.put("appKey", app.getAppKey());
            out.put("allowedDomains", app.getAllowedDomains());
            out.put("enabled", app.getEnabled());
            return out;
        }
        return apps.get(appId);
    }

    private String sign(String appSecret, Long appId, Long dashboardId, Long userId, String permissions) {
        String secret = !isBlank(appSecret) ? appSecret : globalSecret;
        long now = System.currentTimeMillis() / 1000;
        Map<String, Object> claims = new HashMap<>();
        claims.put("dashboardId", dashboardId);
        claims.put("userId", userId);
        claims.put("permissions", permissions == null ? "view" : permissions);
        claims.put("appId", appId);
        claims.put("iat", now);
        claims.put("exp", now + expireHours * 3600);
        claims.put("jti", UUID.randomUUID().toString());
        try {
            String payload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(objectMapper.writeValueAsBytes(claims));
            return VERSION + "." + payload + "." + hmac(payload, secret);
        } catch (Exception e) {
            throw new IllegalStateException("嵌入令牌生成失败：" + e.getMessage(), e);
        }
    }

    private String hmac(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC 计算失败：" + e.getMessage(), e);
        }
    }

    private String resolveSecret(Object appId) {
        Long id = toLong(appId);
        if (id == null) {
            return globalSecret;
        }
        EmbedApp app = embedAppDao == null ? null : embedAppDao.findById(id);
        if (app == null || (app.getEnabled() != null && app.getEnabled() != 1)) {
            return null;
        }
        return isBlank(app.getAppSecret()) ? globalSecret : app.getAppSecret();
    }

    private EmbedApp toEntity(Map<String, Object> app) {
        EmbedApp entity = new EmbedApp();
        apply(entity, app);
        return entity;
    }

    private void apply(EmbedApp entity, Map<String, Object> app) {
        if (app.get("name") != null) entity.setName(String.valueOf(app.get("name")));
        if (app.get("description") != null) entity.setDescription(String.valueOf(app.get("description")));
        if (app.get("dashboardId") != null) entity.setDashboardId(toLong(app.get("dashboardId")));
        if (app.get("appKey") != null) entity.setAppKey(String.valueOf(app.get("appKey")));
        if (app.get("appSecret") != null) entity.setAppSecret(String.valueOf(app.get("appSecret")));
        if (app.get("allowedDomains") != null) entity.setAllowedDomains(String.valueOf(app.get("allowedDomains")));
        if (app.get("enabled") != null) entity.setEnabled(toLong(app.get("enabled")).intValue());
        if (app.get("createdBy") != null) entity.setCreatedBy(String.valueOf(app.get("createdBy")));
    }

    private Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        try {
            String text = String.valueOf(value).trim();
            return text.isEmpty() ? null : Long.parseLong(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
