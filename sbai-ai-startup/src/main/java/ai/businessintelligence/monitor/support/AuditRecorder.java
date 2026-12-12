package ai.businessintelligence.monitor.support;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.monitor.entity.AuditLog;
import ai.businessintelligence.monitor.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 审计写入器：统一补齐用户、IP、UA 并落库。
 *
 * <p>审计失败绝不影响业务（吞掉所有异常并记 warn 日志）。
 */
@Component
public class AuditRecorder {

    private static final Logger log = LoggerFactory.getLogger(AuditRecorder.class);

    @Autowired private AuditService auditService;
    @Autowired private UserDao userDao;

    /**
     * @param status 1=成功，0=失败/异常
     * @param duration 执行耗时（毫秒），可为 null
     */
    public void record(String action, String resourceType, Object resourceId, String detailJson, Integer status, Integer duration) {
        try {
            AuditLog entry = new AuditLog();
            fillUser(entry);
            fillRequest(entry);
            entry.setAction(action);
            entry.setResourceType(resourceType);
            entry.setResourceId(resourceId == null ? null : String.valueOf(resourceId));
            entry.setDetailJson(detailJson);
            entry.setStatus(status == null ? 1 : status);
            entry.setDuration(duration);
            entry.setCreatedAt(LocalDateTime.now());
            auditService.insert(entry);
        } catch (Exception e) {
            log.warn("审计日志写入失败 action={} : {}", action, e.getMessage());
        }
    }

    private void fillUser(AuditLog entry) {
        if (!SecurityUtils.isAuthenticated()) {
            entry.setUsername("anonymous");
            return;
        }
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            entry.setUserId(userId);
            User user = userId == null ? null : userDao.findById(userId);
            entry.setUsername(user != null && user.getUsername() != null ? user.getUsername() : String.valueOf(userId));
        } catch (Exception e) {
            entry.setUsername("unknown");
        }
    }

    private void fillRequest(AuditLog entry) {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return;
        }
        HttpServletRequest request = attributes.getRequest();
        entry.setClientIp(clientIp(request));
        String ua = request.getHeader("User-Agent");
        if (ua != null && ua.length() > 200) {
            ua = ua.substring(0, 200);
        }
        entry.setUserAgent(ua);
    }

    private String clientIp(HttpServletRequest request) {
        String[] headers = {"X-Forwarded-For", "X-Real-IP"};
        for (String header : headers) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank()) {
                int comma = value.indexOf(',');
                return (comma > 0 ? value.substring(0, comma) : value).trim();
            }
        }
        return request.getRemoteAddr();
    }
}
