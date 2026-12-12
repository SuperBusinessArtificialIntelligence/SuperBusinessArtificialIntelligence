package ai.businessintelligence.monitor.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.monitor.entity.AuditLog;
import ai.businessintelligence.monitor.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

class AuditInterceptorTest {

    private AuditInterceptor interceptor;
    private AuditRecorder recorder;

    @BeforeEach
    void setUp() {
        interceptor = new AuditInterceptor();
        recorder = mock(AuditRecorder.class);
        ReflectionTestUtils.setField(interceptor, "recorder", recorder);
    }

    private MockHttpServletRequest startedRequest(String method, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        interceptor.preHandle(request, new MockHttpServletResponse(), new Object());
        request.setAttribute(AuditInterceptor.class.getName() + ".start", System.currentTimeMillis() - 20);
        return request;
    }

    /** 构造带响应体捕获的包装响应（模拟 AuditBodyCaptureFilter 的包装行为）。 */
    private AuditResponseWrapper wrapperWithBody(String body) throws Exception {
        MockHttpServletResponse mock = new MockHttpServletResponse();
        AuditResponseWrapper wrapper = new AuditResponseWrapper(mock);
        if (body != null) {
            wrapper.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
        }
        return wrapper;
    }

    @Test
    @DisplayName("看板访问请求被记录为 DASHBOARD_VIEW，detail 含结构化 method/httpStatus")
    void recordsDashboardView() throws Exception {
        MockHttpServletRequest request = startedRequest("POST", "/api/v1/dashboards/42/view");
        AuditResponseWrapper response = wrapperWithBody("{\"code\":200,\"message\":\"success\"}");

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(recorder).record(
            org.mockito.ArgumentMatchers.eq("DASHBOARD_VIEW"),
            org.mockito.ArgumentMatchers.eq("dashboards"),
            org.mockito.ArgumentMatchers.eq("42"),
            contains("\"method\":\"POST\""),
            org.mockito.ArgumentMatchers.eq(1),
            any());
    }

    @Test
    @DisplayName("异常或非 2xx 响应记为失败（status=0），detail 含 httpStatus")
    void recordsFailureStatus() throws Exception {
        MockHttpServletRequest request = startedRequest("POST", "/api/v1/datasources/query");
        AuditResponseWrapper response = wrapperWithBody(null);

        interceptor.afterCompletion(request, response, new Object(), new RuntimeException("boom"));

        verify(recorder).record(
            org.mockito.ArgumentMatchers.eq("DATA_QUERY"),
            org.mockito.ArgumentMatchers.eq("datasources"),
            org.mockito.ArgumentMatchers.isNull(),
            contains("\"httpStatus\":200"),
            org.mockito.ArgumentMatchers.eq(0),
            any());
    }

    @Test
    @DisplayName("业务码级失败（HTTP 200 + code=500）记为失败（status=0），detail 含 bizCode/message")
    void recordsBusinessCodeFailure() throws Exception {
        MockHttpServletRequest request = startedRequest("POST", "/api/v1/auth/sso/ldap/login");
        AuditResponseWrapper response = wrapperWithBody("{\"code\":500,\"message\":\"LDAP login failed\"}");

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(recorder).record(
            org.mockito.ArgumentMatchers.eq("LDAP_LOGIN"),
            org.mockito.ArgumentMatchers.eq("auth"),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.argThat((String detail) ->
                detail.contains("\"method\":\"POST\"")
                    && detail.contains("\"httpStatus\":200")
                    && detail.contains("\"bizCode\":500")
                    && detail.contains("LDAP login failed")),
            org.mockito.ArgumentMatchers.eq(0),
            any());
    }

    @Test
    @DisplayName("业务码成功（HTTP 200 + code=200）记为成功")
    void recordsBusinessCodeSuccess() throws Exception {
        MockHttpServletRequest request = startedRequest("POST", "/api/v1/auth/login");
        AuditResponseWrapper response = wrapperWithBody("{\"code\":200,\"message\":\"success\",\"data\":{}}");

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(recorder).record(
            org.mockito.ArgumentMatchers.eq("LOGIN"),
            org.mockito.ArgumentMatchers.eq("auth"),
            org.mockito.ArgumentMatchers.isNull(),
            contains("\"bizCode\":200"),
            org.mockito.ArgumentMatchers.eq(1),
            any());
    }

    @Test
    @DisplayName("非 JSON 响应体（CSV 等）不解析业务码，按 HTTP 状态记为成功")
    void ignoresNonJsonBody() throws Exception {
        MockHttpServletRequest request = startedRequest("POST", "/api/v1/charts/7/export-csv");
        AuditResponseWrapper response = wrapperWithBody("a,b,c\n1,2,3");

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(recorder).record(
            org.mockito.ArgumentMatchers.eq("POST_CHARTS"),
            org.mockito.ArgumentMatchers.eq("charts"),
            org.mockito.ArgumentMatchers.eq("7"),
            org.mockito.ArgumentMatchers.argThat((String detail) ->
                !detail.contains("bizCode")),
            org.mockito.ArgumentMatchers.eq(1),
            any());
    }

    @Test
    @DisplayName("HTTP 401 响应即便 body code=200 也判失败")
    void httpStatusDominates() throws Exception {
        MockHttpServletRequest request = startedRequest("POST", "/api/v1/auth/login");
        AuditResponseWrapper response = wrapperWithBody("{\"code\":200}");
        response.setStatus(401);

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(recorder).record(
            org.mockito.ArgumentMatchers.eq("LOGIN"),
            org.mockito.ArgumentMatchers.eq("auth"),
            org.mockito.ArgumentMatchers.isNull(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.eq(0),
            any());
    }

    @Test
    @DisplayName("URI 解析：资源类型与资源 ID")
    void parsesUri() {
        assertThat(AuditInterceptor.resourceTypeOf("/api/v1/charts/7/data")).isEqualTo("charts");
        assertThat(AuditInterceptor.resourceIdOf("/api/v1/reports/9/export")).isEqualTo("9");
        assertThat(AuditInterceptor.resourceIdOf("/api/v1/auth/login")).isNull();
        assertThat(AuditInterceptor.actionOf("POST", "/api/v1/auth/sso/ldap/login")).isEqualTo("LDAP_LOGIN");
        assertThat(AuditInterceptor.actionOf("POST", "/api/v1/charts/filter-values")).isEqualTo("FILTER_VALUES_QUERY");
    }

    @Test
    @DisplayName("detailJson：bizCode/message 为空时省略键，序列化失败降级为纯文本")
    void buildsDetailJson() {
        assertThat(AuditInterceptor.detailJson("GET", 200, null, null)).isEqualTo("{\"method\":\"GET\",\"httpStatus\":200}");
        assertThat(AuditInterceptor.detailJson("GET", 200, 500, "boom"))
            .isEqualTo("{\"method\":\"GET\",\"httpStatus\":200,\"bizCode\":500,\"message\":\"boom\"}");
        // 超长 message 截断到 200
        String longMessage = "x".repeat(500);
        assertThat(AuditInterceptor.detailJson("GET", 200, 500, longMessage))
            .contains("\"message\":\"" + "x".repeat(200) + "\"").doesNotContain("x".repeat(201));
    }

    @Test
    @DisplayName("缺少开始时间属性时直接跳过，不写审计")
    void skipsWithoutStartAttr() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getAttribute(AuditInterceptor.class.getName() + ".start")).thenReturn(null);

        assertThatCode(() -> interceptor.afterCompletion(request, response, new Object(), null))
            .doesNotThrowAnyException();
        verify(recorder, org.mockito.Mockito.never()).record(any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt(), any());
    }
}
