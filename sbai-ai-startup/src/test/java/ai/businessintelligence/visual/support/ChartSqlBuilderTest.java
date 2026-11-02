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
    @DisplayName("支持聚合字段表达式")
    void supportsAggregateField() {
        ChartDatasetConfig dataset = dataset();
        dataset.setFields(List.of("Region", "sum(Revenue)"));

        String sql = ChartSqlBuilder.build(dataset, null);

        assertThat(sql).isEqualTo("SELECT Region, SUM(Revenue) FROM sales LIMIT 1000");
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
