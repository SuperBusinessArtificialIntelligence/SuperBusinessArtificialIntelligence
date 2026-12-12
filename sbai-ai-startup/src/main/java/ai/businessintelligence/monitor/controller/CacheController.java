package ai.businessintelligence.monitor.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.datasource.cache.QueryResultCache;
import org.springframework.beans.factory.annotation.Autowired;import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** 查询结果缓存管理：状态查看与立即清空（仅 ROLE_ADMIN，方法级 RBAC + 代码内双保险）。 */
@RestController
@RequestMapping("/api/v1/monitor/cache")
public class CacheController {

    @Autowired(required = false)
    private QueryResultCache queryResultCache;

    @GetMapping("/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> status() {
        return ApiResponse.ok(Map.of(
            "enabled", queryResultCache != null && queryResultCache.isEnabled(),
            "ttlSeconds", queryResultCache == null ? 0 : 300
        ));
    }

    @PostMapping("/flush")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<?> flush() {
        if (!isAdmin()) {
            throw new SecurityException("仅管理员可清空查询缓存");
        }
        int removed = queryResultCache == null ? 0 : queryResultCache.flush();
        return ApiResponse.ok(Map.of("removed", removed));
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        Set<String> roles = new LinkedHashSet<>();
        authentication.getAuthorities().forEach(a -> roles.add(a.getAuthority()));
        return roles.contains("ROLE_ADMIN");
    }
}
