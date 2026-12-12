package ai.businessintelligence.visual.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.visual.entity.Annotation;
import ai.businessintelligence.visual.service.AnnotationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 注释层（对齐 Superset Annotations 基础能力）：看板/图表 x 轴标注事件与区间。
 * 认证即用（查看走看板 ACL 的上游链路；写操作记录创建者并按租户隔离）。
 */
@RestController
@RequestMapping("/api/v1/annotations")
public class AnnotationController {

    @Autowired private AnnotationService annotationService;

    @GetMapping
    public ApiResponse<?> list(@RequestParam Long dashboardId, @RequestParam(required = false) Long chartId) {
        return ApiResponse.ok(annotationService.list(dashboardId, chartId));
    }

    @PostMapping
    public ApiResponse<?> create(@RequestBody Annotation annotation) {
        return ApiResponse.ok(annotationService.create(annotation));
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody Annotation annotation) {
        return ApiResponse.ok(annotationService.update(id, annotation));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        annotationService.delete(id);
        return ApiResponse.ok();
    }
}
