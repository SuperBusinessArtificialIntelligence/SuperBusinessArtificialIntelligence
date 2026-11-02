package ai.businessintelligence.etl.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.datasource.dao.DataSourceDao;
import ai.businessintelligence.datasource.dao.DataSourceTypeDao;
import ai.businessintelligence.datasource.entity.DataSourceConfig;
import ai.businessintelligence.datasource.entity.DataSourceType;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.etl.dao.EtlDao;
import ai.businessintelligence.etl.dao.EtlEdgeDao;
import ai.businessintelligence.etl.dao.EtlNodeDao;
import ai.businessintelligence.etl.dao.EtlTaskRunDao;
import ai.businessintelligence.etl.dto.EtlRunRequest;
import ai.businessintelligence.etl.entity.EtlEdge;
import ai.businessintelligence.etl.entity.EtlNode;
import ai.businessintelligence.etl.entity.EtlPipeline;
import ai.businessintelligence.etl.entity.EtlTaskRun;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EtlServiceTest {

    private static final String JDBC_URL = "jdbc:h2:mem:etltest;DB_CLOSE_DELAY=-1";

    @Mock private EtlDao etlDao;
    @Mock private EtlNodeDao etlNodeDao;
    @Mock private EtlEdgeDao etlEdgeDao;
    @Mock private EtlTaskRunDao etlTaskRunDao;
    @Mock private DataSourceDao dataSourceDao;
    @Mock private DataSourceTypeDao dataSourceTypeDao;
    @InjectMocks private DataSourceService dataSourceService;

    private EtlService etlService;

    @BeforeEach
    void setUp() throws Exception {
        etlService = new EtlService();
        ReflectionTestUtils.setField(etlService, "etlDao", etlDao);
        ReflectionTestUtils.setField(etlService, "etlNodeDao", etlNodeDao);
        ReflectionTestUtils.setField(etlService, "etlEdgeDao", etlEdgeDao);
        ReflectionTestUtils.setField(etlService, "etlTaskRunDao", etlTaskRunDao);
        ReflectionTestUtils.setField(etlService, "dataSourceService", dataSourceService);

        DataSourceType h2 = new DataSourceType();
        h2.setCode("H2");
        h2.setName("H2");
        h2.setDriverClass("org.h2.Driver");
        h2.setUrlTemplate(JDBC_URL);
        when(dataSourceTypeDao.findByCode("H2")).thenReturn(h2);

        DataSourceConfig config = new DataSourceConfig();
        config.setId(1L);
        config.setName("demo-h2");
        config.setTypeCode("H2");
        config.setConnConfigJson("{\"username\":\"sa\",\"password\":\"\"}");
        when(dataSourceDao.findById(1L)).thenReturn(config);

        EtlPipeline pipeline = new EtlPipeline();
        pipeline.setId(10L);
        pipeline.setName("demo-pipeline");
        when(etlDao.findById(10L)).thenReturn(pipeline);

        when(etlTaskRunDao.insert(any())).thenReturn(1L);

        try (Connection connection = DriverManager.getConnection(JDBC_URL, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS sales (id INT PRIMARY KEY, Region VARCHAR(64), Revenue DECIMAL(14,2))");
            statement.execute("DELETE FROM sales");
            statement.execute("INSERT INTO sales VALUES (1, 'North', 100.00)");
            statement.execute("INSERT INTO sales VALUES (2, 'South', 50.00)");
            statement.execute("INSERT INTO sales VALUES (3, 'South', 25.00)");
        }
    }

    @AfterEach
    void tearDown() {
        dataSourceService.evictAll();
    }

    private EtlNode node(String id, String type, String configJson) {
        EtlNode node = new EtlNode();
        node.setPipelineId(10L);
        node.setNodeId(id);
        node.setType(type);
        node.setConfigJson(configJson);
        return node;
    }

    private EtlEdge edge(String source, String target) {
        EtlEdge edge = new EtlEdge();
        edge.setPipelineId(10L);
        edge.setSourceNodeId(source);
        edge.setTargetNodeId(target);
        return edge;
    }

    @Test
    @DisplayName("端到端执行 DAG：按拓扑顺序跑真实 SQL 并落库成功状态")
    void executesDagAndPersistsSuccess() {
        when(etlNodeDao.findByPipelineId(10L)).thenReturn(List.of(
            node("load", "load", "{\"type\":\"load\",\"sql\":\"SELECT Region, SUM(Revenue) AS total FROM sales GROUP BY Region\"}"),
            node("source", "source", "{\"type\":\"source\",\"dataSourceId\":1,\"sql\":\"SELECT * FROM sales\"}")));
        when(etlEdgeDao.findByPipelineId(10L)).thenReturn(List.of(edge("source", "load")));

        EtlRunRequest request = new EtlRunRequest();
        request.setDataSourceId(1L);

        EtlTaskRun run = etlService.run(10L, request);

        assertThat(run.getStatus()).isEqualTo(1);
        assertThat(run.getId()).isEqualTo(1L);
        assertThat(run.getFinishedAt()).isNotNull();
        assertThat(run.getLog()).contains("[source]").contains("[load]").contains("3 行");
        assertThat(run.getLog().indexOf("[source]")).isLessThan(run.getLog().indexOf("[load]"));
        assertThat(run.getErrorMessage()).isNull();
        verify(etlTaskRunDao).update(any(EtlTaskRun.class));
        verify(etlDao).updateRunState(eq(10L), eq(2), any());
    }

    @Test
    @DisplayName("请求级 dataSourceId 可替代节点未配置的数据源")
    void requestDataSourceFallback() {
        when(etlNodeDao.findByPipelineId(10L)).thenReturn(List.of(
            node("only", "source", "{\"type\":\"source\",\"sql\":\"SELECT COUNT(*) FROM sales\"}")));
        when(etlEdgeDao.findByPipelineId(10L)).thenReturn(List.of());

        EtlRunRequest request = new EtlRunRequest();
        request.setDataSourceId(1L);

        EtlTaskRun run = etlService.run(10L, request);

        assertThat(run.getStatus()).isEqualTo(1);
        assertThat(run.getLog()).contains("1 行");
    }

    @Test
    @DisplayName("DAG 成环时执行失败并回写错误信息")
    void failsOnCycle() {
        when(etlNodeDao.findByPipelineId(10L)).thenReturn(List.of(
            node("a", "transform", "{\"sql\":\"SELECT * FROM sales\"}"),
            node("b", "transform", "{\"sql\":\"SELECT * FROM sales\"}")));
        when(etlEdgeDao.findByPipelineId(10L)).thenReturn(List.of(edge("a", "b"), edge("b", "a")));

        EtlTaskRun run = etlService.run(10L, new EtlRunRequest());

        assertThat(run.getStatus()).isEqualTo(2);
        assertThat(run.getErrorMessage()).contains("环");
        verify(etlDao).updateRunState(eq(10L), eq(3), any());
    }

    @Test
    @DisplayName("节点未绑定数据源时执行失败")
    void failsWhenDataSourceMissing() {
        when(etlNodeDao.findByPipelineId(10L)).thenReturn(List.of(
            node("source", "source", "{\"type\":\"source\",\"sql\":\"SELECT * FROM sales\"}")));
        when(etlEdgeDao.findByPipelineId(10L)).thenReturn(List.of());

        EtlTaskRun run = etlService.run(10L, null);

        assertThat(run.getStatus()).isEqualTo(2);
        assertThat(run.getErrorMessage()).contains("未绑定数据源");
    }

    @Test
    @DisplayName("未配置 SQL 的节点被跳过")
    void skipsNodeWithoutSql() {
        when(etlNodeDao.findByPipelineId(10L)).thenReturn(List.of(
            node("noop", "load", "{\"type\":\"load\",\"table\":\"result\"}")));
        when(etlEdgeDao.findByPipelineId(10L)).thenReturn(List.of());

        EtlTaskRun run = etlService.run(10L, new EtlRunRequest());

        assertThat(run.getStatus()).isEqualTo(1);
        assertThat(run.getLog()).contains("跳过");
    }

    @Test
    @DisplayName("管道无节点时执行失败")
    void failsWhenNoNodes() {
        when(etlNodeDao.findByPipelineId(10L)).thenReturn(List.of());
        when(etlEdgeDao.findByPipelineId(10L)).thenReturn(List.of());

        EtlTaskRun run = etlService.run(10L, new EtlRunRequest());

        assertThat(run.getStatus()).isEqualTo(2);
        assertThat(run.getErrorMessage()).contains("未配置任何节点");
        verify(etlTaskRunDao).update(any(EtlTaskRun.class));
    }

    @Test
    @DisplayName("管道不存在时抛异常且不落库")
    void rejectsUnknownPipeline() {
        assertThatThrownBy(() -> etlService.run(999L, new EtlRunRequest()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("管道不存在");
        verify(etlTaskRunDao, never()).insert(any());
    }

    @Test
    @DisplayName("运行历史透传 DAO 结果")
    void listsHistory() {
        EtlTaskRun existing = new EtlTaskRun();
        existing.setId(5L);
        when(etlTaskRunDao.findByPipelineId(10L)).thenReturn(List.of(existing));

        assertThat(etlService.history(10L)).containsExactly(existing);
    }
}
