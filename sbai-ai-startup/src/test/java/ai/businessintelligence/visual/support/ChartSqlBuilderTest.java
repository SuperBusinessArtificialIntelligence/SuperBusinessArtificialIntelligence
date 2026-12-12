package ai.businessintelligence.visual.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import ai.businessintelligence.visual.dto.ChartFilter;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChartSqlBuilderTest {

    private ChartDatasetConfig dataset() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setFields(List.of("Time", "Revenue"));
        return dataset;
    }

    private ChartFilter filter(String field, String operator, Object value) {
        ChartFilter filter = new ChartFilter();
        filter.setField(field);
        filter.setOperator(operator);
        filter.setValue(value);
        return filter;
    }

    @Test
    @DisplayName("按字段生成查询并追加 LIMIT")
    void buildsFieldProjection() {
        String sql = ChartSqlBuilder.build(dataset(), new ChartDataRequest());

        assertThat(sql).isEqualTo("SELECT Time, Revenue FROM sales LIMIT 1000");
    }

    @Test
    @DisplayName("字段为空时使用 SELECT *")
    void defaultsToStar() {
        ChartDatasetConfig dataset = dataset();
        dataset.setFields(List.of());

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo("SELECT * FROM sales LIMIT 1000");
    }

    @Test
    @DisplayName("字段模型出现聚合表达式时自动 GROUP BY 非聚合字段")
    void groupsAggregateFields() {
        ChartDatasetConfig dataset = dataset();
        dataset.setFields(List.of("Region", "sum(Revenue)"));

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo("SELECT Region, SUM(Revenue) FROM sales GROUP BY Region LIMIT 1000");
    }

    @Test
    @DisplayName("过滤条件与排序拼接")
    void appliesFilterAndOrder() {
        ChartDatasetConfig dataset = dataset();
        dataset.setFilters(List.of(filter("Region", "=", "North")));
        dataset.setOrderBy("Revenue DESC");

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo("SELECT Time, Revenue FROM sales WHERE Region = 'North' ORDER BY Revenue DESC LIMIT 1000");
    }

    @Test
    @DisplayName("支持 IN 列表过滤与数值字面量")
    void supportsInFilter() {
        ChartDatasetConfig dataset = dataset();
        ChartFilter in = new ChartFilter();
        in.setField("Region");
        in.setOperator("IN");
        in.setValues(List.of("North", "South"));
        dataset.setFilters(List.of(in, filter("Revenue", ">", 10)));

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo("SELECT Time, Revenue FROM sales WHERE Region IN ('North', 'South') AND Revenue > 10 LIMIT 1000");
    }

    @Test
    @DisplayName("请求字段覆盖数据集字段")
    void requestOverridesFields() {
        ChartDataRequest request = new ChartDataRequest();
        request.setFields(List.of("Region"));
        request.setLimit(10);

        String sql = ChartSqlBuilder.build(dataset(), request);

        assertThat(sql).isEqualTo("SELECT Region FROM sales LIMIT 10");
    }

    @Test
    @DisplayName("维度 + 指标：裸指标默认 SUM，并自动 GROUP BY 维度")
    void semanticModelGroupsByDimensions() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region", "Category"));
        dataset.setMetrics(List.of("Revenue", "Cost"));

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo(
            "SELECT Region, Category, SUM(Revenue), SUM(Cost) FROM sales GROUP BY Region, Category LIMIT 1000");
    }

    @Test
    @DisplayName("支持 count(distinct) / count_distinct 指标")
    void supportsCountDistinct() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("count(distinct customer_id)", "count_distinct(order_id)"));

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo(
            "SELECT Region, COUNT(DISTINCT customer_id), COUNT(DISTINCT order_id) "
                + "FROM sales GROUP BY Region LIMIT 1000");
    }

    @Test
    @DisplayName("HAVING 支持聚合表达式")
    void supportsHavingOnAggregate() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)"));
        dataset.setHaving(List.of(filter("sum(Revenue)", ">", 1000)));

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo(
            "SELECT Region, SUM(Revenue) FROM sales GROUP BY Region HAVING SUM(Revenue) > 1000 LIMIT 1000");
    }

    @Test
    @DisplayName("排序字段指向裸指标列时自动替换为聚合表达式")
    void orderByBareMetricUsesAggregate() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("Revenue"));
        dataset.setOrderBy("Revenue DESC");

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo(
            "SELECT Region, SUM(Revenue) FROM sales GROUP BY Region ORDER BY SUM(Revenue) DESC LIMIT 1000");
    }

    @Test
    @DisplayName("时间粒度按 H2/PG 方言生成 DATE_TRUNC 并参与 GROUP BY")
    void appliesTimeGrainForAnsiDialect() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)"));
        dataset.setTimeColumn("created_at");
        dataset.setTimeGrain("month");

        String sql = ChartSqlBuilder.build(dataset, null, "h2");

        assertThat(sql).isEqualTo(
            "SELECT DATE_TRUNC('month', created_at), Region, SUM(Revenue) "
                + "FROM sales GROUP BY DATE_TRUNC('month', created_at), Region LIMIT 1000");
    }

    @Test
    @DisplayName("时间粒度按 MySQL 方言生成 DATE_FORMAT")
    void appliesTimeGrainForMysql() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setMetrics(List.of("sum(Revenue)"));
        dataset.setTimeColumn("created_at");
        dataset.setTimeGrain("month");

        String sql = ChartSqlBuilder.build(dataset, null, "mysql");

        assertThat(sql).isEqualTo(
            "SELECT DATE_FORMAT(created_at, '%Y-%m-01'), SUM(Revenue) "
                + "FROM sales GROUP BY DATE_FORMAT(created_at, '%Y-%m-01') LIMIT 1000");
    }

    @Test
    @DisplayName("时间粒度按 Oracle/达梦方言生成 TRUNC")
    void appliesTimeGrainForOracle() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setMetrics(List.of("sum(Revenue)"));
        dataset.setTimeColumn("created_at");
        dataset.setTimeGrain("quarter");

        String sql = ChartSqlBuilder.build(dataset, null, "dm");

        assertThat(sql).isEqualTo(
            "SELECT TRUNC(created_at, 'Q'), SUM(Revenue) FROM sales GROUP BY TRUNC(created_at, 'Q') FETCH FIRST 1000 ROWS ONLY");
    }

    @Test
    @DisplayName("Oracle/达梦方言使用 FETCH FIRST 行数上限")
    void appliesFetchFirstForOracleDialect() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)"));

        String oracle = ChartSqlBuilder.build(dataset, null, "oracle");
        String dm = ChartSqlBuilder.build(dataset, null, "dameng");

        assertThat(oracle).endsWith("FETCH FIRST 1000 ROWS ONLY");
        assertThat(dm).endsWith("FETCH FIRST 1000 ROWS ONLY");
    }

    @Test
    @DisplayName("SQL Server 方言使用 TOP 行数上限")
    void appliesTopForSqlServerDialect() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)"));

        String sql = ChartSqlBuilder.build(dataset, null, "sqlserver");

        assertThat(sql).isEqualTo(
            "SELECT TOP 1000 Region, SUM(Revenue) FROM sales GROUP BY Region");
    }

    @Test
    @DisplayName("H2/默认方言保持 LIMIT 行数上限")
    void keepsLimitForDefaultDialect() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)"));

        assertThat(ChartSqlBuilder.build(dataset, null, "h2")).endsWith("LIMIT 1000");
        assertThat(ChartSqlBuilder.build(dataset, null, null)).endsWith("LIMIT 1000");
    }

    @Test
    @DisplayName("行级安全条件以 AND (condition) 并入 WHERE")
    void injectsRowLevelFilters() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)"));

        String sql = ChartSqlBuilder.build(dataset, null, "h2", List.of("region = 'North'"));

        assertThat(sql).isEqualTo(
            "SELECT Region, SUM(Revenue) FROM sales WHERE (region = 'North') GROUP BY Region LIMIT 1000");
    }

    @Test
    @DisplayName("请求中的维度/指标覆盖数据集配置")
    void requestOverridesSemanticModel() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)"));
        ChartDataRequest request = new ChartDataRequest();
        request.setDimensions(List.of("Category"));
        request.setMetrics(List.of("avg(Revenue)"));
        request.setTimeColumn("created_at");
        request.setTimeGrain("day");

        String sql = ChartSqlBuilder.build(dataset, request, "h2");

        assertThat(sql).isEqualTo(
            "SELECT DATE_TRUNC('day', created_at), Category, AVG(Revenue) "
                + "FROM sales GROUP BY DATE_TRUNC('day', created_at), Category LIMIT 1000");
    }

    @Test
    @DisplayName("编译结果返回维度列与指标列表达式")
    void exposesCompiledColumns() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setDimensions(List.of("Region"));
        dataset.setMetrics(List.of("sum(Revenue)", "avg(Cost)"));

        ChartSqlBuilder.Compiled compiled = ChartSqlBuilder.compile(dataset, null);

        assertThat(compiled.getDimensionColumns()).containsExactly("Region");
        assertThat(compiled.getMetricColumns()).containsExactly("SUM(Revenue)", "AVG(Cost)");
    }

    @Test
    @DisplayName("拒绝非法源表名")
    void rejectsIllegalTable() {
        ChartDatasetConfig dataset = dataset();
        dataset.setTable("sales; DROP TABLE x");

        assertThatThrownBy(() -> ChartSqlBuilder.build(dataset, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法标识符");
    }

    @Test
    @DisplayName("拒绝非法字段表达式")
    void rejectsIllegalField() {
        ChartDatasetConfig dataset = dataset();
        dataset.setFields(List.of("Revenue FROM sales; --"));

        assertThatThrownBy(() -> ChartSqlBuilder.build(dataset, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法字段表达式");
    }

    @Test
    @DisplayName("拒绝非法指标表达式")
    void rejectsIllegalMetric() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setMetrics(List.of("sum(Revenue); DROP TABLE x"));

        assertThatThrownBy(() -> ChartSqlBuilder.build(dataset, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法指标表达式");
    }

    @Test
    @DisplayName("拒绝非法时间粒度")
    void rejectsIllegalTimeGrain() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("sales");
        dataset.setMetrics(List.of("sum(Revenue)"));
        dataset.setTimeColumn("created_at");
        dataset.setTimeGrain("fortnight");

        assertThatThrownBy(() -> ChartSqlBuilder.build(dataset, null, "h2"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法时间粒度");
    }

    @Test
    @DisplayName("拒绝非法过滤运算符")
    void rejectsIllegalFilterOperator() {
        ChartDatasetConfig dataset = dataset();
        dataset.setFilters(List.of(filter("Region", "; DROP", "x")));

        assertThatThrownBy(() -> ChartSqlBuilder.build(dataset, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法过滤运算符");
    }

    @Test
    @DisplayName("拒绝非法过滤字段")
    void rejectsIllegalFilterField() {
        ChartDatasetConfig dataset = dataset();
        dataset.setFilters(List.of(filter("Region = 1 OR 1=1", "=", "x")));

        assertThatThrownBy(() -> ChartSqlBuilder.build(dataset, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法标识符");
    }

    @Test
    @DisplayName("行数上限封顶")
    void capsLimit() {
        ChartDataRequest request = new ChartDataRequest();
        request.setLimit(999999);

        assertThat(ChartSqlBuilder.build(dataset(), request)).endsWith("LIMIT 5000");
    }
}
