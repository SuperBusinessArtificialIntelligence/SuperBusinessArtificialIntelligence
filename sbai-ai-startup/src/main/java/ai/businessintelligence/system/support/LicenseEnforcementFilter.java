package ai.businessintelligence.system.support;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.system.service.LicenseService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * License 强制拦截（商业双轨）：{env:SBAI_LICENSE_ENFORCE} 开启后，
 * 授权无效/过期/签名不匹配时拒绝业务 API（403），放行白名单（认证/授权管理/健康检查）。
 * 未开启时仅影响 /license 接口的校验结果展示，不拦截请求（开发/演示兼容）。
 */
public class LicenseEnforcementFilter extends OncePerRequestFilter {

    private static final List<String> WHITELIST_PREFIXES = List.of(
        "/api/v1/auth/", "/api/v1/license", "/api/v1/monitor/health", "/error", "/favicon.ico");

    private final LicenseService licenseService;
    private final boolean enforceEnabled;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();

    public LicenseEnforcementFilter(LicenseService licenseService, boolean enforceEnabled) {
        this.licenseService = licenseService;
        this.enforceEnabled = enforceEnabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (enforceEnabled && request.getRequestURI().startsWith("/api/")
                && !isWhitelisted(request.getRequestURI()) && !licenseService.isUsable()) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.fail(403, "授权无效或已过期：" + activeMessage())));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private String activeMessage() {
        try {
            String message = licenseService.check().getMessage();
            return message == null ? "请导入有效授权" : message;
        } catch (Exception e) {
            return "请导入有效授权";
        }
    }

    private boolean isWhitelisted(String uri) {
        return WHITELIST_PREFIXES.stream().anyMatch(p -> uri.equals(p) || uri.startsWith(p));
    }
}
