package ai.businessintelligence.visual.support;

import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import ai.businessintelligence.visual.dto.ChartDrill;
import ai.businessintelligence.visual.dto.ChartFilter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 图表查询 SQL 生成器。
 *
 * <p>支持两种取数模型：
 * <ul>
 *   <li><b>语义模型</b>（推荐）：{@code dimensions} + {@code metrics}，指标自动聚合并生成 GROUP BY；</li>
 *   <li><b>字段模型</b>（兼容旧图表）：{@code fields} 直接投影，出现聚合表达式时对非聚合字段 GROUP BY。</li>
 * </ul>
 * 所有标识符、字面量均通过 {@link SqlTokens} 校验，避免拼接注入。
 */
public final class ChartSqlBuilder {

    private static final Pattern AGGREGATE_PATTERN = Pattern.compile(
        "(?i)^(sum|avg|min|max|count)\\(\\s*(distinct\\s+)?(" + SqlTokens.IDENTIFIER + "|\\*)\\s*\\)$");

    private static final Pattern COUNT_DISTINCT_PATTERN = Pattern.compile(
        "(?i)^count_distinct\\(\\s*(" + SqlTokens.IDENTIFIER + ")\\s*\\)$");

    private static final Set<String> TIME_GRAINS = Set.of(
        "second", "minute", "hour", "day", "week", "month", "quarter", "year");

    private ChartSqlBuilder() {
    }

    /** 生成 SQL（方言缺省为 ANSI）。 */
    public static String build(ChartDatasetConfig dataset, ChartDataRequest request) {
        return build(dataset, request, null);
    }

    /** 生成 SQL，并按目标数据库方言适配时间粒度表达式。 */
    public static String build(ChartDatasetConfig dataset, ChartDataRequest request, String dialect) {
        return compile(dataset, request, dialect).getSql();
    }

    /** 同上，另注入行级安全条件（RLS，调用方保证已通过白名单校验）。 */
    public static String build(ChartDatasetConfig dataset, ChartDataRequest request, String dialect, List<String> rowFilters) {
        return compile(dataset, request, dialect, rowFilters).getSql();
    }

    public static Compiled compile(ChartDatasetConfig dataset, ChartDataRequest request) {
        return compile(dataset, request, null);
    }

    public static Compiled compile(ChartDatasetConfig dataset, ChartDataRequest request, String dialect) {
        return compile(dataset, request, dialect, null);
    }

