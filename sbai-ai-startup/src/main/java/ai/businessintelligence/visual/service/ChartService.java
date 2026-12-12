package ai.businessintelligence.visual.service;

import ai.businessintelligence.common.sql.SqlTokens;
import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.governance.service.RowLevelSecurityService;
import ai.businessintelligence.visual.dao.ChartDao;
import ai.businessintelligence.visual.dao.VisualDatasetDao;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import ai.businessintelligence.visual.dto.ChartFilter;
import ai.businessintelligence.visual.dto.FilterValuesRequest;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.VisualDataset;
import ai.businessintelligence.visual.support.ChartSqlBuilder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ChartService {

    private static final String[] CHART_TYPES = {
        "bar", "line", "area", "dualaxis", "radar", "boxplot", "pie", "scatter",
        "effectscatter", "heatmap", "calendar", "parallel", "wordcloud", "funnel",
        "sankey", "gauge", "treemap", "sunburst", "candlestick", "waterfall",
        "kpi", "table", "map", "geomap", "geoheat"
    };

    private static final int DEFAULT_FILTER_VALUES_LIMIT = 200;
    private static final int MAX_FILTER_VALUES_LIMIT = 1000;

    @Autowired private ChartDao chartDao;
    @Autowired private DataSourceService dataSourceService;
    @Autowired private VisualDatasetDao datasetDao;
    // 单元测试手动构造时可为 null：跳过行级安全注入
    @Autowired(required = false)
    private RowLevelSecurityService rowLevelSecurityService;
    // 多租户隔离：单元测试手动构造时可为 null（不过滤租户）
    @Autowired(required = false)
    private ai.businessintelligence.system.service.TenantIsolationService tenantIsolationService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Chart> list() {
        List<Chart> charts = chartDao.findAll();
        if (tenantIsolationService != null) {
            charts = charts.stream()
                .filter(c -> tenantIsolationService.canAccessTenant(c.getTenantId()))
                .collect(java.util.stream.Collectors.toList());
        }
        return charts;
    }

    public Chart get(Long id) {
        return require(id);
    }

    public Chart create(Chart chart) {
        if (chart == null || chart.getName() == null || chart.getName().isBlank()) {
            throw new IllegalArgumentException("图表名称不能为空");
        }
        if (chart.getChartType() == null || chart.getChartType().isBlank()) {
            throw new IllegalArgumentException("图表类型不能为空");
        }
        // 多租户：新图表归属创建者所在租户
        if (tenantIsolationService != null && chart.getTenantId() == null) {
            chart.setTenantId(tenantIsolationService.currentTenantId());
        }
        Long id = chartDao.insert(chart);
        if (id != null) {
            chart.setId(id);
        }
        return chart;
    }

    public Chart update(Long id, Chart chart) {
        Chart existing = require(id);
        if (chart.getName() != null) existing.setName(chart.getName());
        if (chart.getDescription() != null) existing.setDescription(chart.getDescription());
        if (chart.getChartType() != null) existing.setChartType(chart.getChartType());
        if (chart.getDataSourceId() != null) existing.setDataSourceId(chart.getDataSourceId());
        if (chart.getDatasetConfigJson() != null) existing.setDatasetConfigJson(chart.getDatasetConfigJson());
        if (chart.getChartConfigJson() != null) existing.setChartConfigJson(chart.getChartConfigJson());
        if (chart.getUpdatedBy() != null) existing.setUpdatedBy(chart.getUpdatedBy());
        chartDao.update(existing);
        return require(id);
    }

    public void delete(Long id) {
        require(id);
        chartDao.delete(id);
    }

    public List<Map<String, Object>> types() {
        List<Map<String, Object>> result = new ArrayList<>(CHART_TYPES.length);
        for (String type : CHART_TYPES) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", type);
            item.put("name", Character.toUpperCase(type.charAt(0)) + type.substring(1));
            result.add(item);
        }
        return result;
    }

    /**
     * 查询某字段的去重候选值，供仪表盘原生筛选器使用。
     * 表名与字段名走标识符白名单，避免拼接注入。
     */
    public Map<String, Object> filterValues(FilterValuesRequest request) {
        if (request == null || request.getDataSourceId() == null) {
            throw new IllegalArgumentException("缺少 dataSourceId");
        }
        String table = SqlTokens.identifier(request.getTable(), "筛选源表");
        String field = SqlTokens.identifier(request.getField(), "筛选字段");
        int limit = request.getLimit() == null || request.getLimit() <= 0
            ? DEFAULT_FILTER_VALUES_LIMIT
            : Math.min(request.getLimit(), MAX_FILTER_VALUES_LIMIT);
        String base = "SELECT DISTINCT " + field + " FROM " + table
            + " WHERE " + field + " IS NOT NULL ORDER BY " + field;
        String sql = ChartSqlBuilder.applyLimit(base, limit, dialectOf(request.getDataSourceId()));

        SqlExecuteRequest execute = new SqlExecuteRequest();
        execute.setDataSourceId(request.getDataSourceId());
        execute.setSql(sql);
        execute.setMaxRows(limit);
        QueryResult result = dataSourceService.query(execute);

        List<Object> values = new ArrayList<>();
        for (List<Object> raw : result.getRows()) {
            if (raw != null && !raw.isEmpty() && raw.get(0) != null) {
                values.add(raw.get(0));
            }
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("field", field);
        payload.put("values", values);
        payload.put("rowCount", values.size());
        payload.put("truncated", result.isTruncated());
        payload.put("sql", result.getSql());
        return payload;
    }

    public Map<String, Object> getData(Long id, ChartDataRequest request) {
        Chart chart = require(id);
        Long dataSourceId = request != null && request.getDataSourceId() != null
            ? request.getDataSourceId() : chart.getDataSourceId();
        if (dataSourceId == null) {
            throw new IllegalArgumentException("图表未绑定数据源，请在请求中指定 dataSourceId");
        }

        ChartDatasetConfig dataset = parseDataset(chart.getDatasetConfigJson(), chart.getChartConfigJson());
        // 虚拟数据集（对齐 Superset Virtual Dataset）：datasetConfigJson.datasetId → 子查询建图
        applyVirtualDataset(dataset, chart);
        List<String> rowFilters = rowFiltersFor(dataSourceId, dataset);
        ChartSqlBuilder.Compiled compiled = ChartSqlBuilder.compile(dataset, request, dialectOf(dataSourceId), rowFilters);
        Integer limit = request != null && request.getLimit() != null
            ? request.getLimit() : dataset.getLimit();

        SqlExecuteRequest execute = new SqlExecuteRequest();
        execute.setDataSourceId(dataSourceId);
        execute.setSql(compiled.getSql());
        execute.setMaxRows(ChartSqlBuilder.resolveLimit(limit));
        QueryResult result = dataSourceService.query(execute);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chartId", chart.getId());
        payload.put("chartType", chart.getChartType());
        payload.put("dataSourceId", dataSourceId);
        payload.put("sql", result.getSql());
        payload.put("dimensionColumns", compiled.getDimensionColumns());
        payload.put("metricColumns", compiled.getMetricColumns());
        payload.put("semantic", compiled.isSemantic());
        payload.put("columns", result.getColumns());
        payload.put("rows", toObjectRows(result));
        payload.put("rowCount", result.getRowCount());
        payload.put("truncated", result.isTruncated());
        payload.put("elapsedMs", result.getElapsedMs());
        payload.put("chartConfig", parseJson(chart.getChartConfigJson()));
        return payload;
    }

    private List<Map<String, Object>> toObjectRows(QueryResult result) {
        List<Map<String, Object>> rows = new ArrayList<>();
        List<QueryColumn> columns = result.getColumns();
        if (columns == null || columns.isEmpty()) {
            return rows;
        }
        for (List<Object> raw : result.getRows()) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 0; i < columns.size(); i++) {
                row.put(columns.get(i).getName(), i < raw.size() ? raw.get(i) : null);
            }
            rows.add(row);
        }
        return rows;
    }

    private ChartDatasetConfig parseDataset(String datasetJson, String chartConfigJson) {
        ChartDatasetConfig config = new ChartDatasetConfig();
        if (datasetJson != null && !datasetJson.isBlank()) {
            try {
                ChartDatasetConfig parsed = objectMapper.readValue(datasetJson, ChartDatasetConfig.class);
                if (parsed != null) {
                    config = parsed;
                }
            } catch (JsonProcessingException e) {
                throw new IllegalArgumentException("数据集配置不是合法 JSON：" + e.getOriginalMessage());
            }
        }
        mergeChartConfig(config, chartConfigJson);
        return config;
    }

    @SuppressWarnings("unchecked")
    private void mergeChartConfig(ChartDatasetConfig config, String chartConfigJson) {
        if (chartConfigJson == null || chartConfigJson.isBlank()) {
            return;
        }
        Map<String, Object> map;
        try {
            map = objectMapper.readValue(chartConfigJson, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("图表配置不是合法 JSON：" + e.getOriginalMessage());
        }
        if (config.getTable() == null && config.getTableName() == null && map.get("tableName") != null) {
            config.setTableName(String.valueOf(map.get("tableName")));
        }
        if (config.getTimeColumn() == null && map.get("timeColumn") != null) {
            config.setTimeColumn(String.valueOf(map.get("timeColumn")));
        }
        if (config.getTimeGrain() == null && map.get("timeGrain") != null) {
            config.setTimeGrain(String.valueOf(map.get("timeGrain")));
        }
        Object having = map.get("having");
        if (having instanceof List<?> list && !list.isEmpty()) {
            List<ChartFilter> parsed = parseFilters(list);
            if (!parsed.isEmpty()) {
                List<ChartFilter> combined = new ArrayList<>(parsed);
                if (config.getHaving() != null) {
                    combined.addAll(config.getHaving());
                }
                config.setHaving(combined);
            }
        }
        Object filters = map.get("filters");
        if (filters instanceof List<?> list && !list.isEmpty()) {
            List<ChartFilter> parsed = parseFilters(list);
            if (!parsed.isEmpty()) {
                List<ChartFilter> combined = new ArrayList<>(parsed);
                if (config.getFilters() != null) {
                    combined.addAll(config.getFilters());
                }
                config.setFilters(combined);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<ChartFilter> parseFilters(List<?> list) {
        List<ChartFilter> parsed = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> filterMap) {
                ChartFilter filter = new ChartFilter();
                Object field = filterMap.get("field") != null ? filterMap.get("field") : filterMap.get("dimension");
                Object column = filterMap.get("column");
                Object operator = filterMap.get("operator");
                Object value = filterMap.get("value");
                Object values = filterMap.get("values");
                if (field != null) filter.setField(String.valueOf(field));
                if (column != null) filter.setColumn(String.valueOf(column));
                if (operator != null) filter.setOperator(String.valueOf(operator));
                if (value != null) filter.setValue(value);
                if (values instanceof List<?> vs) filter.setValues((List<Object>) vs);
                if (!filterIgnore(filter)) {
                    parsed.add(filter);
                }
            }
        }
        return parsed;
    }

    private boolean filterIgnore(ChartFilter filter) {
        if (filter.getField() == null && filter.getColumn() == null) {
            return true;
        }
        boolean hasValue = filter.getValue() != null || (filter.getValues() != null && !filter.getValues().isEmpty());
        String operator = filter.getOperator() == null ? "" : filter.getOperator().toUpperCase();
        boolean nullOperator = operator.contains("NULL");
        return !hasValue && !nullOperator;
    }

    private Object parseJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("图表配置不是合法 JSON：" + e.getOriginalMessage());
        }
    }

    /** 将数据源类型映射为 SQL 方言，用于时间粒度表达式适配。 */
    private String dialectOf(Long dataSourceId) {
        try {
            String typeCode = dataSourceService.get(dataSourceId).getTypeCode();
            if (typeCode == null || typeCode.isBlank()) {
                return "ansi";
            }
            switch (typeCode.trim().toUpperCase()) {
                case "MYSQL":
                case "MARIADB":
                    return "mysql";
                case "POSTGRES":
                case "POSTGRESQL":
                    return "postgres";
                case "H2":
                    return "h2";
                case "ORACLE":
                    return "oracle";
                case "DM":
                case "DM8":
                case "DAMENG":
                    return "dm";
                case "SQLSERVER":
                case "MSSQL":
                    return "sqlserver";
                case "CLICKHOUSE":
                    return "clickhouse";
                case "BIGQUERY":
                    return "bigquery";
                default:
                    return typeCode.trim().toLowerCase();
            }
        } catch (RuntimeException e) {
            return "ansi";
        }
    }

    /** 按图表源表取行级安全条件；规则缺失或服务未注入时返回空列表。 */
    /**
     * 预览不落库（对齐 Superset ad-hoc Explore）：直接以数据集配置取数，不创建/更新图表资产。
     * 三种来源（优先级）：datasetId（虚拟数据集）→ rawSql（自定义 SQL，过 SqlGuard）→ 物理表（datasetConfig.table）。
     * 返回与 {@link #getData} 同构的 payload（sql/dimensionColumns/metricColumns/columns/rows/rowCount）。
     */
    public Map<String, Object> previewDataset(Long dataSourceId, Long datasetId, String rawSql, ChartDatasetConfig dataset, ChartDataRequest request) {
        if (dataSourceId == null) {
            throw new IllegalArgumentException("缺少 dataSourceId");
        }
        if (dataset == null) {
            throw new IllegalArgumentException("缺少数据集配置 datasetConfig");
        }
        if (datasetId != null) {
            VisualDataset virtualDataset = datasetDao.findById(datasetId);
            if (virtualDataset == null) {
                throw new IllegalArgumentException("虚拟数据集不存在：" + datasetId);
            }
            try {
                ai.businessintelligence.datasource.support.SqlGuard.validate(virtualDataset.getSqlText().trim(), false);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("虚拟数据集 SQL 必须为只读查询：" + e.getMessage());
            }
            dataset.setVirtualDatasetSql(virtualDataset.getSqlText());
        } else if (rawSql != null && !rawSql.isBlank()) {
            try {
                ai.businessintelligence.datasource.support.SqlGuard.validate(rawSql.trim(), false);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("预览 SQL 必须为只读查询：" + e.getMessage());
            }
            dataset.setVirtualDatasetSql(rawSql);
        }
        List<String> rowFilters = rowFiltersFor(dataSourceId, dataset);
        ChartSqlBuilder.Compiled compiled = ChartSqlBuilder.compile(dataset, request, dialectOf(dataSourceId), rowFilters);

        SqlExecuteRequest execute = new SqlExecuteRequest();
        execute.setDataSourceId(dataSourceId);
        execute.setSql(compiled.getSql());
        execute.setMaxRows(ChartSqlBuilder.resolveLimit(
            request != null && request.getLimit() != null ? request.getLimit() : dataset.getLimit()));
        QueryResult result = dataSourceService.query(execute);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sql", result.getSql());
        payload.put("dimensionColumns", compiled.getDimensionColumns());
        payload.put("metricColumns", compiled.getMetricColumns());
        payload.put("semantic", compiled.isSemantic());
        payload.put("columns", result.getColumns());
        payload.put("rows", toObjectRows(result));
        payload.put("rowCount", result.getRowCount());
        payload.put("truncated", result.isTruncated());
        return payload;
    }

    /** 图表结果导出 CSV（真实数据，含列头；遵守 RLS/列权限/ACL——经同一取数链路）。 */
    public byte[] exportCsv(Long id, ChartDataRequest request) {
        Map<String, Object> payload = getData(id, request);
        List<String> headers = new ArrayList<>();
        List<List<Object>> rows = new ArrayList<>();
        if (payload.get("columns") instanceof List<?> columns) {
            for (Object column : columns) {
                headers.add(column instanceof QueryColumn qc ? qc.getName() : String.valueOf(column));
            }
        }
        if (payload.get("rows") instanceof List<?> rawRows) {
            for (Object row : rawRows) {
                if (row instanceof Map<?, ?> map) {
                    // getData 的 rows 为 Map 形态（列名 → 值），按列头顺序对齐
                    List<Object> cells = new ArrayList<>();
                    for (String header : headers) {
                        cells.add(map.get(header));
                    }
                    rows.add(cells);
                } else if (row instanceof List<?> cells) {
                    rows.add(new ArrayList<>(cells));
                }
            }
        }
        return ai.businessintelligence.common.CsvUtil.toCsvBytes(headers, rows);
    }

    /**
     * 虚拟数据集解析：datasetConfigJson 中的 {@code datasetId} 指向虚拟数据集时，
     * 将其 SQL（保存时已过 SqlGuard）注入为 FROM 子查询来源，并要求与图表同一数据源。
     */
    private void applyVirtualDataset(ChartDatasetConfig dataset, Chart chart) {
        if (dataset == null) {
            return;
        }
        Long datasetId = null;
        try {
            if (chart.getDatasetConfigJson() != null && !chart.getDatasetConfigJson().isBlank()) {
                Map<String, Object> raw = objectMapper.readValue(chart.getDatasetConfigJson(),
                    new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
                Object value = raw.get("datasetId");
                if (value != null) {
                    datasetId = Long.valueOf(String.valueOf(value));
                }
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("图表数据集配置不是合法 JSON：" + e.getMessage());
        }
        if (datasetId == null) {
            return;
        }
        VisualDataset virtualDataset = datasetDao.findById(datasetId);
        if (virtualDataset == null) {
            throw new IllegalArgumentException("虚拟数据集不存在：" + datasetId);
        }
        // 图表绑定的数据源必须与虚拟数据集一致（避免跨源拼接子查询）
        if (chart.getDataSourceId() != null && !chart.getDataSourceId().equals(virtualDataset.getDatasourceId())) {
            throw new IllegalArgumentException("图表数据源与虚拟数据集绑定的数据源不一致");
        }
        try {
            ai.businessintelligence.datasource.support.SqlGuard.validate(virtualDataset.getSqlText().trim(), false);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("虚拟数据集 SQL 必须为只读查询：" + e.getMessage());
        }
        dataset.setVirtualDatasetSql(virtualDataset.getSqlText());
    }

    private List<String> rowFiltersFor(Long dataSourceId, ChartDatasetConfig dataset) {
        if (rowLevelSecurityService == null || dataSourceId == null || dataset == null) {
            return List.of();
        }
        String table = dataset.getTable() != null && !dataset.getTable().isBlank()
            ? dataset.getTable() : dataset.getTableName();
        if (table == null || table.isBlank()) {
            return List.of();
        }
        try {
            return rowLevelSecurityService.conditionsFor(dataSourceId, table.trim());
        } catch (Exception e) {
            // RLS 评估失败不应放大为查询故障；但为安全起见，失败即拒绝该查询
            throw new IllegalArgumentException("行级安全规则评估失败：" + e.getMessage(), e);
        }
    }

    private Chart require(Long id) {
        Chart chart = chartDao.findById(id);
        if (chart == null) {
            throw new IllegalArgumentException("图表不存在：" + id);
        }
        return chart;
    }
}
