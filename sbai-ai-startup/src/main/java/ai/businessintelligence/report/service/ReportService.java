package ai.businessintelligence.report.service;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.report.dao.ReportDao;
import ai.businessintelligence.report.entity.ReportDefinition;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<ReportDefinition> list() {
        return reportDao.findAll();
    }

    public List<ReportDefinition> search(String keyword) {
        return reportDao.search(keyword);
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
            case "pdf" -> exportPdf(generated);
            default -> ("Report content: " + generated.get("name")).getBytes();
        };
    }

    private void validate(ReportDefinition r) {
        if (r == null || !StringUtils.hasText(r.getName())) {
            throw new IllegalArgumentException("报表名称不能为空");
        }
    }

    private String buildQuerySql(ReportDefinition r) {
        String type = r.getReportType() == null ? "tabular" : r.getReportType().toLowerCase();
        return switch (type) {
            case "summary" -> "SELECT 'summary' AS category, COUNT(1) AS total FROM t_user";
            case "chart" -> "SELECT 'series' AS series, DATE_FORMAT(created_at,'%Y-%m-%d') AS dt, COUNT(1) AS value FROM t_user GROUP BY dt ORDER BY dt LIMIT 100";
            case "tabular" -> "SELECT id, username, email, created_at FROM t_user ORDER BY id LIMIT 100";
            default -> "SELECT 1 AS value";
        };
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

    private byte[] exportPdf(Map<String, Object> data) {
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
