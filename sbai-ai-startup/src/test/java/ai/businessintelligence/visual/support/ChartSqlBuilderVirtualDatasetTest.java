package ai.businessintelligence.visual.support;

import static org.assertj.core.api.Assertions.assertThat;

import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 虚拟数据集（Virtual Dataset）：FROM 以子查询包装、尾分号剥离。 */
class ChartSqlBuilderVirtualDatasetTest {

    @Test
    @DisplayName("虚拟数据集：SELECT ... FROM (datasetSql) sbai_ds 生成聚合子查询")
    void buildsSubqueryFromVirtualDataset() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setVirtualDatasetSql("SELECT id, customer, amount FROM demo_orders;");

        ChartDataRequest request = new ChartDataRequest();
        request.setDimensions(java.util.List.of("customer"));
        request.setMetrics(java.util.List.of("sum(amount)"));

        String sql = ChartSqlBuilder.build(dataset, request);

        assertThat(sql).startsWith("SELECT ");
        assertThat(sql).contains("FROM (SELECT id, customer, amount FROM demo_orders) sbai_ds");
        assertThat(sql).contains("GROUP BY");
        assertThat(sql).doesNotContain(";");
    }

    @Test
    @DisplayName("虚拟数据集 + 过滤：条件作用于子查询外层 WHERE")
    void appliesWhereOnSubquery() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setVirtualDatasetSql("SELECT id, customer, amount FROM demo_orders");

        ChartDataRequest request = new ChartDataRequest();
        request.setDimensions(java.util.List.of("customer"));
        request.setMetrics(java.util.List.of("sum(amount)"));
        ai.businessintelligence.visual.dto.ChartFilter filter = new ai.businessintelligence.visual.dto.ChartFilter();
        filter.setField("customer");
        filter.setOperator("=");
        filter.setValue("cust-1");
        request.setFilters(java.util.List.of(filter));

        String sql = ChartSqlBuilder.build(dataset, request);

        assertThat(sql).contains("WHERE customer = 'cust-1'");
    }
}
