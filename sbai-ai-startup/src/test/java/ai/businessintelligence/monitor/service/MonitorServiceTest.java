package ai.businessintelligence.monitor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.monitor.dao.AuditLogDao;
import ai.businessintelligence.monitor.entity.AuditLog;
import ai.businessintelligence.monitor.entity.ClusterNode;
import ai.businessintelligence.monitor.entity.SystemHealth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MonitorServiceTest {

    private final MonitorService monitorService = new MonitorService();

    @Mock private AuditLogDao auditLogDao;
    @InjectMocks private AuditService auditService;

    @Test
    @DisplayName("健康检查返回 UP 状态与时间戳")
    void healthReportsUp() {
        SystemHealth health = monitorService.getHealth();
        assertThat(health.getStatus()).isEqualTo("UP");
        assertThat(health.getTimestamp()).isNotNull();
    }

    @Test
    @DisplayName("统计与集群节点为安全默认值（非 null）")
    void statsAndClusterSafeDefaults() {
        Map<String, Object> stats = monitorService.getStats();
        assertThat(stats).isNotNull();
        List<ClusterNode> cluster = monitorService.getCluster();
        assertThat(cluster).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("审计日志默认分页为第一页 100 条")
    void auditDefaultsToFirstPage() {
        ReflectionTestUtils.setField(auditService, "auditLogDao", auditLogDao);
        when(auditLogDao.findPage(0, 100)).thenReturn(List.of());

        assertThat(auditService.list()).isEmpty();
        verify(auditLogDao).findPage(0, 100);
    }

    @Test
    @DisplayName("审计分页：第 2 页 20 条 → offset 20")
    void auditPaginationComputesOffset() {
        ReflectionTestUtils.setField(auditService, "auditLogDao", auditLogDao);
        AuditLog log = new AuditLog();
        log.setAction("login");
        when(auditLogDao.findPage(20, 20)).thenReturn(List.of(log));

        assertThat(auditService.list(2, 20)).containsExactly(log);
        verify(auditLogDao).findPage(20, 20);
    }

    @Test
    @DisplayName("审计统计与写入透传 DAO")
    void auditStatsAndInsertDelegate() {
        ReflectionTestUtils.setField(auditService, "auditLogDao", auditLogDao);
        when(auditLogDao.countAll()).thenReturn(42);
        AuditLog log = new AuditLog();
        log.setUsername("admin");

        assertThat(auditService.getStats()).isEqualTo(42);
        auditService.insert(log);
        verify(auditLogDao).insert(eq(log));
    }
}
