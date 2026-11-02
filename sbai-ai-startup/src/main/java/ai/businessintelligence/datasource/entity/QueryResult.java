package ai.businessintelligence.datasource.entity;

import java.util.List;
import lombok.Data;

@Data
public class QueryResult {
    private List<QueryColumn> columns;
    private List<List<Object>> rows;
    private long rowCount;
    private boolean truncated;
    private long elapsedMs;
    private String sql;

    public QueryResult() {}

    public QueryResult(List<QueryColumn> columns, List<List<Object>> rows, long rowCount,
                       boolean truncated, long elapsedMs, String sql) {
        this.columns = columns;
        this.rows = rows;
        this.rowCount = rowCount;
        this.truncated = truncated;
        this.elapsedMs = elapsedMs;
        this.sql = sql;
    }
}
