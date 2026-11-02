package ai.businessintelligence.etl.service;

import ai.businessintelligence.datasource.dto.SqlExecuteRequest;
import ai.businessintelligence.datasource.entity.QueryResult;
import ai.businessintelligence.datasource.service.DataSourceService;
import ai.businessintelligence.etl.dao.EtlDao;
import ai.businessintelligence.etl.dao.EtlEdgeDao;
import ai.businessintelligence.etl.dao.EtlNodeDao;
import ai.businessintelligence.etl.dao.EtlTaskRunDao;
import ai.businessintelligence.etl.dto.EtlNodeConfig;
import ai.businessintelligence.etl.dto.EtlRunRequest;
import ai.businessintelligence.etl.entity.EtlEdge;
import ai.businessintelligence.etl.entity.EtlNode;
import ai.businessintelligence.etl.entity.EtlPipeline;
import ai.businessintelligence.etl.entity.EtlTaskRun;
import ai.businessintelligence.etl.support.EtlDagSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class EtlService {

    private static final Logger log = LoggerFactory.getLogger(EtlService.class);

    private static final int PIPELINE_RUNNING = 1;
    private static final int PIPELINE_SUCCESS = 2;
    private static final int PIPELINE_FAILED = 3;
    private static final int RUN_RUNNING = 0;
    private static final int RUN_SUCCESS = 1;
    private static final int RUN_FAILED = 2;

    @Autowired private EtlDao etlDao;
    @Autowired private EtlNodeDao etlNodeDao;
    @Autowired private EtlEdgeDao etlEdgeDao;
    @Autowired private EtlTaskRunDao etlTaskRunDao;
    @Autowired private DataSourceService dataSourceService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<EtlPipeline> list() {
        return etlDao.findAll();
    }

    public EtlPipeline get(Long id) {
        return require(id);
    }

    public EtlPipeline create(EtlPipeline pipeline) {
        if (pipeline == null || pipeline.getName() == null || pipeline.getName().isBlank()) {
            throw new IllegalArgumentException("管道名称不能为空");
        }
        Long id = etlDao.insert(pipeline);
        if (id != null) {
            pipeline.setId(id);
        }
        return pipeline;
    }

    public EtlPipeline update(EtlPipeline pipeline) {
        if (pipeline.getId() == null) {
            throw new IllegalArgumentException("缺少管道 ID");
        }
        EtlPipeline existing = require(pipeline.getId());
        if (pipeline.getName() != null) existing.setName(pipeline.getName());
        if (pipeline.getDescription() != null) existing.setDescription(pipeline.getDescription());
        if (pipeline.getDagDefinitionJson() != null) existing.setDagDefinitionJson(pipeline.getDagDefinitionJson());
        if (pipeline.getScheduleCron() != null) existing.setScheduleCron(pipeline.getScheduleCron());
        if (pipeline.getRunMode() != null) existing.setRunMode(pipeline.getRunMode());
        if (pipeline.getUpdatedBy() != null) existing.setUpdatedBy(pipeline.getUpdatedBy());
        etlDao.update(existing);
        return require(pipeline.getId());
    }

    public void delete(Long id) {
        require(id);
        etlDao.delete(id);
    }

    public List<EtlTaskRun> history(Long pipelineId) {
        require(pipelineId);
        return etlTaskRunDao.findByPipelineId(pipelineId);
    }

    /** 调度器回写上次执行时间 */
    public void markScheduledRun(Long pipelineId, LocalDateTime at) {
        EtlPipeline existing = require(pipelineId);
        existing.setLastRunAt(at);
        etlDao.update(existing);
    }

    public EtlTaskRun run(Long pipelineId, EtlRunRequest request) {
        require(pipelineId);
        List<EtlNode> nodes = etlNodeDao.findByPipelineId(pipelineId);
        List<EtlEdge> edges = etlEdgeDao.findByPipelineId(pipelineId);

        EtlTaskRun run = new EtlTaskRun();
        run.setPipelineId(pipelineId);
        run.setStatus(RUN_RUNNING);
        run.setStartedAt(LocalDateTime.now());
        Long runId = etlTaskRunDao.insert(run);
        run.setId(runId);
        etlDao.updateRunState(pipelineId, PIPELINE_RUNNING, run.getStartedAt());

        StringBuilder logBuilder = new StringBuilder();
        try {
            if (nodes.isEmpty()) {
                throw new IllegalStateException("管道未配置任何节点");
            }
            List<EtlNode> ordered = EtlDagSupport.topologicalOrder(nodes, edges);
            int executed = 0;
            for (EtlNode node : ordered) {
                EtlNodeConfig config = parseConfig(node.getConfigJson());
                String sql = config.getSql();
                if (sql == null || sql.isBlank()) {
                    logBuilder.append('[').append(node.getNodeId()).append("] (")
                        .append(node.getType()).append(") 跳过：未配置 SQL\n");
                    continue;
                }
                Long dataSourceId = config.getDataSourceId() != null
                    ? config.getDataSourceId()
                    : (request == null ? null : request.getDataSourceId());
                if (dataSourceId == null) {
                    throw new IllegalArgumentException("节点 " + node.getNodeId() + " 未绑定数据源");
                }
                SqlExecuteRequest execute = new SqlExecuteRequest();
                execute.setDataSourceId(dataSourceId);
                execute.setSql(sql);
                if (request != null && request.getMaxRows() != null) {
                    execute.setMaxRows(request.getMaxRows());
                }
                QueryResult result = dataSourceService.query(execute);
                executed++;
                logBuilder.append('[').append(node.getNodeId()).append("] (")
                    .append(node.getType()).append(") -> ")
                    .append(result.getRowCount()).append(" 行 / ")
                    .append(result.getElapsedMs()).append(" ms");
                if (result.isTruncated()) {
                    logBuilder.append(" (结果已截断)");
                }
                logBuilder.append('\n');
            }
            run.setStatus(RUN_SUCCESS);
            run.setFinishedAt(LocalDateTime.now());
            run.setLog("已执行 " + executed + "/" + ordered.size() + " 个节点\n" + logBuilder);
            etlTaskRunDao.update(run);
            etlDao.updateRunState(pipelineId, PIPELINE_SUCCESS, run.getFinishedAt());
            return run;
        } catch (Exception e) {
            String message = rootMessage(e);
            run.setStatus(RUN_FAILED);
            run.setFinishedAt(LocalDateTime.now());
            run.setLog(logBuilder.toString());
            run.setErrorMessage(message);
            etlTaskRunDao.update(run);
            etlDao.updateRunState(pipelineId, PIPELINE_FAILED, run.getFinishedAt());
            log.warn("ETL 管道执行失败 pipelineId={} : {}", pipelineId, message);
            return run;
        }
    }

    private EtlNodeConfig parseConfig(String json) {
        if (json == null || json.isBlank()) {
            return new EtlNodeConfig();
        }
        try {
            EtlNodeConfig config = objectMapper.readValue(json, EtlNodeConfig.class);
            return config == null ? new EtlNodeConfig() : config;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("节点配置不是合法 JSON：" + e.getOriginalMessage());
        }
    }

    private EtlPipeline require(Long id) {
        EtlPipeline pipeline = etlDao.findById(id);
        if (pipeline == null) {
            throw new IllegalArgumentException("管道不存在：" + id);
        }
        return pipeline;
    }

    private String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank() ? current.getClass().getSimpleName() : message;
    }
}
