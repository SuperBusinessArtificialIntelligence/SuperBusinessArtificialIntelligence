package ai.businessintelligence.monitor.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 审计拦截路径注册：登录/SSO、数据查询、图表取数、看板访问、报表导出、连接测试。
 * 后续新增敏感端点时在此追加路径即可。
 */
@Configuration
public class AuditWebConfig implements WebMvcConfigurer {

    @Autowired private AuditInterceptor auditInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auditInterceptor)
            .addPathPatterns(
                "/api/v1/auth/login",
                "/api/v1/auth/logout",
                "/api/v1/auth/register",
                "/api/v1/auth/refresh",
                "/api/v1/auth/sso/ldap/login",
                "/api/v1/auth/sso/oauth/callback",
                // 数据查询与元数据
                "/api/v1/datasources/query",
                "/api/v1/datasources/query/async",
                "/api/v1/datasources/query/async/*",
                "/api/v1/datasources/query/export-csv",
                "/api/v1/datasources/*/query",
                "/api/v1/datasources/*/test",
                "/api/v1/datasources/*/tables",
                "/api/v1/datasources/*/columns",
                // 数据源管理（敏感变更）
                "/api/v1/datasources",
                "/api/v1/datasources/*",
                "/api/v1/datasources/*/acl",
                "/api/v1/datasources/*/acl/*",
                // 图表与看板
                "/api/v1/charts/*/data",
                "/api/v1/charts/filter-values",
                "/api/v1/charts/*/export-csv",
                "/api/v1/charts/preview",
                "/api/v1/dashboards/*/view",
                "/api/v1/dashboards/*/export",
                "/api/v1/dashboards/import",
                "/api/v1/dashboards/*/acl",
                "/api/v1/dashboards/*/acl/*",
                // 报表
                "/api/v1/reports/*/export",
                // 用户与权限管理（敏感变更）
                "/api/v1/users",
                "/api/v1/users/*",
                "/api/v1/users/roles",
                "/api/v1/users/roles/*",
                "/api/v1/users/roles/*/permissions",
                // 系统管理（敏感变更）
                "/api/v1/system/tenants",
                "/api/v1/system/tenants/*",
                "/api/v1/system/configs/*",
                "/api/v1/license",
                "/api/v1/embed/apps",
                "/api/v1/embed/apps/*",
                "/api/v1/monitor/cache/flush",
                "/api/v1/monitor/cache/status"
            );
    }
}
