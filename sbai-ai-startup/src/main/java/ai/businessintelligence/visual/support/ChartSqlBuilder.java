package ai.businessintelligence.visual.support;

import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import ai.businessintelligence.visual.dto.ChartDrill;
import ai.businessintelligence.visual.dto.ChartFilter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChartSqlBuilder {

    private static final Pattern AGGREGATE_PATTERN = Pattern.compile(
        "(?i)^(sum|avg|min|max|count)\\(\\s*(\\*|" + SqlTokens.IDENTIFIER + ")\\s*\\)$");

    private ChartSqlBuilder() {
    }

    public static String build(ChartDatasetConfig dataset, ChartDataRequest request) {
        if (dataset == null) {
            throw new IllegalArgumentException("图表数据集配置缺失");
        }
        String tableRaw = dataset.getTable() != null && !dataset.getTable().isBlank()
            ? dataset.getTable() : dataset.getTableName();
        String table = SqlTokens.identifier(tableRaw, "数据集源表");

        List<String> sourceFields = request != null && !SqlTokens.clean(request.getFields()).isEmpty()
            ? request.getFields() : resolveDatasetFields(dataset);
        List<String> selectors = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String field : SqlTokens.clean(sourceFields)) {
            String compiled = field(field);
            if (seen.add(compiled.toLowerCase(Locale.ROOT))) {
                selectors.add(compiled);
            }
        }
        String projection = selectors.isEmpty() ? "*" : String.join(", ", selectors);

        StringBuilder sql = new StringBuilder("SELECT ")
            .append(projection)
            .append(" FROM ")
            .append(table);

        List<String> parts = new ArrayList<>();
        List<ChartFilter> filters = new ArrayList<>();
        if (dataset.getFilters() != null) {
            filters.addAll(dataset.getFilters());
        }
        if (request != null && request.getFilters() != null) {
            filters.addAll(request.getFilters());
        }
        for (ChartFilter filter : filters) {
            parts.add(compileFilter(filter));
        }
        ChartDrill drill = request == null ? null : request.getDrill();
        if (drill != null && drill.getField() != null && !drill.getField().isBlank()) {
            parts.add(SqlTokens.identifier(drill.getField(), "下钻字段") + " = " + SqlTokens.value(drill.getValue()));
        }
        if (!parts.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", parts));
        }

        String orderBy = request != null && request.getOrderBy() != null && !request.getOrderBy().isBlank()
            ? request.getOrderBy() : dataset.getOrderBy();
        String orderClause = orderBy(orderBy);
        if (orderClause != null) {
            sql.append(" ORDER BY ").append(orderClause);
        }

        Integer requestedLimit = request != null && request.getLimit() != null
            ? request.getLimit()
            : dataset.getLimit();
        sql.append(" LIMIT ").append(resolveLimit(requestedLimit));
        return sql.toString();
    }

    public static int resolveLimit(Integer requested) {
        return SqlTokens.resolveLimit(requested);
    }

    private static List<String> resolveDatasetFields(ChartDatasetConfig dataset) {
        if (!SqlTokens.clean(dataset.getFields()).isEmpty()) {
            return dataset.getFields();
        }
        List<String> combined = new ArrayList<>();
        if (dataset.getDimensions() != null) {
            combined.addAll(dataset.getDimensions());
        }
        if (dataset.getMetrics() != null) {
            combined.addAll(dataset.getMetrics());
        }
        return combined;
    }

    private static String field(String raw) {
        String value = raw == null ? "" : raw.trim();
        Matcher aggregate = AGGREGATE_PATTERN.matcher(value);
        if (aggregate.matches()) {
            return aggregate.group(1).toUpperCase(Locale.ROOT) + "(" + aggregate.group(2) + ")";
        }
        if (SqlTokens.isIdentifier(value)) {
            return value;
        }
        throw new IllegalArgumentException("非法字段表达式：" + raw);
    }

    private static String compileFilter(ChartFilter filter) {
        if (filter == null) {
            throw new IllegalArgumentException("过滤条件不能为空");
        }
        String rawField = filter.getField() != null && !filter.getField().isBlank()
            ? filter.getField() : filter.getColumn();
        String column = SqlTokens.identifier(rawField, "过滤字段");
        String operator = filter.getOperator() == null || filter.getOperator().isBlank()
            ? "=" : filter.getOperator().trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");

        List<Object> values = new ArrayList<>();
        if (filter.getValues() != null && !filter.getValues().isEmpty()) {
            values.addAll(filter.getValues());
        } else if (filter.getValue() != null) {
            values.add(filter.getValue());
        }

        switch (operator) {
            case "=":
            case "==":
                return values.isEmpty() ? column + " IS NULL" : column + " = " + SqlTokens.value(values.get(0));
            case "!=":
            case "<>":
                return values.isEmpty() ? column + " IS NOT NULL" : column + " != " + SqlTokens.value(values.get(0));
            case ">":
            case "<":
            case ">=":
            case "<=":
                requireValue(values, operator);
                return column + " " + operator + " " + SqlTokens.value(values.get(0));
            case "LIKE":
            case "NOT LIKE":
                requireValue(values, operator);
                return column + " " + operator + " " + SqlTokens.value(values.get(0));
            case "IN":
            case "NOT IN": {
                if (values.isEmpty()) {
                    throw new IllegalArgumentException("IN 过滤缺少取值：" + rawField);
                }
                List<String> items = new ArrayList<>();
                for (Object value : values) {
                    items.add(SqlTokens.value(value));
                }
                return column + " " + operator + " (" + String.join(", ", items) + ")";
            }
            case "IS NULL":
                return column + " IS NULL";
            case "IS NOT NULL":
                return column + " IS NOT NULL";
            default:
                throw new IllegalArgumentException("非法过滤运算符：" + filter.getOperator());
        }
    }

    private static void requireValue(List<Object> values, String operator) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("过滤运算符 " + operator + " 缺少取值");
        }
    }

    private static String orderBy(String raw) {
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
            String resolved = field(bits[0]);
            terms.add(direction == null ? resolved : resolved + " " + direction);
        }
        return terms.isEmpty() ? null : String.join(", ", terms);
    }
}
