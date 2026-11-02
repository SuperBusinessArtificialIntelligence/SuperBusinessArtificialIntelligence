package ai.businessintelligence.governance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.governance.entity.QualityRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class QualitySqlBuilderTest {

    private final QualityService service = new QualityService();

    @Test
    @DisplayName("customSql 优先")
    void customSqlPreferred() {
        QualityRule rule = new QualityRule();
        rule.setCustomSql("SELECT COUNT(*) FROM t WHERE x IS NULL");
        assertThat(service.buildCheckSql(rule, "not_null")).isEqualTo("SELECT COUNT(*) FROM t WHERE x IS NULL");
    }

    @Test
    @DisplayName("not_null 生成问题行计数 SQL")
    void notNullSql() {
        QualityRule rule = new QualityRule();
        rule.setRuleType("not_null");
        rule.setTargetTable("sales");
        rule.setTargetColumn("amount");
        assertThat(service.buildCheckSql(rule, "not_null"))
            .contains("FROM sales").contains("amount IS NULL");
    }

    @Test
    @DisplayName("非法标识符拒绝防注入")
    void rejectsInjection() {
        QualityRule rule = new QualityRule();
        rule.setRuleType("not_null");
        rule.setTargetTable("sales; DROP TABLE t");
        rule.setTargetColumn("amount");
        assertThatThrownBy(() -> service.buildCheckSql(rule, "not_null"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("range 使用 min/max")
    void rangeSql() {
        QualityRule rule = new QualityRule();
        rule.setRuleType("range");
        rule.setTargetTable("orders");
        rule.setTargetColumn("qty");
        rule.setMinValue("1");
        rule.setMaxValue("100");
        String sql = service.buildCheckSql(rule, "range");
        assertThat(sql).contains("qty < 1").contains("qty > 100");
    }
}
