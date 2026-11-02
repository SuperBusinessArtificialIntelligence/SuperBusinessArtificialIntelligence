package ai.businessintelligence.governance.dao;

import ai.businessintelligence.governance.entity.MetadataTable;
import ai.businessintelligence.governance.entity.MetadataColumn;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class MetadataDao {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<MetadataTable> findAll() { return jdbcTemplate.query("SELECT * FROM t_governance_metadata_table WHERE deleted=0", new BeanPropertyRowMapper<>(MetadataTable.class)); }
    public List<MetadataTable> search(String kw) { String l = "%" + kw + "%"; return jdbcTemplate.query("SELECT * FROM t_governance_metadata_table WHERE deleted=0 AND (table_name LIKE ? OR table_comment LIKE ?)", new BeanPropertyRowMapper<>(MetadataTable.class), l, l); }
    public MetadataTable findById(Long id) { List<MetadataTable> list = jdbcTemplate.query("SELECT * FROM t_governance_metadata_table WHERE id=? AND deleted=0", new BeanPropertyRowMapper<>(MetadataTable.class), id); return list.isEmpty() ? null : list.get(0); }
    public MetadataTable findByTableName(String schemaName, String tableName) { List<MetadataTable> list = jdbcTemplate.query("SELECT * FROM t_governance_metadata_table WHERE schema_name=? AND table_name=? AND deleted=0", new BeanPropertyRowMapper<>(MetadataTable.class), schemaName, tableName); return list.isEmpty() ? null : list.get(0); }
    public int insert(MetadataTable t) { return jdbcTemplate.update("INSERT INTO t_governance_metadata_table(datasource_id,schema_name,table_name,table_comment,table_type,created_by) VALUES(?,?,?,?,?,?)", t.getDatasourceId(), t.getSchemaName(), t.getTableName(), t.getTableComment(), t.getTableType(), t.getCreatedBy()); }
    public int updateSyncStatus(Long id, Integer s) { return jdbcTemplate.update("UPDATE t_governance_metadata_table SET sync_status=?,last_sync_at=NOW() WHERE id=?", s, id); }
    public List<MetadataColumn> findColumnsByTableId(Long tableId) { return jdbcTemplate.query("SELECT * FROM t_governance_metadata_column WHERE table_id=? AND deleted=0 ORDER BY ordinal_position", new BeanPropertyRowMapper<>(MetadataColumn.class), tableId); }
    public int insertColumn(MetadataColumn c) { return jdbcTemplate.update("INSERT INTO t_governance_metadata_column(table_id,column_name,column_type,column_comment,nullable,primary_key,default_value,ordinal_position) VALUES(?,?,?,?,?,?,?,?)", c.getTableId(), c.getColumnName(), c.getColumnType(), c.getColumnComment(), c.getNullable(), c.getPrimaryKey(), c.getDefaultValue(), c.getOrdinalPosition()); }
    public int deleteColumnsByTableId(Long tableId) { return jdbcTemplate.update("DELETE FROM t_governance_metadata_column WHERE table_id=?", tableId); }
}
