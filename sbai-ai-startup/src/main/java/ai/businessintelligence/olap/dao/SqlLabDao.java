package ai.businessintelligence.olap.dao;

import ai.businessintelligence.olap.entity.SavedQuery;
import ai.businessintelligence.olap.entity.SqlHistory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SqlLabDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<SqlHistory> historyMapper = new BeanPropertyRowMapper<>(SqlHistory.class);
    private final RowMapper<SavedQuery> savedMapper = new BeanPropertyRowMapper<>(SavedQuery.class);

    public void insertHistory(SqlHistory history) {
        jdbcTemplate.update(
            "INSERT INTO t_sql_history(user_id,username,datasource_id,sql_text,status,duration_ms,row_count) VALUES(?,?,?,?,?,?,?)",
            history.getUserId(), history.getUsername(), history.getDatasourceId(),
            history.getSqlText(), history.getStatus(),
            history.getDurationMs() == null ? 0 : history.getDurationMs(),
            history.getRowCount() == null ? 0 : history.getRowCount());
    }

    /** 历史：仅本人；管理员走 findHistoryAll */
    public List<SqlHistory> findHistory(Long userId, Long datasourceId, String keyword, int limit) {
        StringBuilder query = new StringBuilder("SELECT * FROM t_sql_history WHERE user_id=?");
        java.util.List<Object> params = new java.util.ArrayList<>(List.of(userId));
        if (datasourceId != null) {
            query.append(" AND datasource_id=?");
            params.add(datasourceId);
        }
        if (keyword != null && !keyword.isBlank()) {
            query.append(" AND sql_text LIKE ?");
            params.add("%" + keyword.replace("%", "\\%") + "%");
        }
        query.append(" ORDER BY id DESC LIMIT ").append(Math.max(1, Math.min(limit, 200)));
        return jdbcTemplate.query(query.toString(), historyMapper, params.toArray());
    }

    public List<SqlHistory> findHistoryAll(Long datasourceId, String keyword, int limit) {
        StringBuilder query = new StringBuilder("SELECT * FROM t_sql_history WHERE 1=1");
        java.util.List<Object> params = new java.util.ArrayList<>();
        if (datasourceId != null) {
            query.append(" AND datasource_id=?");
            params.add(datasourceId);
        }
        if (keyword != null && !keyword.isBlank()) {
            query.append(" AND sql_text LIKE ?");
            params.add("%" + keyword.replace("%", "\\%") + "%");
        }
        query.append(" ORDER BY id DESC LIMIT ").append(Math.max(1, Math.min(limit, 200)));
        return jdbcTemplate.query(query.toString(), historyMapper, params.toArray());
    }

    public List<SavedQuery> findSaved(Long userId) {
        return jdbcTemplate.query("SELECT * FROM t_saved_query WHERE user_id=? ORDER BY name", savedMapper, userId);
    }

    public void upsertSaved(SavedQuery saved) {
        int updated = jdbcTemplate.update(
            "UPDATE t_saved_query SET datasource_id=?, sql_text=? WHERE user_id=? AND name=?",
            saved.getDatasourceId(), saved.getSqlText(), saved.getUserId(), saved.getName());
        if (updated == 0) {
            jdbcTemplate.update(
                "INSERT INTO t_saved_query(user_id,name,datasource_id,sql_text) VALUES(?,?,?,?)",
                saved.getUserId(), saved.getName(), saved.getDatasourceId(), saved.getSqlText());
        }
    }

    public int deleteSaved(Long userId, Long id) {
        return jdbcTemplate.update("DELETE FROM t_saved_query WHERE id=? AND user_id=?", id, userId);
    }
}
