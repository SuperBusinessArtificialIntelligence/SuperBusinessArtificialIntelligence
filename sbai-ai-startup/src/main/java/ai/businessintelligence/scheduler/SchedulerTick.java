package ai.businessintelligence.scheduler;

import ai.businessintelligence.etl.dto.EtlRunRequest;
import ai.businessintelligence.etl.entity.EtlPipeline;
import ai.businessintelligence.etl.service.EtlService;
import ai.businessintelligence.governance.entity.QualityRule;
import ai.businessintelligence.governance.service.QualityService;
import ai.businessintelligence.metric.entity.MetricAlertRule;
import ai.businessintelligence.metric.service.MetricAlertService;
import ai.businessintelligence.notification.entity.NotificationRecord;
import ai.businessintelligence.notification.service.NotificationService;
import ai.businessintelligence.report.entity.ReportDefinition;
import ai.businessintelligence.report.service.ReportService;
import ai.businessintelligence.report.service.ReportSubscriptionService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 统一调度器：每分钟扫描带 schedule_cron 的 ETL 管道 / 报表 / 质量规则并执行。
 * 多节点部署通过 {@link ScheduleLeaseService} 租约防重复执行（Redis 优先、DB 兜底、fail-closed）。
 */
@Component
public class SchedulerTick {

    private static final Logger log = LoggerFactory.getLogger(SchedulerTick.class);

    private final ObjectProvider<EtlService> etlService;
    private final ObjectProvider<ReportService> reportService;
    private final ObjectProvider<QualityService> qualityService;
    private final ObjectProvider<NotificationService> notificationService;
    private final ObjectProvider<ReportSubscriptionService> subscriptionServices;
    private final ObjectProvider<MetricAlertService> metricAlertService;
    private final ObjectProvider<ai.businessintelligence.visual.service.ChartCacheWarmService> cacheWarmService;
    private final ScheduleLeaseService leaseService;

    public SchedulerTick(ObjectProvider<EtlService> etlService,
                         ObjectProvider<ReportService> reportService,
                         ObjectProvider<QualityService> qualityService,
                         ObjectProvider<NotificationService> notificationService,
                         ObjectProvider<ReportSubscriptionService> subscriptionServices,
                         ObjectProvider<MetricAlertService> metricAlertService,
                         ObjectProvider<ai.businessintelligence.visual.service.ChartCacheWarmService> cacheWarmService,
                         ScheduleLeaseService leaseService) {
        this.etlService = etlService;
        this.reportService = reportService;
        this.qualityService = qualityService;
        this.notificationService = notificationService;
        this.subscriptionServices = subscriptionServices;
        this.metricAlertService = metricAlertService;
        this.cacheWarmService = cacheWarmService;
        this.leaseService = leaseService;
    }

    /**
     * 多节点防重复执行：先抢 {@link ScheduleLeaseService#TICK_LEASE} 租约，
     * 抢不到的节点直接跳过本轮（任务有 lastRunAt 判重，本轮漏跑下轮仍会补上）。
     */
    @Scheduled(fixedDelayString = "60000", initialDelayString = "15000")
    public void tick() {
        if (!leaseService.tryAcquire(ScheduleLeaseService.TICK_LEASE)) {
            return;
        }
        try {
            LocalDateTime now = LocalDateTime.now();
            tickEtl(now);
            tickReports(now);
            tickQuality(now);
            tickAlerts(now);
        } finally {
            leaseService.release(ScheduleLeaseService.TICK_LEASE);
        }
    }

    /** 看板图表缓存预热：默认每天 04:00（query.cache.warm-cron，缓存未开启时自动跳过）。多节点下仅持租约的节点执行。 */
    @Scheduled(cron = "${query.cache.warm-cron:0 0 4 * * *}")
    public void tickCacheWarm() {
        if (!leaseService.tryAcquire(ScheduleLeaseService.CACHE_WARM_LEASE)) {
            return;
        }
        try {
            ai.businessintelligence.visual.service.ChartCacheWarmService service = cacheWarmService.getIfAvailable();
            if (service == null) {
                return;
            }
            try {
                service.warmAll();
            } catch (Exception e) {
                log.warn("缓存预热失败: {}", e.getMessage());
            }
        } finally {
            leaseService.release(ScheduleLeaseService.CACHE_WARM_LEASE);
        }
    }

