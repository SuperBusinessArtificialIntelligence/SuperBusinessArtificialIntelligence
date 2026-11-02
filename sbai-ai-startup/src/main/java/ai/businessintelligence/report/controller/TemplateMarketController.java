package ai.businessintelligence.report.controller;

import ai.businessintelligence.report.entity.ReportTemplate;
import ai.businessintelligence.report.service.ReportTemplateService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/templates")
public class TemplateMarketController {
    @Autowired private ReportTemplateService reportTemplateService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(reportTemplateService.list(null, null)); }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) {
        return ApiResponse.ok(reportTemplateService.list(null, null).stream()
            .filter(t -> id.equals(t.getId())).findFirst().orElse(null));
    }

    @PostMapping("/{id}/apply")
    public ApiResponse<?> apply(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> options) {
        ReportTemplate template = reportTemplateService.list(null, null).stream()
            .filter(t -> id.equals(t.getId())).findFirst().orElse(null);
        if (template == null) {
            return ApiResponse.fail(404, "template not found");
        }
        return ApiResponse.ok(Map.of("templateId", id, "applied", true));
    }
}
