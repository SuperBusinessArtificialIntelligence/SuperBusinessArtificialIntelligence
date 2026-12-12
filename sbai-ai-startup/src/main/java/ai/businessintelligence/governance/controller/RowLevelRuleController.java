package ai.businessintelligence.governance.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.governance.entity.RowLevelRule;
import ai.businessintelligence.governance.service.RowLevelSecurityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/governance/row-level")
public class RowLevelRuleController {

    @Autowired private RowLevelSecurityService rowLevelSecurityService;

    @GetMapping
    public ApiResponse<?> list() {
        return ApiResponse.ok(rowLevelSecurityService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<?> get(@PathVariable Long id) {
        return ApiResponse.ok(rowLevelSecurityService.get(id));
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody RowLevelRule rule) {
        return ApiResponse.ok(rowLevelSecurityService.create(rule));
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody RowLevelRule rule) {
        return ApiResponse.ok(rowLevelSecurityService.update(id, rule));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        rowLevelSecurityService.delete(id);
        return ApiResponse.ok();
    }
}
