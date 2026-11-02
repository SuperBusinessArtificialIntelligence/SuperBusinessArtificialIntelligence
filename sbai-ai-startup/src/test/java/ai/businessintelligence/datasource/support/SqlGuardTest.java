package ai.businessintelligence.datasource.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SqlGuardTest {

    @Test
    @DisplayName("放行 SELECT/WITH/SHOW/DESCRIBE/EXPLAIN 查询")
    void allowsReadOnlyStatements() {
        SqlGuard.validate("SELECT 1", false);
        SqlGuard.validate("  with t as (select 1) select * from t", false);
        SqlGuard.validate("SHOW TABLES", false);
        SqlGuard.validate("DESCRIBE sales", false);
        SqlGuard.validate("EXPLAIN SELECT * FROM sales", false);
    }

    @Test
    @DisplayName("拒绝空 SQL 与超长 SQL")
    void rejectsBlankAndOversizedSql() {
        assertThatThrownBy(() -> SqlGuard.validate(null, false))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("SQL 不能为空");
        assertThatThrownBy(() -> SqlGuard.validate("   ", false))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SqlGuard.validate("SELECT '" + "x".repeat(SqlGuard.MAX_SQL_LENGTH) + "'", false))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("最大长度");
    }

    @Test
    @DisplayName("拒绝多语句（分号拼接注入）")
    void rejectsMultiStatement() {
        assertThatThrownBy(() -> SqlGuard.validate("SELECT 1; DROP TABLE sales", false))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("单条");
    }

    @Test
    @DisplayName("默认拒绝非查询开头语句")
    void rejectsWriteStatementsWhenReadOnly() {
        assertThatThrownBy(() -> SqlGuard.validate("DROP TABLE sales", false))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("SELECT");
        assertThatThrownBy(() -> SqlGuard.validate("INSERT INTO t VALUES (1)", false))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("allowDml=true 时允许写语句但仍限制单条")
    void allowsDmlWhenExplicitlyEnabled() {
        SqlGuard.validate("UPDATE sales SET revenue = 0", true);
        assertThatThrownBy(() -> SqlGuard.validate("UPDATE t SET a=1; DELETE FROM t", true))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("WITH 子句中禁止写操作关键字")
    void rejectsDmlInsideCte() {
        assertThatThrownBy(() -> SqlGuard.validate("WITH x AS (SELECT 1) DELETE FROM sales", false))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("CTE");
    }

    @Test
    @DisplayName("字符串字面量中的分号不视为多语句")
    void semicolonInsideLiteralIsIgnored() {
        SqlGuard.validate("SELECT 'a;b' AS c FROM t", false);
    }

    @Test
    @DisplayName("注释中的危险关键字不触发拦截")
    void commentsAreStripped() {
        SqlGuard.validate("SELECT 1 -- DROP TABLE sales\n", false);
        SqlGuard.validate("SELECT 1 /* insert */ ", false);
    }
}
