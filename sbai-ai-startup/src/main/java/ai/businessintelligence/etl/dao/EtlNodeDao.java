package ai.businessintelligence.etl.dao;

import ai.businessintelligence.etl.entity.EtlNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class EtlNodeDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<EtlNode> findByPipelineId(Long pipelineId) { return jdbcTemplate.query("SELECT * FROM t_etl_node WHERE pipeline_id=?", new BeanPropertyRowMapper<>(EtlNode.class), pipelineId); }
    public int insert(EtlNode n) { return jdbcTemplate.update("INSERT INTO t_etl_node(pipeline_id,node_id,type,config_json,position_json) VALUES(?,?,?,?,?)", n.getPipelineId(), n.getNodeId(), n.getType(), n.getConfigJson(), n.getPositionJson()); }
    public int deleteByPipelineId(Long pipelineId) { return jdbcTemplate.update("DELETE FROM t_etl_node WHERE pipeline_id=?", pipelineId); }
}
