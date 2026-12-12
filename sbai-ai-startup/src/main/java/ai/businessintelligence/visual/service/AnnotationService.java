package ai.businessintelligence.visual.service;

import ai.businessintelligence.system.service.TenantIsolationService;
import ai.businessintelligence.visual.dao.AnnotationDao;
import ai.businessintelligence.visual.entity.Annotation;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 注释层服务：CRUD + 租户隔离（创建归属创建者租户，非管理员仅见本租户注释）。
 * 校验口径：dashboardId 与 timeValue 必填；color 限定十六进制色或空。
 */
@Service
public class AnnotationService {

    @Autowired private AnnotationDao annotationDao;
    @Autowired private TenantIsolationService tenantIsolationService;

    public List<Annotation> list(Long dashboardId, Long chartId) {
        if (dashboardId == null) {
            throw new IllegalArgumentException("dashboardId 不能为空");
        }
        List<Annotation> all = annotationDao.findByDashboard(dashboardId, chartId);
        if (tenantIsolationService.isAdmin()) {
            return all;
        }
        long mine = tenantIsolationService.currentTenantId();
        return all.stream().filter(a -> a.getTenantId() == null || a.getTenantId() == mine).toList();
    }

    public Annotation create(Annotation annotation) {
        validate(annotation);
        annotation.setId(null);
        annotation.setCreatedBy(currentUsername());
        annotation.setTenantId(tenantIsolationService.currentTenantId());
        Long id = annotationDao.insert(annotation);
        return annotationDao.findById(id);
    }

    public Annotation update(Long id, Annotation annotation) {
        Annotation existing = annotationDao.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("注释不存在: " + id);
        }
        annotation.setId(id);
        annotation.setDashboardId(existing.getDashboardId());
        validate(annotation);
        annotationDao.update(annotation);
        return annotationDao.findById(id);
    }

    public void delete(Long id) {
        annotationDao.delete(id);
    }

    private void validate(Annotation a) {
        if (a.getDashboardId() == null) {
            throw new IllegalArgumentException("dashboardId 不能为空");
        }
        if (a.getTimeValue() == null || a.getTimeValue().isBlank()) {
            throw new IllegalArgumentException("timeValue 不能为空");
        }
        if (a.getColor() != null && !a.getColor().isBlank()
            && !a.getColor().matches("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")) {
            throw new IllegalArgumentException("color 需为十六进制颜色，如 #ef4444");
        }
        if (a.getEndValue() != null && a.getEndValue().isBlank()) {
            a.setEndValue(null);
        }
        if (a.getLabel() != null && a.getLabel().length() > 255) {
            a.setLabel(a.getLabel().substring(0, 255));
        }
        if (!Objects.equals(a.getEndValue(), null) && Objects.equals(a.getEndValue(), a.getTimeValue())) {
            a.setEndValue(null);
        }
    }

    private String currentUsername() {
        try {
            org.springframework.security.core.Authentication auth =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof Long userId) {
                return String.valueOf(userId);
            }
            return auth != null ? auth.getName() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