    /**
     * 编译查询。返回 SQL 以及选择列信息，便于上层把结果列与图表的维度/指标对齐。
     * {@code rowFilters} 为行级安全（RLS）条件，逐条以 {@code AND (条件)} 并入 WHERE。
     */
    public static Compiled compile(ChartDatasetConfig dataset, ChartDataRequest request, String dialect, List<String> rowFilters) {
        if (dataset == null) {
            throw new IllegalArgumentException("图表数据集配置缺失");
        }
        // 虚拟数据集（对齐 Superset Virtual Dataset）：FROM 以子查询包装；SQL 由调用方经 SqlGuard 校验
        String table;
        if (dataset.getVirtualDatasetSql() != null && !dataset.getVirtualDatasetSql().isBlank()) {
            String inner = dataset.getVirtualDatasetSql().trim();
            while (inner.endsWith(";")) {
                inner = inner.substring(0, inner.length() - 1).trim();
            }
            table = "(" + inner + ") sbai_ds";
        } else {
            String tableRaw = dataset.getTable() != null && !dataset.getTable().isBlank()
                ? dataset.getTable() : dataset.getTableName();
            table = SqlTokens.identifier(tableRaw, "数据集源表");
        }

        List<String> dimensions = resolveDimensions(dataset, request);
        List<String> metrics = resolveMetrics(dataset, request);
        boolean semantic = !dimensions.isEmpty() || !metrics.isEmpty();

        List<String> selectors = new ArrayList<>();
        List<String> dimensionColumns = new ArrayList<>();
        List<String> metricColumns = new ArrayList<>();
        List<String> groupBy = new ArrayList<>();
        Map<String, String> metricLookup = new LinkedHashMap<>();

        if (semantic) {
            String timeColumn = resolveTimeColumn(dataset, request);
            String timeGrain = resolveTimeGrain(dataset, request);
            if (timeGrain != null) {
                if (timeColumn == null) {
                    throw new IllegalArgumentException("设置时间粒度时必须指定时间字段");
                }
                addSelector(selectors, grainExpression(timeColumn, timeGrain, dialect), dimensionColumns);
            } else if (timeColumn != null) {
                addSelector(selectors, SqlTokens.identifier(timeColumn, "时间字段"), dimensionColumns);
            }
            for (String dimension : dimensions) {
                addSelector(selectors, SqlTokens.identifier(dimension, "维度字段"), dimensionColumns);
            }

            boolean aggregated = false;
            for (String metric : metrics) {
                String compiled = metricExpression(metric);
                addSelector(selectors, compiled, metricColumns);
                registerMetric(metricLookup, metric, compiled);
                aggregated = true;
            }
            if (aggregated) {
                groupBy.addAll(dimensionColumns);
            }
        } else {
            List<String> fields = resolveLegacyFields(dataset, request);
            List<String> plain = new ArrayList<>();
            for (String field : fields) {
                String compiled = fieldExpression(field);
                addSelector(selectors, compiled, isAggregate(compiled) ? metricColumns : dimensionColumns);
                registerMetric(metricLookup, field, compiled);
                if (!isAggregate(compiled)) {
                    plain.add(compiled);
                }
            }
            if (!metricColumns.isEmpty()) {
                groupBy.addAll(plain);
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
            parts.add(compileFilter(filter, metricLookup, false));
        }
        // 行级安全（RLS）：条件已在规则保存时通过 SqlTokens 白名单校验
        if (rowFilters != null) {
            for (String condition : rowFilters) {
                parts.add("(" + condition + ")");
            }
        }
        ChartDrill drill = request == null ? null : request.getDrill();
        if (drill != null && drill.getField() != null && !drill.getField().isBlank()) {
            parts.add(SqlTokens.identifier(drill.getField(), "下钻字段") + " = " + SqlTokens.value(drill.getValue()));
        }
        if (!parts.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", parts));
        }

        if (!groupBy.isEmpty()) {
            sql.append(" GROUP BY ").append(String.join(", ", dedupe(groupBy)));
        }

        List<ChartFilter> having = new ArrayList<>();
        if (dataset.getHaving() != null) {
            having.addAll(dataset.getHaving());
        }
        if (request != null && request.getHaving() != null) {
            having.addAll(request.getHaving());
        }
        if (!having.isEmpty()) {
            List<String> clauses = new ArrayList<>();
            for (ChartFilter clause : having) {
                clauses.add(compileFilter(clause, metricLookup, true));
            }
            sql.append(" HAVING ").append(String.join(" AND ", clauses));
        }

        String orderBy = request != null && request.getOrderBy() != null && !request.getOrderBy().isBlank()
            ? request.getOrderBy() : dataset.getOrderBy();
        String orderClause = orderBy(orderBy, metricLookup);
        if (orderClause != null) {
            sql.append(" ORDER BY ").append(orderClause);
        }

        Integer requestedLimit = request != null && request.getLimit() != null
            ? request.getLimit()
            : dataset.getLimit();
        return new Compiled(
            applyLimit(sql.toString(), resolveLimit(requestedLimit), dialect),
            dimensionColumns,
            metricColumns,
            semantic
        );
    }

    public static int resolveLimit(Integer requested) {
        return SqlTokens.resolveLimit(requested);
    }

    /**
     * 按方言为完整 SELECT 语句追加行数上限：
     * <ul>
     *   <li>Oracle/达梦：{@code FETCH FIRST n ROWS ONLY}（Oracle 12c+/DM8）；</li>
     *   <li>SQL Server：{@code TOP n}（必须紧跟 SELECT）；</li>
     *   <li>其余（H2/PG/MySQL/ClickHouse/BigQuery 等）：{@code LIMIT n}。</li>
     * </ul>
     * limit 已由 {@link #resolveLimit(Integer)} 收敛到安全范围。
     */
    public static String applyLimit(String sql, int limit, String dialect) {
        int safe = resolveLimit(limit);
        String d = dialect == null ? "" : dialect.trim().toLowerCase(Locale.ROOT);
        switch (d) {
            case "oracle":
            case "dm":
            case "dameng":
                return sql + " FETCH FIRST " + safe + " ROWS ONLY";
            case "sqlserver":
            case "mssql": {
                String trimmed = sql == null ? "" : sql.trim();
                if (trimmed.regionMatches(true, 0, "SELECT ", 0, 7)) {
                    return "SELECT TOP " + safe + " " + trimmed.substring(7);
                }
                throw new IllegalArgumentException("SQL Server 方言要求语句以 SELECT 开头");
            }
            default:
                return sql + " LIMIT " + safe;
        }
    }

    private static List<String> resolveDimensions(ChartDatasetConfig dataset, ChartDataRequest request) {
        if (request != null && !SqlTokens.clean(request.getDimensions()).isEmpty()) {
            return SqlTokens.clean(request.getDimensions());
        }
        return SqlTokens.clean(dataset.getDimensions());
    }

    private static List<String> resolveMetrics(ChartDatasetConfig dataset, ChartDataRequest request) {
        if (request != null && !SqlTokens.clean(request.getMetrics()).isEmpty()) {
            return SqlTokens.clean(request.getMetrics());
        }
        return SqlTokens.clean(dataset.getMetrics());
    }

    private static List<String> resolveLegacyFields(ChartDatasetConfig dataset, ChartDataRequest request) {
        if (request != null && !SqlTokens.clean(request.getFields()).isEmpty()) {
            return SqlTokens.clean(request.getFields());
        }
        if (!SqlTokens.clean(dataset.getFields()).isEmpty()) {
            return SqlTokens.clean(dataset.getFields());
        }
        return new ArrayList<>();
    }

    private static String resolveTimeColumn(ChartDatasetConfig dataset, ChartDataRequest request) {
        String value = request != null && request.getTimeColumn() != null && !request.getTimeColumn().isBlank()
            ? request.getTimeColumn() : dataset.getTimeColumn();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String resolveTimeGrain(ChartDatasetConfig dataset, ChartDataRequest request) {
        String value = request != null && request.getTimeGrain() != null && !request.getTimeGrain().isBlank()
            ? request.getTimeGrain() : dataset.getTimeGrain();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void addSelector(List<String> selectors, String compiled, List<String> bucket) {
        String normalized = compiled.toLowerCase(Locale.ROOT);
        for (String existing : selectors) {
            if (existing.toLowerCase(Locale.ROOT).equals(normalized)) {
                return;
            }
        }
        selectors.add(compiled);
        bucket.add(compiled);
    }

    private static void registerMetric(Map<String, String> lookup, String raw, String compiled) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        lookup.putIfAbsent(raw.trim().toLowerCase(Locale.ROOT), compiled);
        String bare = bareColumn(raw);
        if (bare != null) {
            lookup.putIfAbsent(bare.toLowerCase(Locale.ROOT), compiled);
        }
    }

    private static String bareColumn(String raw) {
        String value = raw.trim();
        Matcher aggregate = AGGREGATE_PATTERN.matcher(value);
        if (aggregate.matches() && !"*".equals(aggregate.group(3))) {
            return aggregate.group(3);
        }
        Matcher distinct = COUNT_DISTINCT_PATTERN.matcher(value);
        if (distinct.matches()) {
            return distinct.group(1);
        }
        if (SqlTokens.isIdentifier(value)) {
            return value;
        }
        return null;
    }

    /** 旧字段模型：识别聚合表达式并规范化。 */
    private static String fieldExpression(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (isAggregate(value)) {
            return normalizeAggregate(value);
        }
        if (SqlTokens.isIdentifier(value)) {
            return value;
        }
        throw new IllegalArgumentException("非法字段表达式：" + raw);
    }

    /** 语义模型指标：裸列名默认 SUM，聚合表达式直接使用。 */
    private static String metricExpression(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (isAggregate(value)) {
            return normalizeAggregate(value);
        }
        if (SqlTokens.isIdentifier(value)) {
            return "SUM(" + value + ")";
        }
        throw new IllegalArgumentException("非法指标表达式：" + raw);
    }

    private static boolean isAggregate(String value) {
        return AGGREGATE_PATTERN.matcher(value).matches() || COUNT_DISTINCT_PATTERN.matcher(value).matches();
    }

    private static String normalizeAggregate(String value) {
        Matcher matcher = AGGREGATE_PATTERN.matcher(value);
        if (matcher.matches()) {
            String function = matcher.group(1).toUpperCase(Locale.ROOT);
            String distinct = matcher.group(2) == null ? "" : "DISTINCT ";
            return function + "(" + distinct + matcher.group(3) + ")";
        }
        Matcher distinct = COUNT_DISTINCT_PATTERN.matcher(value);
        if (distinct.matches()) {
            return "COUNT(DISTINCT " + distinct.group(1) + ")";
        }
        throw new IllegalArgumentException("非法聚合表达式：" + value);
    }

    private static String grainExpression(String column, String grain, String dialect) {
        String col = SqlTokens.identifier(column, "时间字段");
        String unit = normalizeGrain(grain);
        String d = dialect == null ? "" : dialect.trim().toLowerCase(Locale.ROOT);
        switch (d) {
            case "mysql":
            case "mariadb":
                return mysqlGrain(col, unit);
            case "oracle":
            case "dm":
            case "dameng":
                return oracleGrain(col, unit);
            case "sqlserver":
            case "mssql":
                return "DATETRUNC(" + unit + ", " + col + ")";
            case "clickhouse":
                return "toStartOf" + capitalize(unit) + "(" + col + ")";
            case "bigquery":
                return "TIMESTAMP_TRUNC(" + col + ", " + unit.toUpperCase(Locale.ROOT) + ")";
            case "h2":
            case "postgres":
            case "postgresql":
            default:
                return "DATE_TRUNC('" + unit + "', " + col + ")";
        }
    }

    private static String mysqlGrain(String col, String unit) {
        switch (unit) {
            case "second":
                return "DATE_FORMAT(" + col + ", '%Y-%m-%d %H:%i:%s')";
            case "minute":
                return "DATE_FORMAT(" + col + ", '%Y-%m-%d %H:%i:00')";
            case "hour":
                return "DATE_FORMAT(" + col + ", '%Y-%m-%d %H:00:00')";
            case "day":
                return "DATE(" + col + ")";
            case "week":
                return "DATE_FORMAT(" + col + ", '%x-%v')";
            case "month":
                return "DATE_FORMAT(" + col + ", '%Y-%m-01')";
            case "quarter":
                return "CONCAT(YEAR(" + col + "), '-Q', QUARTER(" + col + "))";
            case "year":
                return "DATE_FORMAT(" + col + ", '%Y-01-01')";
            default:
                return "DATE_TRUNC('" + unit + "', " + col + ")";
        }
    }

    private static String oracleGrain(String col, String unit) {
        switch (unit) {
            case "second":
                return "TRUNC(" + col + ", 'SS')";
            case "minute":
                return "TRUNC(" + col + ", 'MI')";
            case "hour":
                return "TRUNC(" + col + ", 'HH')";
            case "day":
                return "TRUNC(" + col + ", 'DD')";
            case "week":
                return "TRUNC(" + col + ", 'IW')";
            case "month":
                return "TRUNC(" + col + ", 'MM')";
            case "quarter":
                return "TRUNC(" + col + ", 'Q')";
            case "year":
                return "TRUNC(" + col + ", 'YYYY')";
            default:
                return "TRUNC(" + col + ", 'DD')";
        }
    }

    private static String normalizeGrain(String grain) {
        String value = grain == null ? "" : grain.trim().toLowerCase(Locale.ROOT);
        switch (value) {
            case "s":
            case "sec":
            case "second":
            case "seconds":
                return "second";
            case "min":
            case "minute":
            case "minutes":
                return "minute";
            case "h":
            case "hour":
            case "hours":
                return "hour";
            case "d":
            case "day":
            case "days":
                return "day";
            case "w":
            case "week":
            case "weeks":
                return "week";
            case "mon":
            case "month":
            case "months":
                return "month";
            case "q":
            case "quarter":
            case "quarters":
                return "quarter";
            case "y":
            case "year":
            case "years":
                return "year";
            default:
                throw new IllegalArgumentException("非法时间粒度：" + grain + "，可选："
                    + String.join("/", TIME_GRAINS));
        }
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String compileFilter(ChartFilter filter, Map<String, String> metricLookup, boolean allowAggregate) {
        if (filter == null) {
            throw new IllegalArgumentException("过滤条件不能为空");
        }
        String rawField = filter.getField() != null && !filter.getField().isBlank()
            ? filter.getField() : filter.getColumn();
        String column = resolveField(rawField, metricLookup, allowAggregate);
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

    private static String resolveField(String raw, Map<String, String> metricLookup, boolean allowAggregate) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("过滤字段不能为空");
        }
        String value = raw.trim();
        if (isAggregate(value)) {
            if (!allowAggregate) {
                throw new IllegalArgumentException("WHERE 过滤不支持聚合表达式：" + raw);
            }
            return normalizeAggregate(value);
        }
        if (allowAggregate && metricLookup.containsKey(value.toLowerCase(Locale.ROOT))) {
            return metricLookup.get(value.toLowerCase(Locale.ROOT));
        }
        return SqlTokens.identifier(value, "过滤字段");
    }

    private static void requireValue(List<Object> values, String operator) {
        if (values.isEmpty()) {
            throw new IllegalArgumentException("过滤运算符 " + operator + " 缺少取值");
        }
    }

    private static String orderBy(String raw, Map<String, String> metricLookup) {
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
            String resolved = resolveField(bits[0], metricLookup, true);
            terms.add(direction == null ? resolved : resolved + " " + direction);
        }
        return terms.isEmpty() ? null : String.join(", ", terms);
    }

    private static List<String> dedupe(List<String> values) {
        Map<String, String> seen = new LinkedHashMap<>();
        for (String value : values) {
            seen.putIfAbsent(value.toLowerCase(Locale.ROOT), value);
        }
        return new ArrayList<>(seen.values());
    }

    /** 编译结果：SQL 与维度/指标列表达式。 */
    public static final class Compiled {
        private final String sql;
        private final List<String> dimensionColumns;
        private final List<String> metricColumns;
        private final boolean semantic;

        public Compiled(String sql, List<String> dimensionColumns, List<String> metricColumns, boolean semantic) {
            this.sql = sql;
            this.dimensionColumns = List.copyOf(dimensionColumns);
            this.metricColumns = List.copyOf(metricColumns);
            this.semantic = semantic;
        }

        public String getSql() {
            return sql;
        }

        public List<String> getDimensionColumns() {
            return dimensionColumns;
        }

        public List<String> getMetricColumns() {
            return metricColumns;
        }

        /** true 表示使用 dimensions/metrics 语义模型；false 表示旧 fields 投影模型。 */
        public boolean isSemantic() {
            return semantic;
        }
    }
}
