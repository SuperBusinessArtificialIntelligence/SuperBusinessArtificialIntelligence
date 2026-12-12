package ai.businessintelligence.datasource.dto;

import lombok.Data;

@Data
public class SqlExecuteRequest {
    private Long dataSourceId;
    private String sql;
    private Integer maxRows;
    private Integer timeoutSeconds;
    private Boolean allowDml;
    /** 缓存开关：null=跟随全局配置；false=本次强制回源（如强制刷新） */
    private Boolean cacheable;
}
