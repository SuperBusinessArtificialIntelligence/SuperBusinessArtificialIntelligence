package ai.businessintelligence.common.sql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SqlTemplateTest {

    private Map<String, Object> vars() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("today", "2026-12-11");
        vars.put("yesterday", "2026-12-10");
        vars.put("current_user_id", 7);
        vars.put("current_username", "analyst");
        vars.put("current_roles", "ROLE_ANALYST");
        return vars;
    }

    @Test
    @DisplayName("白名单变量渲染为带引号字面量/数值")
    void rendersWhitelistedVariables() {
        String sql = SqlTemplate.render(
            "SELECT * FROM sales WHERE dt = '{{ yesterday }}' AND owner_id = {{ current_user_id }} AND owner = '{{ current_username }}'",
            vars());

        assertThat(sql).isEqualTo(
            "SELECT * FROM sales WHERE dt = '2026-12-10' AND owner_id = 7 AND owner = 'analyst'");
    }

    @Test
    @DisplayName("未知变量被拒绝（保存/渲染双重防线）")
    void rejectsUnknownVariable() {
        assertThatThrownBy(() -> SqlTemplate.render("SELECT {{ user_input }}", vars()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法模板变量");

        assertThatThrownBy(() -> SqlTemplate.validate("SELECT {{ evil }}"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("拒绝 {% %} 控制块")
    void rejectsControlBlocks() {
        assertThatThrownBy(() -> SqlTemplate.render("SELECT {% if x %}1{% endif %}", vars()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("不支持 {% %}");
    }

    @Test
    @DisplayName("变量值中的单引号被转义，无法逃逸字面量（注入防线）")
    void escapesQuotesInValues() {
        Map<String, Object> vars = vars();
        vars.put("current_username", "rob'; DROP TABLE sales;--");

        String sql = SqlTemplate.render("SELECT * FROM t WHERE owner = '{{ current_username }}'", vars);

        assertThat(sql).isEqualTo("SELECT * FROM t WHERE owner = 'rob''; DROP TABLE sales;--'");
    }

    @Test
    @DisplayName("缺取值的白名单变量报错；无模板原样返回")
    void handlesMissingValuesAndPlainSql() {
        assertThatThrownBy(() -> SqlTemplate.render("SELECT {{ today }}", new HashMap<>()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("缺少取值");

        assertThat(SqlTemplate.render("SELECT 1", vars())).isEqualTo("SELECT 1");
        assertThat(SqlTemplate.render(null, vars())).isNull();
    }

    @Test
    @DisplayName("currentUserContext 提供全部白名单键（未认证退化 anonymous）")
    void currentUserContextFilled() {
        Map<String, Object> context = SqlTemplate.currentUserContext(null);

        SqlTemplate.VARIABLES.forEach(name -> assertThat(context).containsKey(name));
        assertThat(context.get("current_username")).isEqualTo("anonymous");
        assertThat(String.valueOf(context.get("today"))).matches("\\d{4}-\\d{2}-\\d{2}");
    }
}
