package ai.businessintelligence.report.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.report.service.ReportSubscriptionService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportSubscriptionController {

    @Autowired private ReportSubscriptionService subscriptionService;

    @GetMapping("/{id}/subscriptions")
    public ApiResponse<?> list(@PathVariable Long id) {
        return ApiResponse.ok(subscriptionService.listByReport(id));
    }

    @PostMapping("/{id}/subscribe")
    public ApiResponse<?> subscribe(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> req = body == null ? Map.of() : body;
        String channel = req.get("channel") == null ? null : String.valueOf(req.get("channel"));
        Long userId = req.get("userId") == null ? null : Long.valueOf(String.valueOf(req.get("userId")));
        return ApiResponse.ok(subscriptionService.subscribe(id, channel, userId));
    }

    @PostMapping("/{id}/unsubscribe")
    public ApiResponse<?> unsubscribe(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> req = body == null ? Map.of() : body;
        Long userId = req.get("userId") == null ? null : Long.valueOf(String.valueOf(req.get("userId")));
        return ApiResponse.ok(subscriptionService.unsubscribe(id, userId));
    }
}
