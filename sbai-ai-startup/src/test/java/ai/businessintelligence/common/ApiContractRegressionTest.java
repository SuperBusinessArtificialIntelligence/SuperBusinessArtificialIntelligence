package ai.businessintelligence.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 前后端契约回归：以前端 src/api/*.js 实际调用的路径清单为基准，
 * 反射校验对应 Controller 注解映射存在，防止端点再漂移。
 */
class ApiContractRegressionTest {

    private static List<String> mappingsOf(Class<?> controller) {
        List<String> result = new ArrayList<>();
        RequestMapping classMapping = controller.getAnnotation(RequestMapping.class);
        String prefix = classMapping == null || classMapping.value().length == 0 ? "" : classMapping.value()[0];
        for (Method method : controller.getDeclaredMethods()) {
            GetMapping get = method.getAnnotation(GetMapping.class);
            if (get != null) {
                for (String p : get.value().length == 0 ? new String[]{""} : get.value()) {
                    result.add(normalize(prefix, p));
                }
            }
            PostMapping post = method.getAnnotation(PostMapping.class);
            if (post != null) {
                for (String p : post.value().length == 0 ? new String[]{""} : post.value()) {
                    result.add(normalize(prefix, p));
                }
            }
            PutMapping put = method.getAnnotation(PutMapping.class);
            if (put != null) {
                for (String p : put.value().length == 0 ? new String[]{""} : put.value()) {
                    result.add(normalize(prefix, p));
                }
            }
            DeleteMapping del = method.getAnnotation(DeleteMapping.class);
            if (del != null) {
                for (String p : del.value().length == 0 ? new String[]{""} : del.value()) {
                    result.add(normalize(prefix, p));
                }
            }
            PatchMapping patch = method.getAnnotation(PatchMapping.class);
            if (patch != null) {
                for (String p : patch.value().length == 0 ? new String[]{""} : patch.value()) {
                    result.add(normalize(prefix, p));
                }
            }
        }
        return result;
    }

    private static String normalize(String prefix, String path) {
        String full = path.isEmpty() ? prefix : prefix.replaceAll("/$", "") + "/" + path.replaceAll("^/", "");
        return full.replaceAll("/api/v1", "").replaceAll("/$", "");
    }

    private static void assertEndpoints(Class<?> controller, String... expected) {
        List<String> mappings = mappingsOf(controller);
        for (String path : expected) {
            assertThat(mappings).as("%s 缺少端点 %s", controller.getSimpleName(), path).contains(path);
        }
    }

    @Test
    @DisplayName("知识库端点对齐前端 knowledge.js")
    void knowledgeContract() {
        assertEndpoints(ai.businessintelligence.knowledge.controller.KnowledgeController.class,
            "/knowledge", "/knowledge/upload", "/knowledge/documents",
            "/knowledge/documents/{id}", "/knowledge/documents/{id}/reindex",
            "/knowledge/search", "/knowledge/settings");
    }

    @Test
    @DisplayName("指标端点对齐前端 metrics.js")
    void metricContract() {
        assertEndpoints(ai.businessintelligence.metric.controller.MetricController.class,
            "/metrics", "/metrics/{id}", "/metrics/{id}/calculate", "/metrics/{id}/values");
    }

    @Test
    @DisplayName("通知端点对齐前端 notifications.js")
    void notificationContract() {
        assertEndpoints(ai.businessintelligence.notification.controller.NotificationController.class,
            "/notifications", "/notifications/unread/count", "/notifications/read-all",
            "/notifications/{id}/read", "/notifications/{id}");
    }

    @Test
    @DisplayName("数据录入与 Excel 端点对齐前端 dataEntry.js / excel.js")
    void dataEntryAndExcelContract() {
        assertEndpoints(ai.businessintelligence.dataentry.controller.DataEntryController.class,
            "/data-entry/forms", "/data-entry/forms/{id}", "/data-entry/records", "/data-entry/records/{formId}");
        assertEndpoints(ai.businessintelligence.dataentry.controller.ExcelImportController.class,
            "/excel/import", "/excel/imports", "/excel/export", "/excel/fusion", "/excel/sheets/{importId}");
    }

    @Test
    @DisplayName("嵌入 BI 与 IM 端点对齐前端 embed.js / im.js")
    void embedAndImContract() {
        assertEndpoints(ai.businessintelligence.integration.embed.controller.EmbedController.class,
            "/embed/token", "/embed/validate", "/embed/apps", "/embed/apps/{id}");
        assertEndpoints(ai.businessintelligence.integration.im.controller.ImController.class,
            "/integration/im/config", "/integration/im/test");
    }