    void tickEtl(LocalDateTime now) {
        EtlService service = etlService.getIfAvailable();
        if (service == null) {
            return;
        }
        try {
            List<EtlPipeline> pipelines = service.list();
            for (EtlPipeline pipeline : pipelines) {
                try {
                    if (!CronSupport.isDue(pipeline.getScheduleCron(), pipeline.getLastRunAt(), now)) {
                        continue;
                    }
                    log.info("ETL 调度触发 pipeline id={} cron={}", pipeline.getId(), pipeline.getScheduleCron());
                    EtlRunRequest request = new EtlRunRequest();
                    service.run(pipeline.getId(), request);
                    service.markScheduledRun(pipeline.getId(), now);
                } catch (Exception e) {
                    log.warn("ETL 调度执行失败 id={} : {}", pipeline.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("ETL 调度扫描失败: {}", e.getMessage());
        }
    }

    void tickReports(LocalDateTime now) {
        ReportService service = reportService.getIfAvailable();
        NotificationService notifications = notificationService.getIfAvailable();
        if (service == null) {
            return;
        }
        try {
            List<ReportDefinition> reports = service.list();
            for (ReportDefinition report : reports) {
                try {
                    if (!Boolean.TRUE.equals(report.getScheduleEnabled())
                        && report.getScheduleCron() == null) {
                        continue;
                    }
                    if (report.getScheduleEnabled() != null && !Boolean.TRUE.equals(report.getScheduleEnabled())) {
                        continue;
                    }
                    if (!CronSupport.isDue(report.getScheduleCron(), report.getLastRunAt(), now)) {
                        continue;
                    }
                    log.info("报表调度生成 id={} cron={}", report.getId(), report.getScheduleCron());
                    Map<String, Object> generated = service.generateReport(report.getId());
                    service.markScheduledRun(report.getId(), now);
                    // 附件：挂接看板 → 截图 PDF（sidecar 失败降级 xlsx 数据）；SQL/表模式 → xlsx 数据附件；演示类型不带附件
                    Map<String, Object> attachment = null;
                    try {
                        attachment = service.generateAttachment(report.getId());
                    } catch (Exception ex) {
                        log.warn("报表附件生成失败 id={} : {}", report.getId(), ex.getMessage());
                    }
                    String title = "定时报表已生成：" + report.getName();
                    String content = "生成时间 " + now
                        + "，rowCount=" + generated.getOrDefault("rowCount", "-")
                        + (generated.containsKey("error") ? "，错误：" + generated.get("error") : "")
                        + (attachment != null ? "，附件：" + attachment.get("filename") + "（EMAIL 渠道随邮件发送；IM/站内请到报表中心下载）" : "");
                    if (notifications != null) {
                        NotificationRecord record = new NotificationRecord();
                        record.setUserId(report.getCreatedByUserId() == null ? 1L : report.getCreatedByUserId());
                        record.setType("REPORT");
                        record.setTitle(title);
                        record.setContent(content);
                        record.setChannel("IN_APP");
                        record.setStatus(1);
                        notifications.sendNotification(record);
                    }
                    try {
                        ReportSubscriptionService subs = subscriptionServices.getIfAvailable();
                        if (subs != null) {
                            int n = attachment != null
                                ? subs.notifySubscribersWithAttachment(report.getId(), title, content,
                                    String.valueOf(attachment.get("filename")), (byte[]) attachment.get("bytes"))
                                : subs.notifySubscribers(report.getId(), title, content);
                            log.info("报表订阅通知已推送 count={} attachment={}", n, attachment != null ? attachment.get("filename") : "-");
                        }
                    } catch (Exception ex) {
                        log.warn("报表订阅通知失败 id={} : {}", report.getId(), ex.getMessage());
                    }
                } catch (Exception e) {
                    log.warn("报表调度失败 id={} : {}", report.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("报表调度扫描失败: {}", e.getMessage());
        }
    }

    void tickQuality(LocalDateTime now) {
        QualityService service = qualityService.getIfAvailable();
        NotificationService notifications = notificationService.getIfAvailable();
        if (service == null) {
            return;
        }
        try {
            List<QualityRule> rules = service.listRules();
            for (QualityRule rule : rules) {
                try {
                    if (rule.getScheduleCron() == null || rule.getScheduleCron().isBlank()) {
                        continue;
                    }
                    if (!CronSupport.isDue(rule.getScheduleCron(), rule.getLastRunAt(), now)) {
                        continue;
                    }
                    log.info("质量规则调度执行 id={} cron={}", rule.getId(), rule.getScheduleCron());
                    Object result = service.executeRule(rule.getId());
                    service.markScheduledRun(rule.getId(), now);
                    if (notifications != null && rule.getNotifyOnFail() != null && rule.getNotifyOnFail() == 1) {
                        NotificationRecord record = new NotificationRecord();
                        record.setUserId(1L);
                        record.setType("ALERT");
                        record.setTitle("质量规则已执行：" + rule.getName());
                        record.setContent(String.valueOf(result));
                        record.setChannel("IN_APP");
                        record.setStatus(1);
                        notifications.sendNotification(record);
                    }
                } catch (Exception e) {
                    log.warn("质量规则调度失败 id={} : {}", rule.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("质量调度扫描失败: {}", e.getMessage());
        }
    }

    /** 指标阈值告警：cron 到期的规则逐一评估（越界→日志+通知，静默窗口防轰炸）。 */
    void tickAlerts(LocalDateTime now) {
        MetricAlertService service = metricAlertService.getIfAvailable();
        if (service == null) {
            return;
        }
        try {
            List<MetricAlertRule> rules = service.list();
            for (MetricAlertRule rule : rules) {
                try {
                    if (rule.getEnabled() == null || rule.getEnabled() != 1) {
                        continue;
                    }
                    if (rule.getScheduleCron() == null || rule.getScheduleCron().isBlank()) {
                        continue;
                    }
                    if (!CronSupport.isDue(rule.getScheduleCron(), rule.getLastRunAt(), now)) {
                        continue;
                    }
                    log.info("指标告警评估 id={} cron={}", rule.getId(), rule.getScheduleCron());
                    Map<String, Object> result = service.evaluate(rule, now);
                    if (result.containsKey("error")) {
                        log.warn("指标告警评估失败 id={} : {}", rule.getId(), result.get("error"));
                    } else if (Boolean.TRUE.equals(result.get("breach"))) {
                        log.warn("指标告警触发 id={} value={} {} threshold={} quiet={}",
                            rule.getId(), result.get("value"), rule.getOperator(), result.get("threshold"), result.get("quiet"));
                    }
                } catch (Exception e) {
                    log.warn("指标告警调度失败 id={} : {}", rule.getId(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("指标告警调度扫描失败: {}", e.getMessage());
        }
    }
}
