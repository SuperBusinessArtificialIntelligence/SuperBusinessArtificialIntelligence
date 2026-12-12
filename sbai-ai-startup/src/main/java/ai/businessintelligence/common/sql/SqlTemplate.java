package ai.businessintelligence.common.sql;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 零依赖的 SQL 模板渲染（Jinja 风格 {@code {{ 变量 }}}，对齐 Superset Jinja 模板的安全子集）：
 *
 * <ul>
 *   <li><b>白名单变量</b>：仅允许 {@link #VARIABLES} 中列出的名称，未知变量直接拒绝；</li>
 *   <li><b>值转义</b>：数值原样输出，其余一律作为带引号字符串字面量并转义单引号，
 *       变量值无法逃逸出字面量，杜绝注入；</li>
 *   <li><b>拒绝控制块</b>：{@code {% %}} 一律抛错，模板不可执行逻辑。</li>
 * </ul>
 *
 * <p>内置变量（渲染时全部提供）：
 * {@code today / yesterday / week_start / month_start / current_user_id / current_username / current_roles}。
 */
public final class SqlTemplate {

    private static final Pattern EXPRESSION = Pattern.compile("(['\"]?)\\{\\{\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*}}\\1");

    public static final Set<String> VARIABLES = Set.of(
        "today", "yesterday", "week_start", "month_start",
        "current_user_id", "current_username", "current_roles");

    private SqlTemplate() {}

    /**
     * 当前用户的模板上下文（日期类为本地日期 yyyy-MM-dd；用户类取自 Spring Security 上下文）。
     * @param currentUsername 当前用户名（可为 null → "anonymous"）
     */
    public static Map<String, Object> currentUserContext(String currentUsername) {
        LocalDate today = LocalDate.now();
        Map<String, Object> vars = new HashMap<>();
        vars.put("today", today.toString());
        vars.put("yesterday", today.minusDays(1).toString());
        vars.put("week_start", today.with(DayOfWeek.MONDAY).toString());
        vars.put("month_start", today.withDayOfMonth(1).toString());
        Long userId = null;
        Set<String> roles = Set.of();
        try {
            var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof Long id) {
                userId = id;
            }
            if (authentication != null && authentication.getAuthorities() != null) {
                Set<String> collected = new java.util.LinkedHashSet<>();
                authentication.getAuthorities().forEach(a -> collected.add(a.getAuthority()));
                roles = collected;
            }
        } catch (Exception ignored) {
            // 未认证按匿名处理
        }
        vars.put("current_user_id", userId);
        vars.put("current_username", currentUsername == null || currentUsername.isBlank() ? "anonymous" : currentUsername);
        vars.put("current_roles", String.join(",", roles));
        return vars;
    }

    /** 渲染模板；未知变量/控制块/取值缺失一律抛 {@link IllegalArgumentException}。 */
    public static String render(String template, Map<String, Object> vars) {
        if (template == null) {
            return null;
        }
        if (template.contains("{%")) {
            throw new IllegalArgumentException("SQL 模板不支持 {% %} 控制块，仅支持 {{ 变量 }}");
        }
        Matcher matcher = EXPRESSION.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(2);
            if (!VARIABLES.contains(name)) {
                throw new IllegalArgumentException("非法模板变量：" + name + "（白名单：" + VARIABLES + "）");
            }
            Object value = vars.get(name);
            if (value == null) {
                throw new IllegalArgumentException("模板变量缺少取值：" + name);
            }
            // 模板自带引号（'{{ x }}'）时整段匹配含引号，替换为完整字面量即可还原；
            // 裸表达式（{{ x }}）则自动补引号——值永远作为字面量输出，无法逃逸注入
            matcher.appendReplacement(out, Matcher.quoteReplacement(toSqlLiteral(value)));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    /** 模板静态检查：变量是否都在白名单内（保存时校验用）。 */
    public static void validate(String template) {
        if (template == null) {
            return;
        }
        if (template.contains("{%")) {
            throw new IllegalArgumentException("SQL 模板不支持 {% %} 控制块，仅支持 {{ 变量 }}");
        }
        Matcher matcher = EXPRESSION.matcher(template);
        while (matcher.find()) {
            String name = matcher.group(2);
            if (!VARIABLES.contains(name)) {
                throw new IllegalArgumentException("非法模板变量：" + name);
            }
        }
    }

    /** 数值原样；其余按带引号字符串字面量输出并转义单引号。 */
    static String toSqlLiteral(Object value) {
        if (value instanceof Number number) {
            return number.toString();
        }
        String text = String.valueOf(value);
        if (text.matches("-?\\d+(\\.\\d+)?")) {
            return text;
        }
        return "'" + text.replace("'", "''") + "'";
    }

    /** 已带引号的字面量去壳（模板自身引号场景）。 */
    static String unquote(String literal) {
        if (literal.length() >= 2 && literal.startsWith("'") && literal.endsWith("'")) {
            return literal.substring(1, literal.length() - 1);
        }
        return literal;
    }
}
