package ai.businessintelligence.dataentry.controller;

import ai.businessintelligence.dataentry.service.ExcelExportService;
import ai.businessintelligence.dataentry.service.ExcelFusionService;
import ai.businessintelligence.dataentry.service.ExcelImportService;
import ai.businessintelligence.common.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/excel")
public class ExcelImportController {
    @Autowired private ExcelImportService excelImportService;
    @Autowired private ExcelExportService excelExportService;
    @Autowired private ExcelFusionService excelFusionService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(excelImportService.list()); }

    @PostMapping("/import")
    public ApiResponse<?> importExcel(@RequestParam("file") MultipartFile file,
                                      @RequestParam(required = false, defaultValue = "api") String createdBy) {
        return ApiResponse.ok(excelImportService.importExcel(file, createdBy));
    }

    @GetMapping("/imports")
    public ApiResponse<?> listImports() { return ApiResponse.ok(excelImportService.listImports()); }

    @GetMapping("/sheets/{importId}")
    public ApiResponse<?> sheets(@PathVariable Long importId) {
        var imp = excelImportService.getPreview(importId);
        String name = imp != null && imp.getFileName() != null ? imp.getFileName() : "sheet1";
        return ApiResponse.ok(List.of(Map.of("name", name)));
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody Map<String, Object> body) {
        Long formId = body.get("formId") == null ? null : Long.valueOf(String.valueOf(body.get("formId")));
        String format = body.getOrDefault("format", "xlsx").toString();
        byte[] bytes = excelExportService.export(formId, format);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"export." + format + "\"")
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(bytes);
    }

    @PostMapping("/fusion")
    public ApiResponse<?> fusion(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Long> ids = (List<Long>) body.getOrDefault("importIds", List.of());
        return ApiResponse.ok(excelFusionService.fusion(ids));
    }
}
