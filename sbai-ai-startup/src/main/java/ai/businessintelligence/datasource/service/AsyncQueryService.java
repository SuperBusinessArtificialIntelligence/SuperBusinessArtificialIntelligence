package ai.businessintelligence.datasource.service;

import ai.businessintelligence.common.SecurityUtils;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.support.SqlGuard;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * 异步查询（对齐 Superset SQL Lab async 的轻量实现）：
 * 提交即返回 jobId，后台线程池执行，轮询接口取结果；任务按用户隔离，过期自动清理。
 *
 * <p>适用于长查询：不阻塞 HTTP 线程；结果保留 {@value #JOB_TTL_MINUTES} 分钟。
 */
@Service
public class AsyncQueryService {

    private static final Logger log = LoggerFactory.getLogger(AsyncQueryService.class);
    private static final long JOB_TTL_MINUTES = 60;

    @Autowired private DataSourceService dataSourceService;

    private final ExecutorService executor = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "async-query");
        thread.setDaemon(true);
        return thread;
    });
    private final Map<String, Job> jobs = new ConcurrentHashMap<>();

    public static class Job {
        public final String id;
        public final Long userId;
        public final LocalDateTime createdAt;
        public volatile String status; // RUNNING / DONE / ERROR
        public volatile QueryResult result;
        public volatile String error;

        Job(Long userId) {
            this.id = UUID.randomUUID().toString().replace("-", "");
            this.userId = userId;
            this.createdAt = LocalDateTime.now();
            this.status = "RUNNING";
        }
    }

    /** 提交异步查询；SQL 先做只读/合法快速校验，失败立即报错。 */
    public Map<String, Object> submit(SqlExecuteRequest request) {
        if (request == null || request.getDataSourceId() == null) {
            throw new IllegalArgumentException("缺少 dataSourceId");
        }
        Long userId = SecurityUtils.getCurrentUserId();
        SqlGuard.validate(request.getSql(), Boolean.TRUE.equals(request.getAllowDml()));
        cleanupExpired();

        Job job = new Job(userId);
        jobs.put(job.id, job);
        // 捕获提交者身份：工作线程缺省无 SecurityContext，若不传递会导致
        // 数据源 ACL / RLS / 列级权限在工作线程中全部失效（按匿名处理）
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        executor.submit(() -> {
            org.springframework.security.core.context.SecurityContext context =
                SecurityContextHolder.createEmptyContext();
            if (authentication != null) {
                context.setAuthentication(authentication);
            }
            SecurityContextHolder.setContext(context);
            try {
                job.result = dataSourceService.query(request);
                job.status = "DONE";
            } catch (Exception e) {
                job.error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                job.status = "ERROR";
                log.debug("异步查询失败 jobId={} : {}", job.id, job.error);
            } finally {
                SecurityContextHolder.clearContext();
            }
        });
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jobId", job.id);
        out.put("status", job.status);
        return out;
    }

    /** 查询任务快照；仅任务所有者或管理员可见。 */
    public Map<String, Object> get(String jobId) {
        Job job = jobs.get(jobId);
        if (job == null) {
            throw new IllegalArgumentException("异步查询任务不存在：" + jobId);
        }
        if (!canAccess(job)) {
            throw new SecurityException("无权查看该异步查询任务");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jobId", job.id);
        out.put("status", job.status);
        out.put("createdAt", job.createdAt);
        if ("DONE".equals(job.status)) {
            out.put("result", job.result);
        } else if ("ERROR".equals(job.status)) {
            out.put("error", job.error);
        }
        return out;
    }

    private boolean canAccess(Job job) {
        Long userId;
        try {
            userId = SecurityUtils.getCurrentUserId();
        } catch (Exception e) {
            return false;
        }
        if (job.userId != null && job.userId.equals(userId)) {
            return true;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        return authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    /** 清理超过 TTL 的已完成任务（每次提交时顺带执行）。 */
    private void cleanupExpired() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(JOB_TTL_MINUTES);
        Iterator<Map.Entry<String, Job>> iterator = jobs.entrySet().iterator();
        while (iterator.hasNext()) {
            Job job = iterator.next().getValue();
            if (job.createdAt.isBefore(threshold) && !"RUNNING".equals(job.status)) {
                iterator.remove();
            }
        }
    }
}
