package ai.businessintelligence.governance.controller;

import ai.businessintelligence.governance.entity.QualityRule;
import ai.businessintelligence.governance.service.QualityScoreService;
import ai.businessintelligence.governance.service.QualityService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/governance/quality")
public class QualityController {
    @Autowired private QualityService qualityService;
    @Autowired private QualityScoreService qualityScoreService;

    @GetMapping("/rules")
    public ApiResponse<?> rules() { return ApiResponse.ok(qualityService.listRules()); }

    @PostMapping("/rules")
    public ApiResponse<?> createRule(@RequestBody QualityRule rule) { return ApiResponse.ok(qualityService.createRule(rule)); }

    @PostMapping("/rules/{id}/execute")
    public ApiResponse<?> executeRule(@PathVariable Long id) { return ApiResponse.ok(qualityService.executeRule(id)); }

    @GetMapping("/scorecard")
    public ApiResponse<?> scorecard(@RequestParam(defaultValue = "datasource") String sourceType,
                                    @RequestParam(required = false, defaultValue = "1") Long sourceId) {
        return ApiResponse.ok(qualityScoreService.getScorecard(sourceType, sourceId));
    }

    @GetMapping("/trend")
    public ApiResponse<?> trend(@RequestParam(defaultValue = "datasource") String sourceType,
                                @RequestParam(required = false, defaultValue = "1") Long sourceId,
                                @RequestParam(required = false, defaultValue = "30") Integer days) {
        return ApiResponse.ok(qualityScoreService.getTrend(sourceType, sourceId));
    }

    @GetMapping("/alerts")
    public ApiResponse<?> alerts() { return ApiResponse.ok(qualityScoreService.getAlerts()); }

    @GetMapping("/rules/{id}/schedule")
    public ApiResponse<?> ruleSchedule(@PathVariable Long id) {
        return ApiResponse.ok(qualityService.scheduleInfo(id));
    }

    @PutMapping("/rules/{id}/schedule")
    public ApiResponse<?> updateRuleSchedule(@PathVariable Long id, @RequestBody java.util.Map<String, Object> body) {
        Object cron = body.get("cron");
        Object notify = body.get("notifyOnFail");
        QualityRule patch = new QualityRule();
        patch.setId(id);
        if (cron != null) {
            String cronText = String.valueOf(cron).trim();
            if (!cronText.isEmpty() && !ai.businessintelligence.scheduler.CronSupport.isValid(cronText)) {
                return ApiResponse.fail(400, "非法 Cron 表达式：" + cronText);
            }
            patch.setScheduleCron(cronText.isEmpty() ? null : cronText);
        }
        if (notify != null) {
            patch.setNotifyOnFail(Boolean.parseBoolean(String.valueOf(notify)) ? 1 : 0);
        }
        return ApiResponse.ok(qualityService.updateRuleSchedule(id, patch));
    }

    @GetMapping("/periodic-summary")
    public ApiResponse<?> periodicSummary() {
        return ApiResponse.ok(qualityService.periodicSummary());
    }
}
