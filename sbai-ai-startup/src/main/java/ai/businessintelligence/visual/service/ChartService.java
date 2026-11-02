package ai.businessintelligence.visual.service;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.visual.dao.ChartDao;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import ai.businessintelligence.visual.dto.ChartFilter;
import ai.businessintelligence.visual.entity.Chart;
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
        "bar", "line", "area", "pie", "scatter", "radar", "funnel", "gauge",
        "kpi", "table", "heatmap", "treemap", "map", "sankey", "wordcloud",
        "boxplot", "candlestick", "sunburst", "waterfall", "parallel", "calendar"
    };

    @Autowired private ChartDao chartDao;
    @Autowired private DataSourceService dataSourceService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Chart> list() {
        return chartDao.findAll();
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

    public Map<String, Object> getData(Long id, ChartDataRequest request) {
        Chart chart = require(id);
        Long dataSourceId = request != null && request.getDataSourceId() != null
            ? request.getDataSourceId() : chart.getDataSourceId();
        if (dataSourceId == null) {
            throw new IllegalArgumentException("图表未绑定数据源，请在请求中指定 dataSourceId");
        }

        ChartDatasetConfig dataset = parseDataset(chart.getDatasetConfigJson(), chart.getChartConfigJson());
        String sql = ChartSqlBuilder.build(dataset, request);

        Integer limit = request != null && request.getLimit() != null
            ? request.getLimit() : dataset.getLimit();

        SqlExecuteRequest execute = new SqlExecuteRequest();
        execute.setDataSourceId(dataSourceId);
        execute.setSql(sql);
        execute.setMaxRows(ChartSqlBuilder.resolveLimit(limit));
        QueryResult result = dataSourceService.query(execute);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chartId", chart.getId());
        payload.put("chartType", chart.getChartType());
        payload.put("dataSourceId", dataSourceId);
        payload.put("sql", result.getSql());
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
        Object filters = map.get("filters");
        if (filters instanceof List<?> list && !list.isEmpty()) {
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
            if (!parsed.isEmpty()) {
                List<ChartFilter> combined = new ArrayList<>(parsed);
                if (config.getFilters() != null) {
                    combined.addAll(config.getFilters());
                }
                config.setFilters(combined);
            }
        }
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

    private Chart require(Long id) {
        Chart chart = chartDao.findById(id);
        if (chart == null) {
            throw new IllegalArgumentException("图表不存在：" + id);
        }
        return chart;
    }
}
