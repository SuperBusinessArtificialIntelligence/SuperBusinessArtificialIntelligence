package ai.businessintelligence.report.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.report.entity.ReportDefinition;
import ai.businessintelligence.report.service.ReportService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    @Autowired private ReportService reportService;

    @GetMapping
    public ApiResponse<?> list(@RequestParam(required = false) String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            return ApiResponse.ok(reportService.search(keyword));
        }
        return ApiResponse.ok(reportService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) {
        return ApiResponse.ok(reportService.get(id));
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody ReportDefinition req) {
        ReportDefinition created = reportService.create(req);
        return ApiResponse.ok(created);
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ReportDefinition req) {
        ReportDefinition updated = reportService.update(id, req);
        return ApiResponse.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        reportService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/generate")
    public ApiResponse<?> generate(@PathVariable Long id) {
        Map<String, Object> result = reportService.generateReport(id);
        return ApiResponse.ok(result);
    }

    @GetMapping("/{id}/schedule")
    public ApiResponse<?> scheduleInfo(@PathVariable Long id) {
        return ApiResponse.ok(reportService.scheduleInfo(id));
    }

    /** 设置定时生成：cron + enabled；cron 为空表示关闭 */
    @PutMapping("/{id}/schedule")
    public ApiResponse<?> updateSchedule(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        ReportDefinition update = new ReportDefinition();
        Object cron = body.get("cron");
        if (cron != null) {
            String cronText = String.valueOf(cron).trim();
            if (!cronText.isEmpty() && !ai.businessintelligence.scheduler.CronSupport.isValid(cronText)) {
                return ApiResponse.fail(400, "非法 Cron 表达式：" + cronText);
            }
            update.setScheduleCron(cronText.isEmpty() ? null : cronText);
        }
        Object enabled = body.get("enabled");
        if (enabled != null) {
            boolean on = Boolean.parseBoolean(String.valueOf(enabled));
            update.setScheduleEnabled(on ? 1 : 0);
        }
        return ApiResponse.ok(reportService.update(id, update));
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> export(@PathVariable Long id, @RequestParam(required = false, defaultValue = "pdf") String format) {
        byte[] data = reportService.export(id, format);
        String fmt = format == null ? "pdf" : format.toLowerCase();
        String contentType = switch (fmt) {
            case "word", "docx", "doc" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "ppt", "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case "pdf" -> "application/pdf";
            case "xlsx", "excel" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            default -> "application/octet-stream";
        };
        String filename = "report." + (fmt.equals("doc") ? "docx" : fmt.equals("ppt") ? "pptx" : fmt.equals("excel") ? "xlsx" : fmt);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .contentType(MediaType.parseMediaType(contentType))
            .body(data);
    }

    /**
     * 报表附件预生成/下载（与定时分发同源逻辑）：
     * 挂接看板 → 截图 PDF（sidecar 失败降级 xlsx 数据）；SQL/表模式 → xlsx 数据。
     * 用于前端"下载附件"按钮与人工验证 sidecar 链路。
     */
    @GetMapping("/{id}/attachment")
    public ResponseEntity<byte[]> attachment(@PathVariable Long id) {
        Map<String, Object> attachment = reportService.generateAttachment(id);
        if (attachment == null) {
            return ResponseEntity.noContent().build();
        }
        String filename = String.valueOf(attachment.get("filename"));
        byte[] bytes = (byte[]) attachment.get("bytes");
        MediaType mediaType = filename.endsWith(".pdf") ? MediaType.APPLICATION_PDF
            : MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .contentType(mediaType)
            .body(bytes);
    }
}
