package ai.businessintelligence.datasource.entity;

import lombok.Data;

@Data
public class QueryColumn {
    private String name;
    private String label;
    private String type;

    public QueryColumn() {}

    public QueryColumn(String name, String label, String type) {
        this.name = name;
        this.label = label;
        this.type = type;
    }
}
