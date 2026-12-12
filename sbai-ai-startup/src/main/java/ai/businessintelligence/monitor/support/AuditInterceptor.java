package ai.businessintelligence.monitor.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 敏感操作审计拦截器：登录/SSO、数据查询、图表取数、看板访问、报表导出等。
 *
 * <p>统一在 {@link AuditWebConfig} 按路径注册；成功/失败按 <b>HTTP 状态 + 业务码</b>双口径判定：
 * 本项目的业务失败统一返回 {@code HTTP 200 + {"code":500,"message":...}}
 * （如 SSO LDAP 登录失败），仅看 HTTP 状态会误记"成功"。响应体由
 * {@link AuditBodyCaptureFilter} 包 {@link AuditResponseWrapper} 捕获（缓冲有上限），
 * 解析 {@code code} 字段：code 存在且 ≠ 200 → 记为失败。
 *
 * <p>detail 为结构化 JSON：{@code {"method":"POST","httpStatus":200,"bizCode":500,"message":"..."}}。
 */
@Component
public class AuditInterceptor implements HandlerInterceptor {

    private static final String START_ATTR = AuditInterceptor.class.getName() + ".start";
    private static final int MAX_MESSAGE_LEN = 200;
    private static final ObjectMapper BODY_MAPPER = new ObjectMapper();

    @Autowired private AuditRecorder recorder;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        request.setAttribute(START_ATTR, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler, Exception ex) {
        Object started = request.getAttribute(START_ATTR);
        if (started == null) {
            return;
        }
        int duration = (int) Math.max(0, System.currentTimeMillis() - (Long) started);
        request.removeAttribute(START_ATTR);

        String uri = request.getRequestURI();
        String action = actionOf(request.getMethod(), uri);
        String resourceType = resourceTypeOf(uri);
        String resourceId = resourceIdOf(uri);

        int httpStatus = response.getStatus();
        Integer bizCode = null;
        String message = null;
        if (response instanceof AuditResponseWrapper wrapper) {
            String body = wrapper.capturedBody();
            if (body != null && !body.isBlank()) {
                try {
                    JsonNode node = BODY_MAPPER.readTree(body);
                    if (node != null && node.isObject() && node.has("code") && node.get("code").isNumber()) {
                        bizCode = node.get("code").asInt();
                        if (node.hasNonNull("message")) {
                            message = truncate(node.get("message").asText());
                        }
                    }
                } catch (Exception ignored) {
                    // 非 JSON 响应体（CSV/静态内容）不解析业务码，按 HTTP 状态判定
                }
            }
        }

        boolean ok = ex == null && httpStatus < 400 && (bizCode == null || bizCode == 200);
        String detail = detailJson(methodOf(request), httpStatus, bizCode, message);
        recorder.record(action, resourceType, resourceId, detail, ok ? 1 : 0, duration);
    }

    static String detailJson(String method, int httpStatus, Integer bizCode, String message) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("method", method);
        detail.put("httpStatus", httpStatus);
        if (bizCode != null) {
            detail.put("bizCode", bizCode);
        }
        if (message != null && !message.isBlank()) {
            detail.put("message", truncate(message));
        }
        try {
            return BODY_MAPPER.writeValueAsString(detail);
        } catch (Exception e) {
            return method + " httpStatus=" + httpStatus;
        }
    }

    private static String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() <= MAX_MESSAGE_LEN ? text : text.substring(0, MAX_MESSAGE_LEN);
    }

    /** URI 段 → 资源类型（auth/datasource/chart/dashboard/report）。 */
    static String resourceTypeOf(String uri) {
        List<String> segments = segments(uri);
        for (String candidate : List.of("auth", "sso", "datasources", "charts", "dashboards", "reports")) {
            int index = segments.indexOf(candidate);
            if (index >= 0) {
                return candidate;
            }
        }
        return segments.size() > 2 ? segments.get(2) : "unknown";
    }

    /** 取路径中的资源 ID：/api/v1/{type}/{id}/... → id。 */
    static String resourceIdOf(String uri) {
        List<String> segments = segments(uri);
        for (int i = 2; i < segments.size(); i++) {
            if (segments.get(i).matches("\\d+")) {
                return segments.get(i);
            }
        }
        return null;
    }

    static String actionOf(String method, String uri) {
        String resourceType = resourceTypeOf(uri);
        if (uri.endsWith("/ldap/login")) return "LDAP_LOGIN";
        if (uri.endsWith("/login")) return "LOGIN";
        if (uri.endsWith("/logout")) return "LOGOUT";
        if (uri.endsWith("/register")) return "REGISTER";
        if (uri.endsWith("/refresh")) return "TOKEN_REFRESH";
        if (uri.endsWith("/ldap/login")) return "LDAP_LOGIN";
        if (uri.endsWith("/oauth/callback")) return "OAUTH_LOGIN";
        if (uri.endsWith("/view")) return "DASHBOARD_VIEW";
        if (uri.endsWith("/data")) return "CHART_DATA_QUERY";
        if (uri.endsWith("/filter-values")) return "FILTER_VALUES_QUERY";
        if (uri.endsWith("/export")) return "REPORT_EXPORT";
        if (uri.endsWith("/query")) return "DATA_QUERY";
        if (uri.endsWith("/test")) return "CONNECTION_TEST";
        return method + "_" + resourceType.toUpperCase();
    }

    private String methodOf(HttpServletRequest request) {
        return request.getMethod();
    }

    private static List<String> segments(String uri) {
        List<String> out = new ArrayList<>();
        for (String part : uri.split("/")) {
            if (!part.isBlank()) out.add(part);
        }
        return out;
    }
}
