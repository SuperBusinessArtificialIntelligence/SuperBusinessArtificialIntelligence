package ai.businessintelligence.monitor.support;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 审计响应体捕获过滤器：对 /api/v1/ 下请求包装 {@link AuditResponseWrapper}，
 * 使 {@link AuditInterceptor} 能解析 HTTP 200 + 业务码失败（如 SSO LDAP 登录失败）。
 *
 * <p>包装本身零行为差异（字节先透传后镜像、缓冲有上限），非 /api/v1 路径直接放行，
 * 避免影响静态资源与 Actuator。
 */
@Component
public class AuditBodyCaptureFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        chain.doFilter(request, new AuditResponseWrapper(response));
    }
}
