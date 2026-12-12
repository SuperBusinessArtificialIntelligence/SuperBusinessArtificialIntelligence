package ai.businessintelligence.mcp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * MCP（Model Context Protocol）服务端核心：JSON-RPC 2.0 消息处理。
 *
 * <p>对齐 Superset 6.1 内置 MCP 的能力定位：外部 AI 客户端（Claude/ChatGPT 等）
 * 可结构化地查询 SBAI 数据与图表。零新增依赖（手动实现 JSON-RPC 分发）。
 *
 * <p>传输：POST /api/v1/mcp（Streamable HTTP，单端点）；
 * 认证：与平台一致的 JWT（Authorization 头，AI 客户端按用户令牌配置），
 * 所有工具调用走既有 数据源 ACL / RLS / 列级权限 / 租户隔离 / SqlGuard 链路。
 *
 * <p>工具集：
 * <ul>
 *   <li>list_datasources / list_dashboards / list_charts —— 资产发现；</li>
 *   <li>get_chart_data —— 图表语义取数（dimensions/metrics/filters/timeGrain）；</li>
 *   <li>run_query —— 只读 SQL（SqlGuard 强制，allowDml=false，行数上限 500）。</li>
 * </ul>
 */
public class McpProtocol {

    public static final String SERVER_NAME = "sbai-mcp";
    public static final String SERVER_VERSION = "1.0.0";
    public static final String PROTOCOL_VERSION = "2025-06-18";
    /** 单次返回行数上限（防把大结果集灌进 AI 上下文） */
    public static final int MAX_TOOL_ROWS = 200;
    public static final int MAX_QUERY_ROWS = 500;

    private static final Logger log = LoggerFactory.getLogger(McpProtocol.class);

    private McpProtocol() {
    }

    // ---------- JSON-RPC 基元 ----------

    public static Map<String, Object> result(Object id, Object result) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("jsonrpc", "2.0");
        resp.put("id", id);
        resp.put("result", result);
        return resp;
    }

    public static Map<String, Object> error(Object id, int code, String message) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("jsonrpc", "2.0");
        resp.put("id", id);
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("code", code);
        err.put("message", message);
        resp.put("error", err);
        return resp;
    }

    /** 工具执行失败按 MCP 约定返回 isError 结果（而非 JSON-RPC error），便于客户端展示文本。 */
    public static Map<String, Object> toolError(Object id, String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("content", List.of(textContent(message)));
        out.put("isError", true);
        return result(id, out);
    }

    public static Map<String, Object> textContent(String text) {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("type", "text");
        content.put("text", text);
        return content;
    }

    public static Map<String, Object> toolTextResult(Object id, String json) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("content", List.of(textContent(json)));
        return result(id, out);
    }

    // ---------- 协议方法 ----------

    public static Map<String, Object> initializeResult(Object params) {
        String requested = null;
        if (params instanceof Map<?, ?> map && map.get("protocolVersion") instanceof String s) {
            requested = s;
        }
        Map<String, Object> serverInfo = new LinkedHashMap<>();
        serverInfo.put("name", SERVER_NAME);
        serverInfo.put("version", SERVER_VERSION);

        Map<String, Object> tools = new LinkedHashMap<>();
        tools.put("listChanged", false);

        Map<String, Object> capabilities = new LinkedHashMap<>();
        capabilities.put("tools", tools);

        Map<String, Object> out = new LinkedHashMap<>();
        // 回显客户端请求的协议版本（协商口径），未携带时用服务端默认
        out.put("protocolVersion", requested == null || requested.isBlank() ? PROTOCOL_VERSION : requested);
        out.put("capabilities", capabilities);
        out.put("serverInfo", serverInfo);
        return out;
    }

    /** 工具描述（name/description/inputSchema）。 */
    public static List<Map<String, Object>> toolDescriptors() {
        List<Map<String, Object>> tools = new ArrayList<>();
        tools.add(tool("list_datasources", "列出当前租户可见的数据源（id/name/type）", Map.of()));
        tools.add(tool("list_dashboards", "列出当前租户可见的看板（id/name/shareStatus）", Map.of()));
        tools.add(tool("list_charts", "列出图表资产（id/name/chartType/dataSourceId）", Map.of()));
        tools.add(tool(
            "get_chart_data",
            "按图表语义取数（走 ACL/RLS/列权限/租户链路），返回维度/指标行",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "chartId", Map.of("type", "integer", "description", "图表 ID"),
                    "filters", Map.of("type", "array", "description", "可选过滤 [{field,operator,values}]"),
                    "timeGrain", Map.of("type", "string", "description", "可选时间粒度 day/week/month/..."),
                    "limit", Map.of("type", "integer", "description", "行数上限，默认/上限 " + MAX_TOOL_ROWS)),
                "required", List.of("chartId"))));
        tools.add(tool(
            "run_query",
            "在指定数据源执行只读 SQL（SqlGuard 强制只读，单语句，行数上限 " + MAX_QUERY_ROWS + "）",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "dataSourceId", Map.of("type", "integer", "description", "数据源 ID"),
                    "sql", Map.of("type", "string", "description", "只读 SELECT 语句"),
                    "maxRows", Map.of("type", "integer", "description", "行数上限，默认 100，上限 " + MAX_QUERY_ROWS)),
                "required", List.of("dataSourceId", "sql"))));
        return tools;
    }

    private static Map<String, Object> tool(String name, String description, Object inputSchema) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("name", name);
        out.put("description", description);
        out.put("inputSchema", inputSchema);
        return out;
    }

    /** 结果裁剪：rows 截断到上限并附截断标记。 */
    public static Map<String, Object> capRows(Map<String, Object> payload, int maxRows) {
        if (!(payload.get("rows") instanceof List<?> rows)) {
            return payload;
        }
        if (rows.size() <= maxRows) {
            return payload;
        }
        Map<String, Object> out = new HashMap<>(payload);
        out.put("rows", rows.subList(0, maxRows));
        out.put("truncated", true);
        out.put("totalRows", rows.size());
        return out;
    }
}
