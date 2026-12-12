package ai.businessintelligence.common.sql;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 共享的 SQL 片段安全校验工具：标识符白名单、简单过滤条件、字面量与行数上限。
 * 供 OLAP 数据集与可视化图表等模块在拼接查询语句时复用，避免注入。
 */
public final class SqlTokens {

    public static final String IDENTIFIER = "[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*){0,2}";

    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile(IDENTIFIER);

    private static final Pattern FILTER_PATTERN = Pattern.compile(
        "(?i)^(" + IDENTIFIER + ")\\s+"
            + "(not\\s+like|not\\s+in|is\\s+not\\s+null|is\\s+null|like|in|<>|!=|>=|<=|=|>|<)\\s*(.*)$");

    private static final Pattern STRING_LITERAL = Pattern.compile("'(?:[^']|'')*'");

    private static final Pattern NUMBER_LITERAL = Pattern.compile("-?\\d+(?:\\.\\d+)?");

    private static final Pattern BOOL_LITERAL = Pattern.compile("(?i)(true|false|null)");

    private static final Pattern IN_LIST = Pattern.compile("\\(([^()]*)\\)");

    public static final int DEFAULT_LIMIT = 1000;
    public static final int MAX_LIMIT = 5000;

    private SqlTokens() {
    }

    public static boolean isIdentifier(String value) {
        return value != null && IDENTIFIER_PATTERN.matcher(value).matches();
    }

    public static String identifier(String raw, String field) {
        String value = raw == null ? "" : raw.trim();
        if (!IDENTIFIER_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException(field + "包含非法标识符：" + raw);
        }
        return value;
    }

    public static List<String> clean(List<String> values) {
        List<String> result = new ArrayList<>();
        if (values == null) {
            return result;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                result.add(value.trim());
            }
        }
        return result;
    }

    public static String filter(String raw) {
        String value = raw == null ? "" : raw.trim();
        Matcher matcher = FILTER_PATTERN.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("非法过滤条件：" + raw);
        }
        String column = matcher.group(1);
        String operator = matcher.group(2).replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        String rest = matcher.group(3) == null ? "" : matcher.group(3).trim();

        switch (operator) {
            case "IS NULL":
            case "IS NOT NULL":
                if (!rest.isEmpty()) {
                    throw new IllegalArgumentException("非法过滤条件：" + raw);
                }
                return column + " " + operator;
            case "IN":
            case "NOT IN": {
                Matcher list = IN_LIST.matcher(rest);
                if (!list.matches()) {
                    throw new IllegalArgumentException("非法 IN 列表：" + raw);
                }
                List<String> items = new ArrayList<>();
                for (String item : list.group(1).split(",")) {
                    if (!item.isBlank()) {
                        items.add(literal(item.trim(), raw));
                    }
                }
                if (items.isEmpty()) {
                    throw new IllegalArgumentException("IN 列表不能为空：" + raw);
                }
                return column + " " + operator + " (" + String.join(", ", items) + ")";
            }
            case "LIKE":
            case "NOT LIKE":
                if (!STRING_LITERAL.matcher(rest).matches()) {
                    throw new IllegalArgumentException("LIKE 仅支持字符串字面量：" + raw);
                }
                return column + " " + operator + " " + rest;
            default:
                return column + " " + operator + " " + literal(rest, raw);
        }
    }

    public static String literal(String token, String context) {
        if (STRING_LITERAL.matcher(token).matches() || NUMBER_LITERAL.matcher(token).matches()) {
            return token;
        }
        if (BOOL_LITERAL.matcher(token).matches()) {
            return token.toUpperCase(Locale.ROOT);
        }
        throw new IllegalArgumentException("非法字面量：" + context);
    }

    /**
     * 将结构化值渲染为 SQL 字面量：数字/布尔按类型输出，字符串统一加单引号并转义，null 输出 NULL。
     */
    public static String value(Object val) {
        if (val == null) {
            return "NULL";
        }
        if (val instanceof Number) {
            return val.toString();
        }
        if (val instanceof Boolean) {
            return ((Boolean) val) ? "TRUE" : "FALSE";
        }
        String text = String.valueOf(val);
        return "'" + text.replace("'", "''") + "'";
    }

    public static int resolveLimit(Integer requested) {
        if (requested == null || requested <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(requested, MAX_LIMIT);
    }

    private static final Pattern EXPRESSION_FORBIDDEN = Pattern.compile("(?i)(;|--|/\\*|\\*/|\\bunion\\b|\\binsert\\b|\\bupdate\\b|\\bdelete\\b|\\bdrop\\b|\\bcreate\\b|\\balter\\b|\\bgrant\\b|\\bexec\\b|\\bexecute\\b)");
    private static final Pattern EXPRESSION_ALLOWED = Pattern.compile("[A-Za-z0-9_ (),.*/+\\-'%:\"\\[\\]]+");

    /**
     * 计算列/虚拟数据集字段表达式校验（宽松白名单）：
     * 允许标识符、函数调用、算术与比较、字符串/数字字面量；禁止分号、注释、多语句与 DML/DDL 关键字。
     * 返回去空白归一化后的表达式。
     */
    public static String expression(String raw, String field) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty() || value.length() > 512) {
            throw new IllegalArgumentException(field + "为空或超长（上限 512 字符）");
        }
        if (EXPRESSION_FORBIDDEN.matcher(value).find() || !EXPRESSION_ALLOWED.matcher(value).matches()) {
            throw new IllegalArgumentException(field + "包含非法字符或关键字：" + raw);
        }
        if (!value.matches(".*[A-Za-z0-9_].*")) {
            throw new IllegalArgumentException(field + "缺少有效内容：" + raw);
        }
        return value.replaceAll("\\s+", " ");
    }
}
