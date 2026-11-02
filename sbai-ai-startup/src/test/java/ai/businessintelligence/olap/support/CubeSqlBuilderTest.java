package ai.businessintelligence.olap.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.olap.entity.CubeDefinition;
import ai.businessintelligence.olap.entity.CubeQueryRequest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CubeSqlBuilderTest {

    private static CubeDefinition cube() {
        CubeDefinition cube = new CubeDefinition();
        cube.setId(1L);
        cube.setName("Sales Analysis");
        cube.setSourceTable("sales");
        cube.setDataSourceId(1L);
        return cube;
    }

    private static CubeQueryRequest request() {
        CubeQueryRequest request = new CubeQueryRequest();
        request.setCubeId(1L);
        return request;
    }

    @Test
    @DisplayName("维度按列分组、度量默认 SUM 聚合")
    void buildsGroupedAggregateSql() {
        CubeQueryRequest request = request();
        request.setDimensions(List.of("Region"));
        request.setMeasures(List.of("Revenue"));
        request.setLimit(100);

        assertThat(CubeSqlBuilder.build(cube(), request)).isEqualTo(
            "SELECT Region AS Region, SUM(Revenue) AS Revenue FROM sales GROUP BY Region LIMIT 100");
    }

    @Test
    @DisplayName("显式聚合函数原样保留，COUNT(*) 使用占位别名")
    void keepsExplicitAggregates() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("SUM(Revenue)", "COUNT(*)"));

        assertThat(CubeSqlBuilder.build(cube(), request)).isEqualTo(
            "SELECT SUM(Revenue) AS Revenue, COUNT(*) AS measure FROM sales LIMIT 1000");
    }

    @Test
    @DisplayName("过滤条件拼接到 WHERE")
    void buildsFilterClause() {
        CubeQueryRequest request = request();
        request.setDimensions(List.of("Region"));
        request.setMeasures(List.of("Revenue"));
        request.setFilters(List.of("Region = 'North'", "Revenue > 1000"));

        assertThat(CubeSqlBuilder.build(cube(), request)).isEqualTo(
            "SELECT Region AS Region, SUM(Revenue) AS Revenue FROM sales "
                + "WHERE Region = 'North' AND Revenue > 1000 GROUP BY Region LIMIT 1000");
    }

    @Test
    @DisplayName("支持 IN、LIKE 与 IS NULL 过滤")
    void buildsAdvancedFilters() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue"));
        request.setFilters(List.of("Region IN ('North','South')", "Product NOT LIKE '%test%'", "Profit IS NOT NULL"));

        assertThat(CubeSqlBuilder.build(cube(), request)).isEqualTo(
            "SELECT SUM(Revenue) AS Revenue FROM sales WHERE Region IN ('North', 'South') "
                + "AND Product NOT LIKE '%test%' AND Profit IS NOT NULL LIMIT 1000");
    }

    @Test
    @DisplayName("排序字段解析为度量别名")
    void resolvesOrderByToMeasureAlias() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue"));
        request.setOrderBy("Revenue desc");

        assertThat(CubeSqlBuilder.build(cube(), request)).isEqualTo(
            "SELECT SUM(Revenue) AS Revenue FROM sales ORDER BY Revenue DESC LIMIT 1000");
    }

    @Test
    @DisplayName("limit 超出上限被钳制")
    void clampsLimit() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue"));
        request.setLimit(99999);

        assertThat(CubeSqlBuilder.build(cube(), request)).endsWith("LIMIT 5000");
    }

    @Test
    @DisplayName("拒绝过滤条件中的注入拼接")
    void rejectsFilterInjection() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue"));
        request.setFilters(List.of("Region = 'North'; DROP TABLE sales"));

        assertThatThrownBy(() -> CubeSqlBuilder.build(cube(), request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法字面量");
    }

    @Test
    @DisplayName("拒绝子查询等非字面量过滤")
    void rejectsSubqueryFilter() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue"));
        request.setFilters(List.of("Region = (SELECT name FROM secret)"));

        assertThatThrownBy(() -> CubeSqlBuilder.build(cube(), request))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("拒绝非法度量表达式")
    void rejectsIllegalMeasure() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue); DROP TABLE sales--"));

        assertThatThrownBy(() -> CubeSqlBuilder.build(cube(), request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("非法度量表达式");
    }

    @Test
    @DisplayName("拒绝非法源表标识符")
    void rejectsIllegalSourceTable() {
        CubeDefinition cube = cube();
        cube.setSourceTable("sales; DROP TABLE x");
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue"));

        assertThatThrownBy(() -> CubeSqlBuilder.build(cube, request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("数据集源表");
    }

    @Test
    @DisplayName("维度与度量均为空时报错")
    void rejectsEmptyProjection() {
        assertThatThrownBy(() -> CubeSqlBuilder.build(cube(), request()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("至少需要一个维度或度量");
    }

    @Test
    @DisplayName("重复度量去重别名")
    void deduplicatesAliases() {
        CubeQueryRequest request = request();
        request.setMeasures(List.of("Revenue", "Revenue"));

        assertThat(CubeSqlBuilder.build(cube(), request)).isEqualTo(
            "SELECT SUM(Revenue) AS Revenue, SUM(Revenue) AS Revenue_1 FROM sales LIMIT 1000");
    }
}
