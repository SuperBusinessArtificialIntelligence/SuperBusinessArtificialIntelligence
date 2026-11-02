package ai.businessintelligence.etl.dao;

import ai.businessintelligence.etl.entity.EtlEdge;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class EtlEdgeDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<EtlEdge> findByPipelineId(Long pipelineId) { return jdbcTemplate.query("SELECT * FROM t_etl_edge WHERE pipeline_id=?", new BeanPropertyRowMapper<>(EtlEdge.class), pipelineId); }
    public int insert(EtlEdge e) { return jdbcTemplate.update("INSERT INTO t_etl_edge(pipeline_id,edge_id,source_node_id,target_node_id) VALUES(?,?,?,?)", e.getPipelineId(), e.getEdgeId(), e.getSourceNodeId(), e.getTargetNodeId()); }
    public int deleteByPipelineId(Long pipelineId) { return jdbcTemplate.update("DELETE FROM t_etl_edge WHERE pipeline_id=?", pipelineId); }
}
