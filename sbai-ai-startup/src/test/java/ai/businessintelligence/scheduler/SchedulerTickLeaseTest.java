package ai.businessintelligence.scheduler;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.etl.service.EtlService;
import ai.businessintelligence.governance.service.QualityService;
import ai.businessintelligence.metric.service.MetricAlertService;
import ai.businessintelligence.notification.service.NotificationService;
import ai.businessintelligence.notification.entity.NotificationRecord;
import ai.businessintelligence.report.service.ReportService;
import ai.businessintelligence.report.service.ReportSubscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

/**
 * SchedulerTick 与调度租约的接线回归：抢不到租约的节点必须完全跳过本轮扫描
 * （连 getIfAvailable 都不触发），抢到的节点执行后必须释放租约。
 */
@ExtendWith(MockitoExtension.class)
class SchedulerTickLeaseTest {

    @Mock private ObjectProvider<EtlService> etlService;
    @Mock private ObjectProvider<ReportService> reportService;
    @Mock private ObjectProvider<QualityService> qualityService;
    @Mock private ObjectProvider<NotificationService> notificationService;
    @Mock private ObjectProvider<ReportSubscriptionService> subscriptionServices;
    @Mock private ObjectProvider<MetricAlertService> metricAlertService;
    @Mock private ObjectProvider<ai.businessintelligence.visual.service.ChartCacheWarmService> cacheWarmService;
    @Mock private ScheduleLeaseService leaseService;

    private SchedulerTick schedulerTick;

    @BeforeEach
    void setUp() {
        schedulerTick = new SchedulerTick(etlService, reportService, qualityService,
            notificationService, subscriptionServices, metricAlertService, cacheWarmService, leaseService);
    }

    @Test
    @DisplayName("未抢到租约：本轮完全跳过，不扫描任何任务")
    void tickSkippedWithoutLease() {
        when(leaseService.tryAcquire(ScheduleLeaseService.TICK_LEASE)).thenReturn(false);

        schedulerTick.tick();

        verify(etlService, never()).getIfAvailable();
        verify(reportService, never()).getIfAvailable();
        verify(leaseService, never()).release(ScheduleLeaseService.TICK_LEASE);
    }

    @Test
    @DisplayName("抢到租约：执行扫描并释放租约")
    void tickRunsAndReleasesLease() {
        when(leaseService.tryAcquire(ScheduleLeaseService.TICK_LEASE)).thenReturn(true);
        when(etlService.getIfAvailable()).thenReturn(null);
        when(reportService.getIfAvailable()).thenReturn(null);
        when(qualityService.getIfAvailable()).thenReturn(null);
        when(metricAlertService.getIfAvailable()).thenReturn(null);

        schedulerTick.tick();

        verify(etlService).getIfAvailable();
        verify(leaseService).release(ScheduleLeaseService.TICK_LEASE);
    }

    @Test
    @DisplayName("缓存预热：未抢到租约则不预热；抢到则预热并释放")
    void cacheWarmRespectsLease() {
        when(leaseService.tryAcquire(ScheduleLeaseService.CACHE_WARM_LEASE)).thenReturn(false);

        schedulerTick.tickCacheWarm();

        verify(cacheWarmService, never()).getIfAvailable();

        when(leaseService.tryAcquire(ScheduleLeaseService.CACHE_WARM_LEASE)).thenReturn(true);
        when(cacheWarmService.getIfAvailable()).thenReturn(null);

        schedulerTick.tickCacheWarm();

        verify(cacheWarmService).getIfAvailable();
        verify(leaseService).release(ScheduleLeaseService.CACHE_WARM_LEASE);
    }
}
