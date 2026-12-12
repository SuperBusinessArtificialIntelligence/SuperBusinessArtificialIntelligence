package ai.businessintelligence.mcp;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartFilter;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.Dashboard;
import ai.businessintelligence.visual.service.ChartService;
import ai.businessintelligence.visual.service.DashboardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * MCP 工具实现与 JSON-RPC 分发（见 {@link McpProtocol} 能力口径）。
 * 所有工具走登录用户上下文 → 数据源 ACL / RLS / 列级权限 / 租户隔离 / SqlGuard 全链路。
 */
@Service
public class McpService {

    private static final Logger log = LoggerFactory.getLogger(McpService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    /** JSON-RPC 标准错误码 + 自定义（无权限） */
    static final int ERR_INVALID_PARAMS = -32602;
    static final int ERR_INTERNAL = -32603;
    static final int ERR_FORBIDDEN = -32003;

    @Autowired private DataSourceService dataSourceService;
    @Autowired private DashboardService dashboardService;
    @Autowired private ChartService chartService;

    /** JSON-RPC 消息入口；通知（无 id）返回 null → HTTP 202。 */
    public Map<String, Object> handle(Map<String, Object> message) {
        if (message == null) {
            return McpProtocol.error(null, ERR_INVALID_PARAMS, "empty request");
        }
        Object id = message.get("id");
        String method = String.valueOf(message.get("method"));
        Object params = message.get("params");
        try {
            return switch (method) {
                case "initialize" -> McpProtocol.result(id, McpProtocol.initializeResult(params));
                case "ping" -> McpProtocol.result(id, Map.of());
                case "tools/list" -> McpProtocol.result(id, Map.of("tools", McpProtocol.toolDescriptors()));
                case "tools/call" -> callTool(id, asMap(params));
                // JSON-RPC 通知（无 id）：不响应
                case "notifications/initialized", "notifications/cancelled" -> id == null ? null : McpProtocol.result(id, Map.of());
                default -> id == null ? null : McpProtocol.error(id, -32601, "method not found: " + method);
            };
        } catch (IllegalArgumentException e) {
            return id == null ? null : McpProtocol.error(id, ERR_INVALID_PARAMS, e.getMessage());
        } catch (SecurityException e) {
            return id == null ? null : McpProtocol.error(id, ERR_FORBIDDEN, e.getMessage());
        } catch (Exception e) {
            log.warn("MCP 调用失败 method={} : {}", method, e.getMessage());
            return id == null ? null : McpProtocol.error(id, ERR_INTERNAL, "internal error");
        }
    }

    private Map<String, Object> callTool(Object id, Map<String, Object> params) {
        String name = String.valueOf(params.get("name"));
        Map<String, Object> args = asMap(params.get("arguments"));
        try {
            return switch (name) {
                case "list_datasources" -> McpProtocol.toolTextResult(id, MAPPER.writeValueAsString(listDatasources()));
                case "list_dashboards" -> McpProtocol.toolTextResult(id, MAPPER.writeValueAsString(listDashboards()));
                case "list_charts" -> McpProtocol.toolTextResult(id, MAPPER.writeValueAsString(listCharts()));
                case "get_chart_data" -> McpProtocol.toolTextResult(id, MAPPER.writeValueAsString(getChartData(args)));
                case "run_query" -> McpProtocol.toolTextResult(id, MAPPER.writeValueAsString(runQuery(args)));
                default -> McpProtocol.error(id, ERR_INVALID_PARAMS, "unknown tool: " + name);
            };
        } catch (IllegalArgumentException e) {
            return McpProtocol.toolError(id, e.getMessage());
        } catch (SecurityException e) {
            throw e;
        } catch (Exception e) {
            log.warn("MCP 工具执行失败 {} : {}", name, e.getMessage());
            return McpProtocol.toolError(id, "工具执行失败：" + e.getMessage());
        }
    }

    private List<Map<String, Object>> listDatasources() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (DataSourceConfig ds : dataSourceService.list()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", ds.getId());
            item.put("name", ds.getName());
            item.put("type", ds.getTypeCode());
            out.add(item);
        }
        return out;
    }

