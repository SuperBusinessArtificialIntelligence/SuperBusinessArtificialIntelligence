package ai.businessintelligence.system.dao;

import ai.businessintelligence.system.entity.BackupRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class BackupDao {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RowMapper<BackupRecord> rowMapper = new BeanPropertyRowMapper<>(BackupRecord.class);

    public List<BackupRecord> findAll() {
        return jdbcTemplate.query("SELECT * FROM t_system_backup ORDER BY id DESC", rowMapper);
    }

    public int insert(BackupRecord t) {
        return jdbcTemplate.update("INSERT INTO t_system_backup(type,status,file_path,file_size,created_by) VALUES(?,?,?,?,?)",
            t.getType(), t.getStatus(), t.getFilePath(), t.getFileSize(), t.getCreatedBy());
    }

}
