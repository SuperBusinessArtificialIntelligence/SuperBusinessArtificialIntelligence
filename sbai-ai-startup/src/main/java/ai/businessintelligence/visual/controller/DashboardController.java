package ai.businessintelligence.visual.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.visual.dto.DashboardChartLinkRequest;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.Dashboard;
import ai.businessintelligence.visual.service.DashboardAccessService;
import ai.businessintelligence.visual.service.DashboardService;
import java.util.List;
import java.util.Map;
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

@RestController
@RequestMapping("/api/v1/dashboards")
public class DashboardController {

    @Autowired private DashboardService dashboardService;
    @Autowired private DashboardAccessService dashboardAccessService;
    @Autowired private ai.businessintelligence.visual.dao.DashboardAclDao dashboardAclDao;
    @Autowired private ai.businessintelligence.visual.service.ThumbnailService thumbnailService;

    @GetMapping
    public ApiResponse<List<Dashboard>> list(@RequestParam(required = false) String search) {
        return ApiResponse.ok(dashboardService.list(search));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> get(@PathVariable Long id) {
        dashboardAccessService.assertCanView(id);
        return ApiResponse.ok(dashboardService.get(id));
    }

    @GetMapping("/{id}/charts")
    public ApiResponse<List<Chart>> charts(@PathVariable Long id) {
        dashboardAccessService.assertCanView(id);
        return ApiResponse.ok(dashboardService.charts(id));
    }

    @PostMapping("/{id}/charts")
    public ApiResponse<List<Chart>> linkCharts(@PathVariable Long id, @RequestBody DashboardChartLinkRequest request) {
        dashboardAccessService.assertCanEdit(id);
        return ApiResponse.ok(dashboardService.linkCharts(id, request == null ? null : request.getChartIds()));
    }

    @DeleteMapping("/{id}/charts/{chartId}")
    public ApiResponse<List<Chart>> unlinkChart(@PathVariable Long id, @PathVariable Long chartId) {
        dashboardAccessService.assertCanEdit(id);
        return ApiResponse.ok(dashboardService.unlinkChart(id, chartId));
    }

    @PostMapping
    public ApiResponse<Dashboard> create(@RequestBody Dashboard request) {
        return ApiResponse.ok(dashboardService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Dashboard> update(@PathVariable Long id, @RequestBody Dashboard request) {
        dashboardAccessService.assertCanEdit(id);
        return ApiResponse.ok(dashboardService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dashboardAccessService.assertCanEdit(id);
        dashboardService.delete(id);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<Dashboard> publish(@PathVariable Long id) {
        dashboardAccessService.assertCanEdit(id);
        return ApiResponse.ok(dashboardService.publish(id));
    }

    /** 生成并刷新看板缩略图（sbai-shot sidecar；未启用时报 422，前端降级隐藏入口）。 */
    @PostMapping("/{id}/thumbnail")
    public ApiResponse<?> thumbnail(@PathVariable Long id) {
        return ApiResponse.ok(thumbnailService.generate(id));
    }

    @PostMapping("/{id}/clone")
    public ApiResponse<Dashboard> clone(@PathVariable Long id) {
        dashboardAccessService.assertCanEdit(id);
        return ApiResponse.ok(dashboardService.clone(id));
    }

    /** 看板迁移包导出：看板 + 布局 + 全部图表定义（JSON 下载）。 */
    @GetMapping("/{id}/export")
    public ApiResponse<Map<String, Object>> exportBundle(@PathVariable Long id) {
        dashboardAccessService.assertCanView(id);
        return ApiResponse.ok(dashboardService.exportBundle(id));
    }

    /** 看板迁移包导入：创建新图表并重映射布局 chartId。 */
    @PostMapping("/import")
    public ApiResponse<Dashboard> importBundle(@RequestBody Map<String, Object> bundle) {
        String suffix = bundle.get("nameSuffix") == null ? "" : String.valueOf(bundle.get("nameSuffix"));
        Object payload = bundle.getOrDefault("bundle", bundle);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload;
        return ApiResponse.ok(dashboardService.importBundle(data, suffix));
    }

    // ==================== 看板访问规则管理（ACL，仅管理员） ====================

    @GetMapping("/{id}/acl")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<ai.businessintelligence.visual.entity.DashboardAcl>> listAcl(@PathVariable Long id) {
        return ApiResponse.ok(dashboardAclDao.findByDashboard(id));
    }

    /** 新增访问规则：{roleCode 或 userId, effect=VIEW/EDIT}，至少一项 */
    @PostMapping("/{id}/acl")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ai.businessintelligence.visual.entity.DashboardAcl> addAcl(
            @PathVariable Long id, @RequestBody ai.businessintelligence.visual.entity.DashboardAcl acl) {
        if ((acl.getRoleCode() == null || acl.getRoleCode().isBlank()) && acl.getUserId() == null) {
            throw new IllegalArgumentException("roleCode 与 userId 至少配置一项");
        }
        String effect = acl.getEffect() == null ? "VIEW" : acl.getEffect().toUpperCase();
        if (!effect.equals("VIEW") && !effect.equals("EDIT")) {
            throw new IllegalArgumentException("effect 仅支持 VIEW/EDIT");
        }
        acl.setDashboardId(id);
        acl.setEffect(effect);
        String createdBy;
        try {
            createdBy = String.valueOf(ai.businessintelligence.common.SecurityUtils.getCurrentUserId());
        } catch (Exception e) {
            createdBy = "admin";
        }
        acl.setCreatedBy(createdBy);
        dashboardAclDao.insert(acl);
        return ApiResponse.ok(acl);
    }

    @DeleteMapping("/{id}/acl/{aclId}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteAcl(@PathVariable Long id, @PathVariable Long aclId) {
        dashboardAclDao.delete(aclId);
        return ApiResponse.ok();
    }
}
