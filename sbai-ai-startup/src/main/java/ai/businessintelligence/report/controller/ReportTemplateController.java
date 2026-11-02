package ai.businessintelligence.report.controller;

import ai.businessintelligence.report.entity.ReportTemplate;
import ai.businessintelligence.report.service.ReportTemplateService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import ai.businessintelligence.report.entity.ReportTemplate;

@RestController
@RequestMapping("/api/v1/report-templates")
public class ReportTemplateController {
    @Autowired private ReportTemplateService reportTemplateService;

    @GetMapping
    public ApiResponse<?> list(@RequestParam(required = false) String category, @RequestParam(required = false) String search) { return ApiResponse.ok(reportTemplateService.list(category, search)); }
    @PostMapping
    public ApiResponse<?> create(@RequestBody ReportTemplate t) { return ApiResponse.ok(reportTemplateService.create(t)); }
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) { reportTemplateService.delete(id); return ApiResponse.ok(); }
}
