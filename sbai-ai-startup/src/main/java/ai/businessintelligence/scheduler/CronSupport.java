package ai.businessintelligence.scheduler;

import java.time.LocalDateTime;
import java.time.YearMonth;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.util.StringUtils;

/** 轻量 Cron 工具：基于 Spring CronExpression，避免引入复杂 JobStore。 */
public final class CronSupport {

    private CronSupport() {}

    public static boolean isValid(String cron) {
        if (!StringUtils.hasText(cron)) {
            return false;
        }
        try {
            CronExpression.parse(cron.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断在 lastRun 之后、now 之前是否应再次执行。
     * 规则：取 lastRun 到 now 之间是否存在至少一个 cron 触发点；
     * 若 lastRun 为空则视为立即到期（首次调度）。
     */
    public static boolean isDue(String cron, LocalDateTime lastRun, LocalDateTime now) {
        if (!isValid(cron)) {
            return false;
        }
        CronExpression expression = CronExpression.parse(cron.trim());
        if (lastRun == null) {
            return true;
        }
        return expression.next(lastRun) != null && !expression.next(lastRun).isAfter(now);
    }

    public static String describe(String cron) {
        if (!isValid(cron)) {
            return "未配置/非法 Cron";
        }
        CronExpression expression = CronExpression.parse(cron.trim());
        var next = expression.next(LocalDateTime.now());
        return "下次执行：" + (next == null ? "-" : next.toString());
    }

    /** 防御：拒绝明显非法输入并便于测试。 */
    public static void assertValid(String cron, String message) {
        if (!isValid(cron)) {
            throw new IllegalArgumentException(message + "：" + cron);
        }
    }

    public static boolean sameMinute(LocalDateTime a, LocalDateTime b) {
        if (a == null || b == null) {
            return false;
        }
        return a.withSecond(0).withNano(0).equals(b.withSecond(0).withNano(0));
    }

    public static boolean isSameMonthDay(LocalDateTime a, LocalDateTime b) {
        if (a == null || b == null) {
            return false;
        }
        return YearMonth.from(a).equals(YearMonth.from(b)) && a.getDayOfMonth() == b.getDayOfMonth();
    }
}
