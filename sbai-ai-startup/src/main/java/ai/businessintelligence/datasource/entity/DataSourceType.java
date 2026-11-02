package ai.businessintelligence.datasource.entity;

import lombok.Data;

@Data
public class DataSourceType {
    private Long id;
    private String code;
    private String name;
    private String category;
    private String version;
    private String driverClass;
    private Integer defaultPort;
    private String urlTemplate;
    private String description;
    private Integer deleted;
}
