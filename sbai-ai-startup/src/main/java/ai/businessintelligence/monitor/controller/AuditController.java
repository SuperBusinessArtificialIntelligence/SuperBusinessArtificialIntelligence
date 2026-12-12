package ai.businessintelligence.monitor.controller;

import ai.businessintelligence.monitor.entity.AuditLog;
import ai.businessintelligence.monitor.service.AuditService;
import ai.businessintelligence.common.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/monitor/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
public class AuditController {
    @Autowired private AuditService auditService;

    @GetMapping
    public ApiResponse<?> list(@RequestParam(required = false, defaultValue = "1") int page,
                               @RequestParam(required = false, defaultValue = "100") int size) {
        return ApiResponse.ok(auditService.list(page, size));
    }

    @GetMapping("/stats")
    public ApiResponse<?> stats() { return ApiResponse.ok(Map.of("total", auditService.getStats())); }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false, defaultValue = "1") int page,
                                         @RequestParam(required = false, defaultValue = "100") int size) {
        List<AuditLog> logs = auditService.list(page, size);
        StringBuilder csv = new StringBuilder("id,user_id,username,action,resource_type,resource_id,client_ip,status\n");
        for (AuditLog log : logs) {
            csv.append(log.getId()).append(',')
                .append(log.getUserId()).append(',')
                .append(nullSafe(log.getUsername())).append(',')
                .append(nullSafe(log.getAction())).append(',')
                .append(nullSafe(log.getResourceType())).append(',')
                .append(nullSafe(log.getResourceId())).append(',')
                .append(nullSafe(log.getClientIp())).append(',')
                .append(log.getStatus()).append('\n');
        }
        byte[] bytes = csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit-logs.csv\"")
            .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .body(bytes);
    }

    private static String nullSafe(String v) { return v == null ? "" : v.replace(",", " "); }
}
