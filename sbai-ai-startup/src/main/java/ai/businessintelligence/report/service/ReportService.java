package ai.businessintelligence.report.service;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.common.sql.SqlTemplate;
import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.datasource.support.SqlGuard;
import ai.businessintelligence.report.dao.ReportDao;
import ai.businessintelligence.report.entity.ReportDefinition;
import ai.businessintelligence.screenshot.ScreenshotClient;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Dashboard;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ReportService {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired private ReportDao reportDao;
    @Autowired private DataSourceService dataSourceService;
    // 可选依赖：单测手动构造时可为 null（看板截图挂接/邮件附件等功能整体降级）
    @Autowired(required = false)
    private ScreenshotClient screenshotClient;
    @Autowired(required = false)
    private DashboardDao dashboardDao;
    @Autowired(required = false)
    private ai.businessintelligence.config.JwtProvider jwtProvider;
    // 单元测试手动构造时可为 null：模板渲染退化为匿名上下文
    @Autowired(required = false)
    private UserDao userDao;
    // 多租户隔离：单元测试手动构造时可为 null（不过滤租户）
    @Autowired(required = false)
    private ai.businessintelligence.system.service.TenantIsolationService tenantIsolationService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<ReportDefinition> list() {
        List<ReportDefinition> reports = reportDao.findAll();
        if (tenantIsolationService != null) {
            reports = reports.stream()
                .filter(r -> tenantIsolationService.canAccessTenant(r.getTenantId()))
                .collect(java.util.stream.Collectors.toList());
        }
        return reports;
    }

    public List<ReportDefinition> search(String keyword) {
        List<ReportDefinition> reports = reportDao.search(keyword);
        if (tenantIsolationService != null) {
            reports = reports.stream()
                .filter(r -> tenantIsolationService.canAccessTenant(r.getTenantId()))
                .collect(java.util.stream.Collectors.toList());
        }
        return reports;
    }

    public ReportDefinition get(Long id) {
        ReportDefinition r = reportDao.findById(id);
        if (r == null) {
            throw new IllegalArgumentException("报表不存在：" + id);
        }
        return r;
    }

    public ReportDefinition create(ReportDefinition r) {
        validate(r);
        // 多租户：新报表归属创建者所在租户
        if (tenantIsolationService != null && r.getTenantId() == null) {
            r.setTenantId(tenantIsolationService.currentTenantId());
        }
        Long id = reportDao.insert(r);
        if (id != null) {
            r.setId(id);
        }
        return r;
    }

    public ReportDefinition update(Long id, ReportDefinition r) {
        ReportDefinition existing = get(id);
        if (r.getName() != null) existing.setName(r.getName());
        if (r.getDescription() != null) existing.setDescription(r.getDescription());
        if (r.getReportType() != null) existing.setReportType(r.getReportType());
        if (r.getDataSourceId() != null) existing.setDataSourceId(r.getDataSourceId());
        if (r.getTemplateConfigJson() != null) existing.setTemplateConfigJson(r.getTemplateConfigJson());
        if (r.getScheduleCron() != null) existing.setScheduleCron(r.getScheduleCron());
        if (r.getScheduleEnabled() != null) existing.setScheduleEnabled(r.getScheduleEnabled());
        if (r.getCreatedByUserId() != null) existing.setCreatedByUserId(r.getCreatedByUserId());
        if (r.getExportFormat() != null) existing.setExportFormat(r.getExportFormat());
        if (r.getStatus() != null) existing.setStatus(r.getStatus());
        if (r.getUpdatedBy() != null) existing.setUpdatedBy(r.getUpdatedBy());
        reportDao.update(existing);
        return get(id);
    }

    public void markScheduledRun(Long id, LocalDateTime at) {
        ReportDefinition existing = get(id);
        existing.setLastRunAt(at);
        reportDao.update(existing);
    }

    /** 校验并返回调度摘要（供 API） */
    public Map<String, Object> scheduleInfo(Long id) {
        ReportDefinition r = get(id);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", r.getId());
        out.put("scheduleCron", r.getScheduleCron());
        out.put("scheduleEnabled", r.getScheduleEnabled() != null && r.getScheduleEnabled() == 1);
        out.put("lastRunAt", r.getLastRunAt());
        out.put("cronValid", ai.businessintelligence.scheduler.CronSupport.isValid(r.getScheduleCron()));
        out.put("nextFireHint", ai.businessintelligence.scheduler.CronSupport.describe(r.getScheduleCron()));
        return out;
    }

    public void delete(Long id) {
        get(id);
        reportDao.delete(id);
    }

    public Map<String, Object> generateReport(Long id) {
        ReportDefinition r = get(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("reportId", r.getId());
        result.put("name", r.getName());
        result.put("reportType", r.getReportType());
        result.put("generatedAt", LocalDateTime.now().format(DATE_TIME_FORMATTER));

        QueryResult data = null;
        if (r.getDataSourceId() != null) {
            try {
                String sql = buildQuerySql(r);
                SqlExecuteRequest req = new SqlExecuteRequest();
                req.setDataSourceId(r.getDataSourceId());
                req.setSql(sql);
                req.setMaxRows(1000);
                data = dataSourceService.query(req);
                result.put("dataSourceId", r.getDataSourceId());
                result.put("sql", data.getSql());
                result.put("columns", data.getColumns());
                result.put("rows", toObjectRows(data));
                result.put("rowCount", data.getRowCount());
                result.put("truncated", data.isTruncated());
                result.put("elapsedMs", data.getElapsedMs());
            } catch (Exception e) {
                result.put("error", e.getMessage());
            }
        }
        result.put("templateConfig", parseJson(r.getTemplateConfigJson()));
        return result;
    }

    public byte[] export(Long id, String format) {
        Map<String, Object> generated = generateReport(id);
        String fmt = format == null ? "pdf" : format.toLowerCase();
        return switch (fmt) {
            case "word", "docx", "doc" -> exportWord(generated);
            case "ppt", "pptx" -> exportPpt(generated);
            case "pdf" -> exportPdf(id, generated);
            case "xlsx", "excel" -> exportExcel(generated);
            default -> ("Report content: " + generated.get("name")).getBytes();
        };
    }

    // ---------- 看板截图挂接（templateConfigJson.dashboardId） ----------

    /** 读取报表挂接的看板 ID（templateConfigJson.dashboardId；非法/未配置返回 null）。 */
    public Long attachedDashboardId(Long reportId) {
        ReportDefinition r = get(reportId);
        Object parsed = parseJson(r.getTemplateConfigJson());
        if (parsed instanceof Map<?, ?> config && config.get("dashboardId") != null) {
            try {
                return Long.parseLong(String.valueOf(config.get("dashboardId")));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 看板截图 PDF：以服务身份（JwtProvider 铸造，仅传内网 sidecar）渲染挂接的看板视图页。
     * 校验：报表存在 + 看板存在；sidecar 未启用/失败抛 IllegalStateException（调用方降级）。
     */
    public byte[] dashboardPdf(Long reportId) {
        Long dashboardId = attachedDashboardId(reportId);
        if (dashboardId == null) {
            throw new IllegalArgumentException("报表未挂接看板（templateConfigJson.dashboardId）");
        }
        if (screenshotClient == null || !screenshotClient.isAvailable()) {
            throw new IllegalStateException("截图服务未启用（SBAI_SHOT_ENABLED/SBAI_SHOT_SECRET）");
        }
        if (dashboardDao != null && dashboardDao.findById(dashboardId) == null) {
            throw new IllegalArgumentException("挂接的看板不存在：" + dashboardId);
        }
        String token = jwtProvider != null
            ? jwtProvider.generateToken(0L, "sbai-shot-service", List.of("ROLE_ADMIN"))
            : null;
        return screenshotClient.pdf(screenshotClient.dashboardViewUrl(dashboardId), token, 1500);
    }

    /**
     * 定时通知附件生成（P3-B 遗留"数据附件" + P4-C"截图附件"的合流点）：
     * <ul>
     *   <li>挂接看板且截图服务可用 → 看板截图 PDF；sidecar 失败 → 降级 xlsx 数据附件（不阻塞调度）；</li>
     *   <li>未挂接看板但配置了 sql/table 数据源 → xlsx 数据附件；</li>
     *   <li>两者皆无（旧演示类型）→ null（不带附件，与旧行为一致）。</li>
     * </ul>
     * @return {filename, bytes} 或 null
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> generateAttachment(Long reportId) {
        ReportDefinition r = get(reportId);
        try {
            Long dashboardId = attachedDashboardId(reportId);
            if (dashboardId != null) {
                try {
                    byte[] pdf = dashboardPdf(reportId);
                    return Map.of("filename", sanitizeFilename(r.getName()) + "-dashboard.pdf", "bytes", pdf);
                } catch (Exception e) {
                    // 截图失败降级为数据附件，绝不阻塞调度/通知
                }
            }
            if (r.getDataSourceId() != null) {
                Map<String, Object> generated = generateReport(reportId);
                if (generated.containsKey("error")) {
                    return null;
                }
                return Map.of("filename", sanitizeFilename(r.getName()) + ".xlsx", "bytes", exportExcel(generated));
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private String sanitizeFilename(String name) {
        String safe = (name == null ? "report" : name).replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        return safe.length() > 60 ? safe.substring(0, 60) : safe;
    }

    @SuppressWarnings("unchecked")
    private byte[] exportExcel(Map<String, Object> generated) {
        try (org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("report");
            List<?> columnsRaw = (List<?>) generated.getOrDefault("columns", List.of());
            List<String> columns = columnsRaw.stream()
                .map(c -> c instanceof QueryColumn queryColumn ? queryColumn.getName() : String.valueOf(c))
                .toList();
            List<Map<String, Object>> rows = (List<Map<String, Object>>) generated.getOrDefault("rows", List.of());

            org.apache.poi.xssf.usermodel.XSSFRow header = sheet.createRow(0);
            for (int i = 0; i < columns.size(); i++) {
                header.createCell(i).setCellValue(columns.get(i));
            }
            for (int r = 0; r < rows.size(); r++) {
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(r + 1);
                for (int c = 0; c < columns.size(); c++) {
                    Object value = rows.get(r).get(columns.get(c));
                    if (value instanceof Number number) {
                        row.createCell(c).setCellValue(number.doubleValue());
                    } else if (value != null) {
                        row.createCell(c).setCellValue(String.valueOf(value));
                    }
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Excel 导出失败：" + e.getMessage(), e);
        }
    }

    private void validate(ReportDefinition r) {
        if (r == null || !StringUtils.hasText(r.getName())) {
            throw new IllegalArgumentException("报表名称不能为空");
        }
        // 保存时即校验数据源配置，避免调度时才发现非法 SQL
        validateSourceConfig(r);
    }

    /** 校验 templateConfigJson 中的数据源配置（sql / table 两种模式）。 */
    private void validateSourceConfig(ReportDefinition r) {
        if (!StringUtils.hasText(r.getTemplateConfigJson())) {
            return;
        }
        Object parsed = parseJson(r.getTemplateConfigJson());
        if (!(parsed instanceof Map<?, ?> config)) {
            return;
        }
        String sql = str(config.get("sql"));
        if (StringUtils.hasText(sql)) {
            // 模板变量白名单 + 渲染后只读校验，两道防线都在保存时完成
            SqlTemplate.validate(sql);
            SqlGuard.validate(renderTemplate(sql), false);
            return;
        }
        String table = str(config.get("table"));
        if (StringUtils.hasText(table)) {
            SqlTokens.identifier(table, "报表源表");
            if (config.get("columns") instanceof List<?> columns) {
                for (Object column : columns) {
                    if (column != null && StringUtils.hasText(String.valueOf(column))) {
                        SqlTokens.identifier(String.valueOf(column), "报表输出列");
                    }
                }
            }
            if (config.get("where") instanceof List<?> conditions) {
                for (Object condition : conditions) {
                    if (condition != null && StringUtils.hasText(String.valueOf(condition))) {
                        SqlTokens.filter(String.valueOf(condition));
                    }
                }
            }
            if (StringUtils.hasText(str(config.get("orderBy")))) {
                String[] bits = str(config.get("orderBy")).trim().split("\\s+");
                SqlTokens.identifier(bits[0], "报表排序列");
                if (bits.length > 1) {
                    String direction = bits[1].toUpperCase(Locale.ROOT);
                    if (!direction.equals("ASC") && !direction.equals("DESC")) {
                        throw new IllegalArgumentException("非法排序方向：" + bits[1]);
                    }
                }
            }
        }
    }

    /**
     * 报表数据源泛化：
     * <ul>
     *   <li>{@code templateConfigJson.sql}：自定义只读 SQL（SqlGuard 校验）；</li>
     *   <li>{@code templateConfigJson.table}：表 + 可选 columns/where/orderBy（标识符与条件均走白名单）；</li>
     *   <li>都未配置时回退旧演示类型（summary/chart/tabular）。</li>
     * </ul>
     */
    private String buildQuerySql(ReportDefinition r) {
        Object parsed = parseJson(r.getTemplateConfigJson());
        if (parsed instanceof Map<?, ?> config) {
            String sql = str(config.get("sql"));
            if (StringUtils.hasText(sql)) {
                String rendered = renderTemplate(sql);
                SqlGuard.validate(rendered, false);
                return rendered;
            }
            String table = str(config.get("table"));
            if (StringUtils.hasText(table)) {
                return tableSql(config, table.trim());
            }
        }
        String type = r.getReportType() == null ? "tabular" : r.getReportType().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "summary" -> "SELECT 'summary' AS category, COUNT(1) AS total FROM t_user";
            case "chart" -> "SELECT 'series' AS series, DATE_FORMAT(created_at,'%Y-%m-%d') AS dt, COUNT(1) AS value FROM t_user GROUP BY dt ORDER BY dt LIMIT 100";
            case "tabular" -> "SELECT id, username, email, created_at FROM t_user ORDER BY id LIMIT 100";
            default -> "SELECT 1 AS value";
        };
    }

    private String tableSql(Map<?, ?> config, String table) {
        StringBuilder sql = new StringBuilder("SELECT ");
        Object columnsObj = config.get("columns");
        if (columnsObj instanceof List<?> columns && !columns.isEmpty()) {
            List<String> parts = new ArrayList<>();
            for (Object column : columns) {
                if (column != null && StringUtils.hasText(String.valueOf(column))) {
                    parts.add(SqlTokens.identifier(String.valueOf(column), "报表输出列"));
                }
            }
            sql.append(parts.isEmpty() ? "*" : String.join(", ", parts));
        } else {
            sql.append("*");
        }
        sql.append(" FROM ").append(SqlTokens.identifier(table, "报表源表"));

        List<String> conditions = new ArrayList<>();
        if (config.get("where") instanceof List<?> where) {
            for (Object condition : where) {
                if (condition != null && StringUtils.hasText(String.valueOf(condition))) {
                    conditions.add(SqlTokens.filter(String.valueOf(condition)));
                }
            }
        }
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        if (StringUtils.hasText(str(config.get("orderBy")))) {
            String[] bits = str(config.get("orderBy")).trim().split("\\s+");
            sql.append(" ORDER BY ").append(SqlTokens.identifier(bits[0], "报表排序列"));
            if (bits.length > 1) {
                sql.append(' ').append(bits[1].toUpperCase(Locale.ROOT));
            }
        }
        return sql.toString();
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /** 渲染 SQL 模板（{{ today }}/{{ current_username }} 等白名单变量），失败抛错由上层处理。 */
    private String renderTemplate(String sql) {
        return SqlTemplate.render(sql, SqlTemplate.currentUserContext(currentUsername()));
    }

    private String currentUsername() {
        if (userDao == null) {
            return null;
        }
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            User user = userId == null ? null : userDao.findById(userId);
            return user == null ? null : user.getUsername();
        } catch (Exception e) {
            return null;
        }
    }

    private List<Map<String, Object>> toObjectRows(QueryResult result) {
        List<Map<String, Object>> rows = new ArrayList<>();
        List<QueryColumn> columns = result.getColumns();
        if (columns == null || columns.isEmpty()) {
            return rows;
        }
        for (List<Object> raw : result.getRows()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 0; i < columns.size(); i++) {
                row.put(columns.get(i).getName(), i < raw.size() ? raw.get(i) : null);
            }
            rows.add(row);
        }
        return rows;
    }

    @SuppressWarnings("unchecked")
    private Object parseJson(String json) {
        if (!StringUtils.hasText(json)) return null;
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            try {
                return objectMapper.readValue(json, new TypeReference<List<Object>>() {});
            } catch (Exception ex) {
                return json;
            }
        }
    }

    private byte[] exportWord(Map<String, Object> data) {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph title = doc.createParagraph();
            XWPFRun tr = title.createRun();
            tr.setText(String.valueOf(data.getOrDefault("name", "Report")));
            tr.setBold(true);
            tr.setFontSize(16);

            XWPFParagraph info = doc.createParagraph();
            info.createRun().setText("Generated at: " + data.getOrDefault("generatedAt", LocalDateTime.now().format(DATE_TIME_FORMATTER)));

            List<QueryColumn> cols = (List<QueryColumn>) data.get("columns");
            List<Map<String, Object>> rows = (List<Map<String, Object>>) data.get("rows");
            if (cols != null && !cols.isEmpty() && rows != null) {
                String header = cols.stream().map(QueryColumn::getName).collect(Collectors.joining(" | "));
                doc.createParagraph().createRun().setText(header);
                for (Map<String, Object> row : rows) {
                    String line = cols.stream()
                        .map(c -> row.getOrDefault(c.getName(), "").toString())
                        .collect(Collectors.joining(" | "));
                    doc.createParagraph().createRun().setText(line);
                }
            }
            doc.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            return ("Report content (Word export failed): " + e.getMessage()).getBytes();
        }
    }

    private byte[] exportPpt(Map<String, Object> data) {
        try (XMLSlideShow ppt = new XMLSlideShow(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XSLFSlide slide = ppt.createSlide();
            org.apache.poi.xslf.usermodel.XSLFTextBox tb = slide.createTextBox();
            tb.setText(String.valueOf(data.getOrDefault("name", "Report")) + "\n" + data.getOrDefault("generatedAt", ""));
            ppt.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            return ("Report content (PPT export failed): " + e.getMessage()).getBytes();
        }
    }

    private byte[] exportPdf(Long id, Map<String, Object> data) {
        // 挂接看板且截图服务可用 → PDF 首页为真实看板截图（sidecar 渲染）；失败回退文字 PDF，导出永不被截图故障阻塞
        try {
            if (attachedDashboardId(id) != null && screenshotClient != null && screenshotClient.isAvailable()) {
                byte[] dashboard = dashboardPdf(id);
                if (dashboard != null && dashboard.length > 0) {
                    return dashboard;
                }
            }
        } catch (Exception e) {
            // 降级为文字版 PDF
        }
        return exportTextPdf(data);
    }

    private byte[] exportTextPdf(Map<String, Object> data) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            PDType0Font font = null;
            java.io.File ttc = new java.io.File("C:\\Windows\\Fonts\\msyh.ttc");
            if (ttc.exists()) {
                font = PDType0Font.load(doc, ttc);
            } else {
                font = PDType0Font.load(doc, getClass().getResourceAsStream("/fonts/SimSun.ttf") == null
                    ? getClass().getResourceAsStream("/static/SimSun.ttf") == null
                    ? getClass().getClassLoader().getResourceAsStream("fonts/SimSun.ttf") : getClass().getResourceAsStream("/static/SimSun.ttf")
                    : getClass().getResourceAsStream("/fonts/SimSun.ttf"), false);
            }
            if (font == null) {
                font = PDType0Font.load(doc, getClass().getResourceAsStream("/org/apache/pdfbox/resources/ttf/Helvetica.ttf"), false);
            }
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                if (font != null) cs.setFont(font, 14);
                cs.newLineAtOffset(50, 750);
                cs.showText(String.valueOf(data.getOrDefault("name", "Report")));
                cs.endText();
                cs.beginText();
                if (font != null) cs.setFont(font, 10);
                cs.newLineAtOffset(50, 730);
                cs.showText("Generated at: " + data.getOrDefault("generatedAt", ""));
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            return ("Report content (PDF export failed): " + e.getMessage()).getBytes();
        }
    }
}