    private List<Map<String, Object>> listDashboards() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Dashboard dash : dashboardService.list()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", dash.getId());
            item.put("name", dash.getName());
            item.put("shareStatus", dash.getShareStatus());
            out.add(item);
        }
        return out;
    }

    private List<Map<String, Object>> listCharts() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Chart chart : chartService.list()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", chart.getId());
            item.put("name", chart.getName());
            item.put("chartType", chart.getChartType());
            item.put("dataSourceId", chart.getDataSourceId());
            out.add(item);
        }
        return out;
    }

    Map<String, Object> getChartData(Map<String, Object> args) {
        Long chartId = toLong(args.get("chartId"), "chartId");
        if (chartId == null) {
            throw new IllegalArgumentException("chartId 不能为空");
        }
        ChartDataRequest request = new ChartDataRequest();
        request.setFilters(readFilters(args.get("filters")));
        Object timeGrain = args.get("timeGrain");
        if (timeGrain instanceof String s && !s.isBlank()) {
            request.setTimeGrain(s);
        }
        request.setLimit(readLimit(args.get("limit"), McpProtocol.MAX_TOOL_ROWS));
        Map<String, Object> payload = chartService.getData(chartId, request);
        return McpProtocol.capRows(payload, McpProtocol.MAX_TOOL_ROWS);
    }

    Map<String, Object> runQuery(Map<String, Object> args) {
        Long dataSourceId = toLong(args.get("dataSourceId"), "dataSourceId");
        if (dataSourceId == null) {
            throw new IllegalArgumentException("dataSourceId 不能为空");
        }
        String sql = String.valueOf(args.get("sql"));
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("sql 不能为空");
        }
        SqlExecuteRequest request = new SqlExecuteRequest();
        request.setDataSourceId(dataSourceId);
        request.setSql(sql);
        // MCP 场景强制只读：不接受调用方覆盖 allowDml
        request.setAllowDml(false);
        request.setMaxRows(readLimit(args.get("maxRows"), 100, McpProtocol.MAX_QUERY_ROWS));
        QueryResult result = dataSourceService.query(request);
        Map<String, Object> out = new LinkedHashMap<>();
        List<String> columns = new ArrayList<>();
        for (QueryColumn column : result.getColumns()) {
            columns.add(column.getName());
        }
        out.put("columns", columns);
        out.put("rows", result.getRows());
        return McpProtocol.capRows(out, McpProtocol.MAX_TOOL_ROWS);
    }

    // ---------- 参数解析 ----------

    private List<ChartFilter> readFilters(Object raw) {
        if (!(raw instanceof List<?> list)) {
            return null;
        }
        List<ChartFilter> filters = new ArrayList<>();
        for (Object item : list) {
            Map<String, Object> map = asMap(item);
            if (map == null || map.get("field") == null) {
                continue;
            }
            ChartFilter filter = new ChartFilter();
            filter.setField(String.valueOf(map.get("field")));
            filter.setOperator(map.get("operator") == null ? "=" : String.valueOf(map.get("operator")));
            Object values = map.get("values");
            List<Object> valueList = new ArrayList<>();
            if (values instanceof List<?> vs) {
                valueList.addAll(vs);
            } else if (values != null) {
                valueList.add(values);
            }
            filter.setValues(valueList);
            filters.add(filter);
        }
        return filters.isEmpty() ? null : filters;
    }

    private Integer readLimit(Object raw, int fallback) {
        return readLimit(raw, fallback, fallback);
    }

    private Integer readLimit(Object raw, int fallback, int cap) {
        if (raw instanceof Number n) {
            return Math.max(1, Math.min(cap, n.intValue()));
        }
        return fallback;
    }

    private Long toLong(Object raw, String field) {
        if (raw instanceof Number n) {
            return n.longValue();
        }
        if (raw instanceof String s && !s.isBlank()) {
            try {
                return Long.parseLong(s.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(field + " 需为整数: " + s);
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return new HashMap<>();
    }
}
