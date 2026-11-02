package ai.businessintelligence.scheduler;

import ai.businessintelligence.etl.dto.EtlRunRequest;
import ai.businessintelligence.etl.entity.EtlPipeline;
import ai.businessintelligence.etl.service.EtlService;
import ai.businessintelligence.governance.entity.QualityRule;
import ai.businessintelligence.governance.service.QualityService;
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
 * 单机内存调度，满足当前交付形态；多节点部署时需加分布式锁（后续企业版）。
 */
@Component
public class SchedulerTick {

    private static final Logger log = LoggerFactory.getLogger(SchedulerTick.class);

    private final ObjectProvider<EtlService> etlService;
    private final ObjectProvider<ReportService> reportService;
    private final ObjectProvider<QualityService> qualityService;
    private final ObjectProvider<NotificationService> notificationService;
    private final ObjectProvider<ReportSubscriptionService> subscriptionServices;

    public SchedulerTick(ObjectProvider<EtlService> etlService,
                         ObjectProvider<ReportService> reportService,
                         ObjectProvider<QualityService> qualityService,
                         ObjectProvider<NotificationService> notificationService,
                         ObjectProvider<ReportSubscriptionService> subscriptionServices) {
        this.etlService = etlService;
        this.reportService = reportService;
        this.qualityService = qualityService;
        this.notificationService = notificationService;
        this.subscriptionServices = subscriptionServices;
    }

    @Scheduled(fixedDelayString = "60000", initialDelayString = "15000")
    public void tick() {
        LocalDateTime now = LocalDateTime.now();
        tickEtl(now);
        tickReports(now);
        tickQuality(now);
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
                    String title = "定时报表已生成：" + report.getName();
                    String content = "生成时间 " + now
                        + "，rowCount=" + generated.getOrDefault("rowCount", "-")
                        + (generated.containsKey("error") ? "，错误：" + generated.get("error") : "");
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
                            int n = subs.notifySubscribers(report.getId(), title, content);
                            log.info("报表订阅通知已推送 count={}", n);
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
}
