package ai.businessintelligence.governance.controller;

import ai.businessintelligence.governance.entity.MaskingRule;
import ai.businessintelligence.governance.service.MaskingRuleService;
import ai.businessintelligence.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/governance/masking")
public class MaskingController {
    @Autowired private MaskingRuleService maskingRuleService;

    @GetMapping
    public ApiResponse<?> list() { return ApiResponse.ok(maskingRuleService.list()); }

    @PostMapping
    public ApiResponse<?> create(@RequestBody MaskingRule rule) { return ApiResponse.ok(maskingRuleService.create(rule)); }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody MaskingRule rule) {
        rule.setId(id);
        return ApiResponse.ok(maskingRuleService.update(rule));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) { maskingRuleService.delete(id); return ApiResponse.ok(); }
}
