package ai.businessintelligence.visual.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryColumn;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.visual.dao.ChartDao;
import ai.businessintelligence.visual.dao.VisualDatasetDao;
import ai.businessintelligence.visual.dto.ChartDataRequest;
import ai.businessintelligence.visual.dto.ChartDatasetConfig;
import ai.businessintelligence.visual.entity.Chart;
import ai.businessintelligence.visual.entity.VisualDataset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/**
 * 虚拟数据集端到端：图表 datasetConfigJson.datasetId → 子查询建图；
 * 预览不落库（previewDataset 不创建资产）；导出 CSV 真实数据。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VirtualDatasetFlowTest {

    @Mock private ChartDao chartDao;
    @Mock private VisualDatasetDao datasetDao;
    @Mock private DataSourceService dataSourceService;
    @InjectMocks private ChartService chartService;

    private VisualDataset virtualDataset;

    @BeforeEach
    void setUp() {
        virtualDataset = new VisualDataset();
        virtualDataset.setId(5L);
        virtualDataset.setName("订单数据集");
        virtualDataset.setDatasourceId(1L);
        virtualDataset.setSqlText("SELECT id, customer, amount FROM demo_orders");
        when(datasetDao.findById(5L)).thenReturn(virtualDataset);

        QueryColumn id = new QueryColumn("id", "id", "INT");
        QueryColumn customer = new QueryColumn("customer", "customer", "VARCHAR");
        QueryColumn amount = new QueryColumn("amount", "amount", "DECIMAL");
        when(dataSourceService.query(any(SqlExecuteRequest.class))).thenAnswer(invocation -> {
            SqlExecuteRequest request = invocation.getArgument(0);
            List<List<Object>> rows = List.of(
                List.of(1, "cust-1", "10.50"),
                List.of(2, "cust-2", "20.00"));
            return new QueryResult(List.of(id, customer, amount), rows, rows.size(), false, 0, request.getSql());
        });
    }

    private Chart chartWithDatasetId() {
        Chart chart = new Chart();
        chart.setId(9L);
        chart.setName("虚拟数据集图表");
        chart.setChartType("bar");
        chart.setDataSourceId(1L);
        chart.setDatasetConfigJson("{\"datasetId\":5,\"dimensions\":[\"customer\"],\"metrics\":[\"sum(amount)\"]}");
        when(chartDao.findById(9L)).thenReturn(chart);
        return chart;
    }

    @Test
    @DisplayName("getData：datasetId 命中虚拟数据集，SQL 以子查询包装")
    void getDataBuildsSubquery() {
        chartWithDatasetId();

        Map<String, Object> payload = chartService.getData(9L, new ChartDataRequest());

        assertThat((String) payload.get("sql")).contains("FROM (SELECT id, customer, amount FROM demo_orders) sbai_ds");
        assertThat(((Number) payload.get("rowCount")).longValue()).isEqualTo(2L);
    }

    @Test
    @DisplayName("getData：图表数据源与虚拟数据集数据源不一致 → 拒绝")
    void rejectsCrossDatasource() {
        Chart chart = chartWithDatasetId();
        chart.setDataSourceId(2L);

        assertThatThrownBy(() -> chartService.getData(9L, new ChartDataRequest()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("不一致");
    }

    @Test
    @DisplayName("getData：虚拟数据集不存在 → 明确报错")
    void rejectsMissingDataset() {
        Chart chart = chartWithDatasetId();
        chart.setDatasetConfigJson("{\"datasetId\":999}");
        when(datasetDao.findById(999L)).thenReturn(null);

        assertThatThrownBy(() -> chartService.getData(9L, new ChartDataRequest()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("虚拟数据集不存在");
    }

    @Test
    @DisplayName("预览不落库：previewDataset 直接取数且不调用 create")
    void previewDoesNotPersist() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();
        dataset.setTable("demo_orders");

        ChartDataRequest request = new ChartDataRequest();
        request.setDimensions(List.of("customer"));
        request.setMetrics(List.of("sum(amount)"));

        Map<String, Object> payload = chartService.previewDataset(1L, null, null, dataset, request);

        assertThat((String) payload.get("sql")).contains("FROM demo_orders");
        assertThat(((Number) payload.get("rowCount")).longValue()).isEqualTo(2L);
        org.mockito.Mockito.verify(chartDao, org.mockito.Mockito.never()).insert(any());
        org.mockito.Mockito.verify(chartDao, org.mockito.Mockito.never()).update(any(Chart.class));
    }

    @Test
    @DisplayName("预览虚拟数据集：同样以子查询取数且不落库")
    void previewWithVirtualDataset() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();

        ChartDataRequest request = new ChartDataRequest();
        request.setDimensions(List.of("customer"));
        request.setMetrics(List.of("sum(amount)"));

        Map<String, Object> payload = chartService.previewDataset(1L, 5L, null, dataset, request);

        assertThat((String) payload.get("sql")).contains("FROM (SELECT id, customer, amount FROM demo_orders) sbai_ds");
        org.mockito.Mockito.verify(chartDao, org.mockito.Mockito.never()).insert(any());
    }

    @Test
    @DisplayName("预览自定义 SQL：rawSql 经 SqlGuard 后以子查询取数（数据集编辑器用）")
    void previewWithRawSql() {
        ChartDatasetConfig dataset = new ChartDatasetConfig();

        Map<String, Object> payload = chartService.previewDataset(1L, null, "SELECT id, customer, amount FROM demo_orders", dataset, new ChartDataRequest());

        assertThat((String) payload.get("sql")).contains("FROM (SELECT id, customer, amount FROM demo_orders) sbai_ds");
        assertThat(((List<?>) payload.get("rows"))).isNotEmpty();
    }

    @Test
    @DisplayName("预览自定义 SQL：DML 一律拒绝")
    void previewRejectsDmlRawSql() {
        assertThatThrownBy(() -> chartService.previewDataset(1L, null, "DELETE FROM demo_orders", new ChartDatasetConfig(), new ChartDataRequest()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("只读");
    }

    @Test
    @DisplayName("导出 CSV：列头 + 真实数据行")
    void exportCsvContainsRealData() {
        chartWithDatasetId();

        byte[] csv = chartService.exportCsv(9L, new ChartDataRequest());

        String content = new String(csv, java.nio.charset.StandardCharsets.UTF_8);
        assertThat(content).startsWith("id,customer,amount");
        assertThat(content).contains("cust-1").contains("20.00");
    }

    @Test
    @DisplayName("虚拟数据集执行取数走 DataSourceService（RLS/列权限/ACL 同链路）")
    void queryExecutesThroughSamePipeline() {
        chartWithDatasetId();

        chartService.getData(9L, new ChartDataRequest());

        org.mockito.Mockito.verify(dataSourceService).query(argThat(req ->
            req.getDataSourceId() != null && req.getDataSourceId() == 1L
                && req.getSql() != null && req.getSql().contains("sbai_ds")));
    }
}
