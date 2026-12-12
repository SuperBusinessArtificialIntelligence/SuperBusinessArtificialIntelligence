package ai.businessintelligence.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.Dashboard;
import ai.businessintelligence.visual.service.ChartService;
import ai.businessintelligence.visual.service.DashboardService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class McpServiceTest {

    private DataSourceService dataSourceService;
    private DashboardService dashboardService;
    private ChartService chartService;
    private McpService service;

    @BeforeEach
    void setUp() {
        dataSourceService = mock(DataSourceService.class);
        dashboardService = mock(DashboardService.class);
        chartService = mock(ChartService.class);
        service = new McpService();
        ReflectionTestUtils.setField(service, "dataSourceService", dataSourceService);
        ReflectionTestUtils.setField(service, "dashboardService", dashboardService);
        ReflectionTestUtils.setField(service, "chartService", chartService);
    }

    private static Map<String, Object> rpc(Object id, String method, Object params) {
        Map<String, Object> msg = new java.util.HashMap<>();
        if (id != null) msg.put("id", id);
        msg.put("jsonrpc", "2.0");
        msg.put("method", method);
        if (params != null) msg.put("params", params);
        return msg;
    }

    @Test
    @DisplayName("initialize：回显协议版本并声明 tools 能力")
    void initialize() {
        Map<String, Object> resp = service.handle(rpc(1, "initialize", Map.of("protocolVersion", "2025-06-18")));
        Map<String, Object> result = asMap(resp.get("result"));
        assertThat(result.get("protocolVersion")).isEqualTo("2025-06-18");
        assertThat(asMap(result.get("serverInfo")).get("name")).isEqualTo("sbai-mcp");
        assertThat(asMap(asMap(result.get("capabilities")).get("tools"))).containsKey("listChanged");
    }

    @Test
    @DisplayName("ping 与 tools/list（5 个工具，含 inputSchema）")
    void pingAndToolsList() {
        assertThat(asMap(service.handle(rpc(2, "ping", null)).get("result"))).isEmpty();

        Map<String, Object> resp = service.handle(rpc(3, "tools/list", null));
        List<?> tools = (List<?>) asMap(resp.get("result")).get("tools");
        assertThat(tools).hasSize(5);
        assertThat(tools).extracting(t -> asMap(t).get("name"))
            .containsExactly("list_datasources", "list_dashboards", "list_charts", "get_chart_data", "run_query");
        assertThat(asMap(tools.get(4)).get("inputSchema")).isNotNull();
    }

    @Test
    @DisplayName("通知（无 id）返回 null；未知方法/未知工具报 -32601/-32602")
    void notificationsAndErrors() {
        assertThat(service.handle(rpc(null, "notifications/initialized", null))).isNull();

        Map<String, Object> unknownMethod = service.handle(rpc(4, "resources/list", null));
        assertThat(((Number) asMap(unknownMethod.get("error")).get("code")).intValue()).isEqualTo(-32601);

        Map<String, Object> unknownTool = service.handle(
            rpc(5, "tools/call", Map.of("name", "drop_everything", "arguments", Map.of())));
        assertThat(((Number) asMap(unknownTool.get("error")).get("code")).intValue()).isEqualTo(-32602);
    }

    @Test
    @DisplayName("list_datasources/dashboards/charts 走服务层（租户过滤口径）")
    void discoveryTools() {
        DataSourceConfig ds = new DataSourceConfig();
        ds.setId(1L);
        ds.setName("主库");
        ds.setTypeCode("mysql");
        when(dataSourceService.list()).thenReturn(List.of(ds));
        Dashboard dash = new Dashboard();
        dash.setId(7L);
        dash.setName("销售看板");
        dash.setShareStatus(1);
        when(dashboardService.list()).thenReturn(List.of(dash));
        Chart chart = new Chart();
        chart.setId(11L);
        chart.setName("月度营收");
        chart.setChartType("bar");
        chart.setDataSourceId(1L);
        when(chartService.list()).thenReturn(List.of(chart));

        Map<String, Object> resp = service.handle(
            rpc(6, "tools/call", Map.of("name", "list_datasources", "arguments", Map.of())));
        assertThat(contentText(resp)).contains("主库");

        resp = service.handle(rpc(7, "tools/call", Map.of("name", "list_dashboards", "arguments", Map.of())));
        assertThat(contentText(resp)).contains("销售看板");

        resp = service.handle(rpc(8, "tools/call", Map.of("name", "list_charts", "arguments", Map.of())));
        assertThat(contentText(resp)).contains("月度营收");
    }

    @Test
    @DisplayName("get_chart_data：filters/timeGrain/limit 透传；超过 200 行截断并标记")
    void chartDataTool() {
        List<Map<String, Object>> rows = new java.util.ArrayList<>();
        for (int i = 0; i < 201; i++) {
            rows.add(Map.of("M", i));
        }
        when(chartService.getData(eq(11L), any()))
            .thenReturn(Map.of("rows", rows, "semantic", true));

        Map<String, Object> resp = service.handle(rpc(9, "tools/call", Map.of(
            "name", "get_chart_data",
            "arguments", Map.of(
                "chartId", 11,
                "timeGrain", "month",
                "limit", 1,
                "filters", List.of(Map.of("field", "Region", "operator", "=", "values", List.of("North")))))));

        String text = contentText(resp);
        assertThat(text).contains("\"truncated\":true").contains("\"totalRows\":201");

        ArgumentCaptor<ChartDataRequest> captor = ArgumentCaptor.forClass(ChartDataRequest.class);
        verify(chartService).getData(eq(11L), captor.capture());
        assertThat(captor.getValue().getTimeGrain()).isEqualTo("month");
        assertThat(captor.getValue().getLimit()).isEqualTo(1);
        assertThat(captor.getValue().getFilters()).hasSize(1);
        assertThat(captor.getValue().getFilters().get(0).getField()).isEqualTo("Region");
    }

    @Test
    @DisplayName("run_query：强制 allowDml=false，maxRows 上限 500")
    void runQueryTool() {
        QueryResult result = new QueryResult();
        result.setColumns(List.of(new QueryColumn("M", "M", "numeric")));
        result.setRows(List.of(List.of(100)));
        when(dataSourceService.query(any())).thenReturn(result);

        Map<String, Object> resp = service.handle(rpc(10, "tools/call", Map.of(
            "name", "run_query",
            "arguments", Map.of("dataSourceId", 1, "sql", "SELECT SUM(v) AS M FROM t", "maxRows", 9999))));

        String text = contentText(resp);
        assertThat(text).contains("\"columns\"").contains("M");

        ArgumentCaptor<SqlExecuteRequest> captor = ArgumentCaptor.forClass(SqlExecuteRequest.class);
        verify(dataSourceService).query(captor.capture());
        assertThat(captor.getValue().getAllowDml()).isFalse();
        assertThat(captor.getValue().getMaxRows()).isEqualTo(500);
    }

    @Test
    @DisplayName("工具执行失败 → isError 结果（非 JSON-RPC error）；安全拒绝 → -32003")
    void toolErrorSemantics() {
        when(dataSourceService.list()).thenThrow(new IllegalArgumentException("参数错误"));
        Map<String, Object> resp = service.handle(rpc(11, "tools/call", Map.of("name", "list_datasources", "arguments", Map.of())));
        Map<String, Object> result = asMap(resp.get("result"));
        assertThat(result.get("isError")).isEqualTo(true);

        when(dashboardService.list()).thenThrow(new SecurityException("无权限"));
        resp = service.handle(rpc(12, "tools/call", Map.of("name", "list_dashboards", "arguments", Map.of())));
        assertThat(((Number) asMap(resp.get("error")).get("code")).intValue()).isEqualTo(-32003);
    }

    @Test
    @DisplayName("get_chart_data 缺 chartId → 工具级 isError 文案")
    void chartDataRequiresChartId() {
        Map<String, Object> resp = service.handle(rpc(13, "tools/call", Map.of("name", "get_chart_data", "arguments", Map.of())));
        Map<String, Object> result = asMap(resp.get("result"));
        assertThat(result.get("isError")).isEqualTo(true);
        assertThat(contentText(resp)).contains("chartId");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object raw) {
        return raw instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    /** MCP content 是数组：取首个 text 片段。 */
    private static String contentText(Map<String, Object> resp) {
        Map<String, Object> result = asMap(resp.get("result"));
        Object content = result.get("content");
        if (content instanceof List<?> list && !list.isEmpty()) {
            return String.valueOf(asMap(list.get(0)).get("text"));
        }
        return String.valueOf(content);
    }
}
