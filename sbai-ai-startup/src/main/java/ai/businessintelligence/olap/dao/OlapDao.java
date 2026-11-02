package ai.businessintelligence.olap.dao;

import ai.businessintelligence.olap.entity.CubeDefinition;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class OlapDao {

    private static final String COLUMNS =
        "id, name, description, source_table, data_source_id, dimensions_json, measures_json, "
            + "status, created_by, created_at, updated_by, updated_at, deleted";

    private static final RowMapper<CubeDefinition> MAPPER = OlapDao::map;

    @Autowired private JdbcTemplate jdbcTemplate;

    public List<CubeDefinition> findAll() {
        return jdbcTemplate.query("SELECT " + COLUMNS + " FROM t_olap_cube WHERE deleted=0 ORDER BY id",
            MAPPER);
    }

    public CubeDefinition findById(Long id) {
        List<CubeDefinition> list = jdbcTemplate.query(
            "SELECT " + COLUMNS + " FROM t_olap_cube WHERE id=?", MAPPER, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long insert(CubeDefinition cube) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO t_olap_cube(name, description, source_table, data_source_id, "
                    + "dimensions_json, measures_json, status, created_by) "
                    + "VALUES(?,?,?,?,?,?,?,?)",
                java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, cube.getName());
            ps.setString(2, cube.getDescription());
            ps.setString(3, cube.getSourceTable());
            if (cube.getDataSourceId() == null) {
                ps.setNull(4, java.sql.Types.BIGINT);
            } else {
                ps.setLong(4, cube.getDataSourceId());
            }
            ps.setString(5, cube.getDimensionsJson());
            ps.setString(6, cube.getMeasuresJson());
            ps.setInt(7, cube.getStatus() == null ? 0 : cube.getStatus());
            ps.setString(8, cube.getCreatedBy());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key != null) {
            cube.setId(key.longValue());
        }
        return key == null ? null : key.longValue();
    }

    public int update(CubeDefinition cube) {
        return jdbcTemplate.update(
            "UPDATE t_olap_cube SET name=?, description=?, source_table=?, data_source_id=?, "
                + "dimensions_json=?, measures_json=?, status=? WHERE id=?",
            cube.getName(), cube.getDescription(), cube.getSourceTable(), cube.getDataSourceId(),
            cube.getDimensionsJson(), cube.getMeasuresJson(),
            cube.getStatus() == null ? 0 : cube.getStatus(), cube.getId());
    }

    public int delete(Long id) {
        return jdbcTemplate.update("UPDATE t_olap_cube SET deleted=1 WHERE id=?", id);
    }

    private static CubeDefinition map(ResultSet rs, int rowNum) throws SQLException {
        CubeDefinition cube = new CubeDefinition();
        cube.setId(rs.getLong("id"));
        cube.setName(rs.getString("name"));
        cube.setDescription(rs.getString("description"));
        cube.setSourceTable(rs.getString("source_table"));
        cube.setDataSourceId(nullableLong(rs, "data_source_id"));
        cube.setDimensionsJson(rs.getString("dimensions_json"));
        cube.setMeasuresJson(rs.getString("measures_json"));
        cube.setStatus(nullableInt(rs, "status"));
        cube.setCreatedBy(rs.getString("created_by"));
        cube.setCreatedAt(nullableDateTime(rs, "created_at"));
        cube.setUpdatedBy(rs.getString("updated_by"));
        cube.setUpdatedAt(nullableDateTime(rs, "updated_at"));
        cube.setDeleted(nullableInt(rs, "deleted"));
        return cube;
    }

    private static Long nullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private static LocalDateTime nullableDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
