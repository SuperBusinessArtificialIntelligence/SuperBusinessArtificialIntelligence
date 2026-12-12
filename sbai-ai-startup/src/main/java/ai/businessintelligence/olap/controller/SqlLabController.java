package ai.businessintelligence.olap.controller;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.olap.dao.SqlLabDao;
import ai.businessintelligence.olap.entity.SavedQuery;
import ai.businessintelligence.olap.entity.SqlHistory;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * SQL Lab 服务端化（对齐 Superset SQL Lab）：查询历史（服务端、可检索）与保存查询（同名覆盖）。
 * 历史按用户隔离；管理员可查看全部历史。
 */
@RestController
@RequestMapping("/api/v1/sqllab")
public class SqlLabController {

    @Autowired private SqlLabDao sqlLabDao;

    @GetMapping("/history")
    public ApiResponse<List<SqlHistory>> history(
            @RequestParam(required = false) Long datasourceId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "50") int limit) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (isAdmin()) {
            return ApiResponse.ok(sqlLabDao.findHistoryAll(datasourceId, keyword, limit));
        }
        return ApiResponse.ok(sqlLabDao.findHistory(userId, datasourceId, keyword, limit));
    }

    @PostMapping("/history")
    public ApiResponse<Void> recordHistory(@RequestBody Map<String, Object> body) {
        SqlHistory history = new SqlHistory();
        history.setUserId(SecurityUtils.getCurrentUserId());
        history.setUsername(String.valueOf(body.getOrDefault("username", "")));
        history.setDatasourceId(toLong(body.get("datasourceId")));
        history.setSqlText(String.valueOf(body.getOrDefault("sql", "")));
        history.setStatus(String.valueOf(body.getOrDefault("status", "SUCCESS")));
        history.setDurationMs(toInt(body.get("durationMs")));
        history.setRowCount(toInt(body.get("rowCount")));
        if (history.getSqlText() != null && !history.getSqlText().isBlank()) {
            sqlLabDao.insertHistory(history);
        }
        return ApiResponse.ok();
    }

    @GetMapping("/saved")
    public ApiResponse<List<SavedQuery>> saved() {
        return ApiResponse.ok(sqlLabDao.findSaved(SecurityUtils.getCurrentUserId()));
    }

    /** 保存查询：{name, datasourceId, sql}，同名覆盖 */
    @PostMapping("/saved")
    public ApiResponse<Void> save(@RequestBody Map<String, Object> body) {
        SavedQuery saved = new SavedQuery();
        saved.setUserId(SecurityUtils.getCurrentUserId());
        saved.setName(String.valueOf(body.getOrDefault("name", "")));
        saved.setDatasourceId(toLong(body.get("datasourceId")));
        saved.setSqlText(String.valueOf(body.getOrDefault("sql", "")));
        if (saved.getName() == null || saved.getName().isBlank()) {
            throw new IllegalArgumentException("保存查询名称不能为空");
        }
        if (saved.getSqlText() == null || saved.getSqlText().isBlank()) {
            throw new IllegalArgumentException("保存查询 SQL 不能为空");
        }
        sqlLabDao.upsertSaved(saved);
        return ApiResponse.ok();
    }

    @DeleteMapping("/saved/{id}")
    public ApiResponse<Void> deleteSaved(@PathVariable Long id) {
        sqlLabDao.deleteSaved(SecurityUtils.getCurrentUserId(), id);
        return ApiResponse.ok();
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        return authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private static Long toLong(Object value) {
        try {
            return value == null ? null : Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer toInt(Object value) {
        try {
            return value == null ? null : Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