    @Test
    @DisplayName("治理与数据地图端点对齐前端 governance.js / datamap.js")
    void governanceAndDatamapContract() {
        assertEndpoints(ai.businessintelligence.governance.controller.MetadataController.class,
            "/governance/metadata", "/governance/metadata/search",
            "/governance/metadata/sync/{datasourceId}", "/governance/metadata/{id}");
        assertEndpoints(ai.businessintelligence.governance.controller.MaskingController.class,
            "/governance/masking", "/governance/masking/{id}");
        assertEndpoints(ai.businessintelligence.governance.controller.ColumnPermissionController.class,
            "/governance/column-permissions", "/governance/column-permissions/{id}");
        assertEndpoints(ai.businessintelligence.governance.controller.QualityController.class,
            "/governance/quality/rules", "/governance/quality/rules/{id}/execute",
            "/governance/quality/scorecard", "/governance/quality/trend", "/governance/quality/alerts");
        assertEndpoints(ai.businessintelligence.governance.controller.LineageController.class,
            "/governance/lineage", "/governance/lineage/{tableId}");
        assertEndpoints(ai.businessintelligence.governance.controller.DataMapController.class,
            "/data-map/overview/stats", "/data-map/overview/growth",
            "/data-map/flows", "/data-map/flows/{id}");
    }

    @Test
    @DisplayName("AI 附加端点对齐前端 ai.js（复数 insights、rag、query、attribution）")
    void aiExtrasContract() {
        assertEndpoints(ai.businessintelligence.ai.controller.AiController.class,
            "/ai/query", "/ai/attribution", "/ai/insights/explain", "/ai/insights/attribute",
            "/ai/rag/ask", "/ai/nl2sql", "/ai/sessions", "/ai/forecast", "/ai/anomalies");
    }

    @Test
    @DisplayName("数据源元数据、审计导出、系统配置、租户、模板市场端点存在")
    void miscContract() {
        assertEndpoints(ai.businessintelligence.datasource.controller.DataSourceController.class,
            "/datasources/{id}/schemas", "/datasources/{id}/tables",
            "/datasources/{id}/columns", "/datasources/{id}/query");
        assertEndpoints(ai.businessintelligence.monitor.controller.AuditController.class,
            "/monitor/audit-logs", "/monitor/audit-logs/stats", "/monitor/audit-logs/export");
        assertEndpoints(ai.businessintelligence.system.controller.ConfigController.class,
            "/system/configs", "/system/configs/{key}", "/system/configs/test-email", "/system/configs/logo");
        assertEndpoints(ai.businessintelligence.system.controller.TenantController.class,
            "/system/tenants", "/system/tenants/{id}");
        assertEndpoints(ai.businessintelligence.report.controller.TemplateMarketController.class,
            "/templates", "/templates/{id}", "/templates/{id}/apply");
        assertEndpoints(ai.businessintelligence.auth.controller.UserController.class,
            "/users", "/users/{id}", "/users/import", "/users/roles/{id}",
            "/users/roles/{id}/permissions");
        assertEndpoints(ai.businessintelligence.auth.controller.SsoController.class,
            "/auth/sso/status", "/auth/sso/ldap/test", "/auth/sso/ldap/login",
            "/auth/sso/oauth/authorize", "/auth/sso/oauth/callback", "/auth/sso/oauth/test",
            "/auth/sso/saml/test", "/auth/sso/saml/metadata");
        assertEndpoints(ai.businessintelligence.olap.controller.OlapController.class,
            "/olap/cubes", "/olap/cubes/{id}", "/olap/query",
            "/olap/analyses", "/olap/analyses/{id}");
        assertEndpoints(ai.businessintelligence.integration.embed.controller.EmbedController.class,
            "/embed/token", "/embed/validate", "/embed/apps", "/embed/apps/{id}",
            "/embed/apps/{id}/code", "/embed/sdk-snippet");
        assertEndpoints(ai.businessintelligence.report.controller.ReportController.class,
            "/reports", "/reports/{id}", "/reports/{id}/generate",
            "/reports/{id}/schedule", "/reports/{id}/export");
        assertEndpoints(ai.businessintelligence.report.controller.ReportSubscriptionController.class,
            "/reports/{id}/subscriptions", "/reports/{id}/subscribe", "/reports/{id}/unsubscribe");
        assertEndpoints(ai.businessintelligence.visual.controller.DashboardViewController.class,
            "/dashboards/{id}/view", "/dashboards/{id}/stats");
        assertEndpoints(ai.businessintelligence.ai.controller.AiController.class,
            "/ai/investigate");
        assertEndpoints(ai.businessintelligence.governance.controller.QualityController.class,
            "/governance/quality/rules", "/governance/quality/rules/{id}/execute",
            "/governance/quality/rules/{id}/schedule", "/governance/quality/periodic-summary");
        assertEndpoints(ai.businessintelligence.viz.controller.GeocodingController.class,
            "/viz/geocoding", "/viz/reverse");
        assertEndpoints(ai.businessintelligence.realtime.controller.RealtimeController.class,
            "/realtime", "/realtime/{id}");
    }
}
