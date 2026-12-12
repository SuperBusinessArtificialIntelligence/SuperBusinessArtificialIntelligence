package ai.businessintelligence.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.config.JwtProvider;
import ai.businessintelligence.report.dao.ReportDao;
import ai.businessintelligence.report.entity.ReportDefinition;
import ai.businessintelligence.screenshot.ScreenshotClient;
import ai.businessintelligence.visual.dao.DashboardDao;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ReportAttachmentTest {

    private ReportDao reportDao;
    private ScreenshotClient screenshotClient;
    private DashboardDao dashboardDao;
    private ReportService service;

    @BeforeEach
    void setUp() {
        reportDao = mock(ReportDao.class);
        screenshotClient = mock(ScreenshotClient.class);
        dashboardDao = mock(DashboardDao.class);
        JwtProvider jwtProvider = new JwtProvider();
        ReflectionTestUtils.setField(jwtProvider, "secret", "unit-test-secret-0123456789abcdef0123456789abcdef");
        jwtProvider.init();
        service = new ReportService();
        ReflectionTestUtils.setField(service, "reportDao", reportDao);
        ReflectionTestUtils.setField(service, "screenshotClient", screenshotClient);
        ReflectionTestUtils.setField(service, "dashboardDao", dashboardDao);
        ReflectionTestUtils.setField(service, "jwtProvider", jwtProvider);
        // 附件降级（xlsx 数据）需要真实取数链路：stub 单列结果
        ai.businessintelligence.datasource.service.DataSourceService dataSourceService =
            mock(ai.businessintelligence.datasource.service.DataSourceService.class);
        ai.businessintelligence.datasource.entity.QueryResult queryResult = new ai.businessintelligence.datasource.entity.QueryResult();
        queryResult.setColumns(List.of(new ai.businessintelligence.datasource.entity.QueryColumn("Region", "Region", "varchar")));
        queryResult.setRows(List.of(List.of("North")));
        try {
            when(dataSourceService.query(any())).thenReturn(queryResult);
        } catch (Exception ignored) {
        }
        ReflectionTestUtils.setField(service, "dataSourceService", dataSourceService);
    }

    private void report(Long id, String templateConfigJson) {
        ReportDefinition r = new ReportDefinition();
        r.setId(id);
        r.setName("销售日报");
        r.setTemplateConfigJson(templateConfigJson);
        when(reportDao.findById(id)).thenReturn(r);
    }

    @Test
    @DisplayName("dashboardPdf：挂接看板 → sidecar PDF（服务 token 渲染）")
    void dashboardPdfRendersAttachedDashboard() {
        report(1L, "{\"dashboardId\":7}");
        when(dashboardDao.findById(7L)).thenReturn(new ai.businessintelligence.visual.entity.Dashboard());
        when(screenshotClient.isAvailable()).thenReturn(true);
        when(screenshotClient.dashboardViewUrl(7L)).thenReturn("http://app/visualize/view/7");
        when(screenshotClient.pdf(anyString(), anyString(), anyLong())).thenReturn(new byte[]{1, 2, 3});

        byte[] pdf = service.dashboardPdf(1L);

        assertThat(pdf).isEqualTo(new byte[]{1, 2, 3});
        verify(screenshotClient).pdf(contains("/visualize/view/7"), anyString(), anyLong());
    }

    @Test
    @DisplayName("未挂接看板 → 明确报错；sidecar 未启用 → 明确报错")
    void dashboardPdfFailsClosed() {
        report(1L, "{\"sql\":\"SELECT 1\"}");
        assertThatThrownByIs(service, 1L, "未挂接看板");

        report(2L, "{\"dashboardId\":7}");
        when(screenshotClient.isAvailable()).thenReturn(false);
        assertThatThrownByIs(service, 2L, "截图服务未启用");
        verify(screenshotClient, never()).pdf(anyString(), anyString(), anyLong());
    }

    private static void assertThatThrownByIs(ReportService svc, Long id, String messagePart) {
        try {
            svc.dashboardPdf(id);
            throw new AssertionError("expected exception");
        } catch (IllegalArgumentException | IllegalStateException e) {
            if (!String.valueOf(e.getMessage()).contains(messagePart)) {
                throw new AssertionError("message should contain " + messagePart + " but was: " + e.getMessage());
            }
        }
    }

    @Test
    @DisplayName("generateAttachment：挂接看板 → PDF 附件；sidecar 失败 → 降级 xlsx 数据附件")
    void generateAttachmentPrefersDashboardPdfAndFallsBackToXlsx() {
        // 配置：挂接看板 + 数据源（供降级 xlsx）
        report(1L, "{\"dashboardId\":7}");
        ReportDefinition r = new ReportDefinition();
        r.setId(1L);
        r.setName("销售日报");
        r.setDataSourceId(2L);
        r.setTemplateConfigJson("{\"dashboardId\":7}");
        when(reportDao.findById(1L)).thenReturn(r);
        when(dashboardDao.findById(7L)).thenReturn(new ai.businessintelligence.visual.entity.Dashboard());
        when(screenshotClient.isAvailable()).thenReturn(true);
        when(screenshotClient.dashboardViewUrl(7L)).thenReturn("http://app/visualize/view/7");
        when(screenshotClient.pdf(anyString(), anyString(), anyLong())).thenReturn(new byte[]{9, 9});

        Map<String, Object> attachment = service.generateAttachment(1L);
        assertThat(attachment.get("filename")).isEqualTo("销售日报-dashboard.pdf");
        assertThat((byte[]) attachment.get("bytes")).isEqualTo(new byte[]{9, 9});

        // sidecar 失败 → xlsx 数据附件（真实数据）
        when(screenshotClient.pdf(anyString(), anyString(), anyLong())).thenThrow(new IllegalStateException("down"));
        Map<String, Object> fallback = service.generateAttachment(1L);
        assertThat((String) fallback.get("filename")).endsWith(".xlsx");
        assertThat((byte[]) fallback.get("bytes")).isNotEmpty();
    }

    @Test
    @DisplayName("generateAttachment：纯 SQL/表模式 → xlsx 数据附件；演示类型 → null")
    void generateAttachmentDataModes() throws Exception {
        // SQL 模式：mock 数据源返回真实数据 → xlsx 附件
        ai.businessintelligence.datasource.service.DataSourceService dataSourceService =
            mock(ai.businessintelligence.datasource.service.DataSourceService.class);
        ReflectionTestUtils.setField(service, "dataSourceService", dataSourceService);
        ai.businessintelligence.datasource.entity.QueryResult queryResult = new ai.businessintelligence.datasource.entity.QueryResult();
        queryResult.setColumns(List.of(new ai.businessintelligence.datasource.entity.QueryColumn("Region", "Region", "varchar")));
        queryResult.setRows(List.of(List.of("North")));
        when(dataSourceService.query(any())).thenReturn(queryResult);

        report(2L, "{\"sql\":\"SELECT Region FROM sales\"}");
        ReportDefinition sqlReport = new ReportDefinition();
        sqlReport.setId(2L);
        sqlReport.setName("区域明细");
        sqlReport.setDataSourceId(2L);
        sqlReport.setTemplateConfigJson("{\"sql\":\"SELECT Region FROM sales\"}");
        when(reportDao.findById(2L)).thenReturn(sqlReport);

        Map<String, Object> dataAttachment = service.generateAttachment(2L);
        assertThat((String) dataAttachment.get("filename")).isEqualTo("区域明细.xlsx");

        // 演示类型（无 dataSourceId、无 dashboardId）→ 不带附件
        report(3L, "{}");
        assertThat(service.generateAttachment(3L)).isNull();
    }
}
