package ai.businessintelligence.olap.support;

import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.olap.entity.CubeDefinition;
import ai.businessintelligence.olap.entity.CubeQueryRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CubeSqlBuilder {

    private static final Pattern AGGREGATE_PATTERN = Pattern.compile(
        "(?i)^(sum|avg|min|max|count)\\(\\s*(\\*|" + SqlTokens.IDENTIFIER + ")\\s*\\)$");

    public static final int DEFAULT_LIMIT = SqlTokens.DEFAULT_LIMIT;
    public static final int MAX_LIMIT = SqlTokens.MAX_LIMIT;

    private CubeSqlBuilder() {}

    public static String build(CubeDefinition cube, CubeQueryRequest request) {
        return build(cube, request, null);
    }

    /**
     * @param rowFilters 行级安全（RLS）条件，逐条以 {@code AND (条件)} 并入 WHERE；
     *                   调用方保证已通过 SqlTokens 白名单校验。
     */
    public static String build(CubeDefinition cube, CubeQueryRequest request, List<String> rowFilters) {
        if (cube == null) {
            throw new IllegalArgumentException("数据集不存在");
        }
        if (request == null) {
            throw new IllegalArgumentException("查询请求不能为空");
        }

        String table = SqlTokens.identifier(cube.getSourceTable(), "数据集源表");

        Set<String> usedAliases = new HashSet<>();
        Map<String, String> dimensionAlias = new HashMap<>();
        Map<String, String> measureAlias = new HashMap<>();

        List<String> selects = new ArrayList<>();
        List<String> groupBy = new ArrayList<>();

        List<String> dimensions = SqlTokens.clean(request.getDimensions());
        for (int i = 0; i < dimensions.size(); i++) {
            String column = SqlTokens.identifier(dimensions.get(i), "维度");
            String alias = alias(baseName(column), usedAliases, i);
            selects.add(column + " AS " + alias);
            groupBy.add(column);
            dimensionAlias.put(baseName(column).toLowerCase(Locale.ROOT), alias);
        }

        List<String> measures = SqlTokens.clean(request.getMeasures());
        for (int i = 0; i < measures.size(); i++) {
            String expression = measure(measures.get(i));
            String base = baseOfAggregate(expression);
            String alias = alias(base.isEmpty() ? "measure" : base, usedAliases, i);
            selects.add(expression + " AS " + alias);
            if (!base.isEmpty()) {
                measureAlias.put(base.toLowerCase(Locale.ROOT), alias);
            }
        }

        if (selects.isEmpty()) {
            throw new IllegalArgumentException("至少需要一个维度或度量");
        }

        StringBuilder sql = new StringBuilder("SELECT ")
            .append(String.join(", ", selects))
            .append(" FROM ")
            .append(table);

        List<String> filters = SqlTokens.clean(request.getFilters());
        List<String> compiled = new ArrayList<>();
        for (String filter : filters) {
            compiled.add(SqlTokens.filter(filter));
        }
        // 行级安全（RLS）：条件已在规则保存时通过白名单校验，直接括号并入
        if (rowFilters != null) {
            for (String condition : rowFilters) {
                compiled.add("(" + condition + ")");
            }
        }
        if (!compiled.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", compiled));
        }

        if (!groupBy.isEmpty()) {
            sql.append(" GROUP BY ").append(String.join(", ", groupBy));
        }

        String orderBy = orderBy(request.getOrderBy(), dimensionAlias, measureAlias);
        if (orderBy != null) {
            sql.append(" ORDER BY ").append(orderBy);
        }

        sql.append(" LIMIT ").append(SqlTokens.resolveLimit(request.getLimit()));
        return sql.toString();
    }

    private static String measure(String raw) {
        String value = raw == null ? "" : raw.trim();
        Matcher aggregate = AGGREGATE_PATTERN.matcher(value);
        if (aggregate.matches()) {
            return aggregate.group(1).toUpperCase(Locale.ROOT) + "(" + aggregate.group(2) + ")";
        }
        if (SqlTokens.isIdentifier(value)) {
            return "SUM(" + value + ")";
        }
        throw new IllegalArgumentException("非法度量表达式：" + raw);
    }

    private static String orderBy(String raw, Map<String, String> dimensions, Map<String, String> measures) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        List<String> terms = new ArrayList<>();
        for (String part : raw.split(",")) {
            String term = part.trim();
            if (term.isEmpty()) {
                continue;
            }
            String[] bits = term.split("\\s+");
            if (bits.length > 2) {
                throw new IllegalArgumentException("非法排序表达式：" + term);
            }
            String direction = bits.length == 2 ? bits[1].toUpperCase(Locale.ROOT) : null;
            if (direction != null && !direction.equals("ASC") && !direction.equals("DESC")) {
                throw new IllegalArgumentException("非法排序方向：" + term);
            }
            String resolved;
            if (AGGREGATE_PATTERN.matcher(bits[0]).matches()) {
                resolved = measure(bits[0]);
            } else {
                String ident = SqlTokens.identifier(bits[0], "排序字段");
                String base = baseName(ident).toLowerCase(Locale.ROOT);
                if (dimensions.containsKey(base)) {
                    resolved = dimensions.get(base);
                } else if (measures.containsKey(base)) {
                    resolved = measures.get(base);
                } else {
                    resolved = ident;
                }
            }
            terms.add(direction == null ? resolved : resolved + " " + direction);
        }
        return terms.isEmpty() ? null : String.join(", ", terms);
    }

    private static String baseOfAggregate(String expression) {
        Matcher matcher = AGGREGATE_PATTERN.matcher(expression);
        if (matcher.matches() && !"*".equals(matcher.group(2))) {
            return baseName(matcher.group(2));
        }
        return "";
    }

    private static String baseName(String column) {
        int dot = column.lastIndexOf('.');
        return dot < 0 ? column : column.substring(dot + 1);
    }

    private static String alias(String source, Set<String> used, int index) {
        StringBuilder builder = new StringBuilder();
        for (char c : source.toCharArray()) {
            builder.append(Character.isLetterOrDigit(c) ? c : '_');
        }
        String base = builder.length() == 0 ? "c" : builder.toString();
        if (Character.isDigit(base.charAt(0))) {
            base = "c_" + base;
        }
        String candidate = base;
        int suffix = index;
        while (!used.add(candidate.toLowerCase(Locale.ROOT))) {
            candidate = base + "_" + suffix;
            suffix++;
        }
        return candidate;
    }
}
