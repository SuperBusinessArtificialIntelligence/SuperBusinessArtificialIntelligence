package ai.businessintelligence.governance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.governance.dao.RowLevelRuleDao;
import ai.businessintelligence.governance.entity.RowLevelRule;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class RowLevelSecurityServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:rlstest;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=FALSE";

    private final RowLevelRuleDao dao = new RowLevelRuleDao();
    private RowLevelSecurityService service;
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(JDBC_URL, "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS t_row_level_rule ("
            + "id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(128), data_source_id BIGINT, "
            + "table_name VARCHAR(128), role_code VARCHAR(64), user_id BIGINT, "
            + "filter_expression CLOB, enabled TINYINT DEFAULT 1, description VARCHAR(256), "
            + "created_by VARCHAR(64), created_at DATETIME, updated_at DATETIME, deleted TINYINT DEFAULT 0)");
        jdbcTemplate.update("DELETE FROM t_row_level_rule");
        ReflectionTestUtils.setField(dao, "jdbcTemplate", jdbcTemplate);

        service = new RowLevelSecurityService();
        ReflectionTestUtils.setField(service, "rowLevelRuleDao", dao);
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    private void login(Long userId, String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            userId, "n/a", List.of(new SimpleGrantedAuthority(role))));
    }

    @Test
    @DisplayName("按角色匹配规则并归一化表达式")
    void returnsConditionsForMatchingRole() {
        login(2L, "ROLE_ANALYST");
        RowLevelRule rule = new RowLevelRule();
        rule.setName("北区数据");
        rule.setDataSourceId(1L);
        rule.setTableName("sales");
        rule.setRoleCode("ROLE_ANALYST");
        rule.setFilterExpression("region = 'North' AND revenue >= 100");
        service.create(rule);

        List<String> conditions = service.conditionsFor(1L, "sales");
        assertThat(conditions).containsExactly("region = 'North' AND revenue >= 100");
    }

    @Test
    @DisplayName("角色不匹配与表不匹配均不注入")
    void skipsUnmatchedRules() {
        login(2L, "ROLE_ANALYST");
        RowLevelRule rule = new RowLevelRule();
        rule.setDataSourceId(1L);
        rule.setTableName("orders");
        rule.setRoleCode("ROLE_VIEWER");
        rule.setFilterExpression("status = 'open'");
        service.create(rule);

        assertThat(service.conditionsFor(1L, "orders")).isEmpty();
        assertThat(service.conditionsFor(1L, "sales")).isEmpty();
    }

    @Test
    @DisplayName("基础过滤器（不限角色/用户）对未认证用户也生效")
    void appliesBaseFilterWithoutAuth() {
        SecurityContextHolder.clearContext();
        RowLevelRule rule = new RowLevelRule();
        rule.setDataSourceId(1L);
        rule.setTableName("sales");
        rule.setFilterExpression("is_public = 1");
        service.create(rule);

        assertThat(service.conditionsFor(1L, "sales")).containsExactly("is_public = 1");
    }

    @Test
    @DisplayName("管理员豁免行级过滤")
    void adminIsExempt() {
        login(1L, "ROLE_ADMIN");
        RowLevelRule rule = new RowLevelRule();
        rule.setDataSourceId(1L);
        rule.setTableName("sales");
        rule.setFilterExpression("region = 'North'");
        service.create(rule);

        assertThat(service.conditionsFor(1L, "sales")).isEmpty();
    }

    @Test
    @DisplayName("非法表达式（注入尝试）在保存时被拒绝")
    void rejectsUnsafeExpression() {
        login(2L, "ROLE_ADMIN");
        RowLevelRule rule = new RowLevelRule();
        rule.setDataSourceId(1L);
        rule.setTableName("sales");
        rule.setFilterExpression("1=1; DROP TABLE t_row_level_rule");
        assertThatThrownBy(() -> service.create(rule))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法过滤条件");
    }
}
