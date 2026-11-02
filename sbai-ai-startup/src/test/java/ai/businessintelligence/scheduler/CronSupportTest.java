package ai.businessintelligence.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CronSupportTest {

    @Test
    @DisplayName("合法 Cron 校验通过，非法抛错")
    void validatesCron() {
        assertThat(CronSupport.isValid("0 0 2 * * ?")).isTrue();
        assertThat(CronSupport.isValid("0 */5 * * * ?")).isTrue();
        assertThat(CronSupport.isValid("not-a-cron")).isFalse();
        assertThat(CronSupport.isValid("")).isFalse();
        assertThat(CronSupport.isValid(null)).isFalse();
        assertThatThrownBy(() -> CronSupport.assertValid("bad", "测试"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("无 lastRun 视为立即到期")
    void dueWhenNoLastRun() {
        assertThat(CronSupport.isDue("0 0 2 * * ?", null, LocalDateTime.now())).isTrue();
    }

    @Test
    @DisplayName("刚执行过且 cron 未到点则不到期")
    void notDueImmediatelyAfterRun() {
        LocalDateTime now = LocalDateTime.of(2026, 10, 18, 2, 0, 1);
        // 每天 2 点执行，lastRun 刚好是 2:00:00
        assertThat(CronSupport.isDue("0 0 2 * * ?", now.withSecond(0).withNano(0), now.plusSeconds(30))).isFalse();
    }

    @Test
    @DisplayName("跨过触发点后到期")
    void dueAfterNextFire() {
        LocalDateTime lastRun = LocalDateTime.of(2026, 10, 18, 1, 0, 0);
        LocalDateTime now = LocalDateTime.of(2026, 10, 18, 3, 0, 0);
        assertThat(CronSupport.isDue("0 0 2 * * ?", lastRun, now)).isTrue();
    }
}
