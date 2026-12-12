package ai.businessintelligence.visual.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import lombok.Data;

/** 允许未知字段（datasetId 等扩展键由服务层单独解析） */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class ChartDatasetConfig {
    private String table;
    private String tableName;
    private List<String> fields;
    private List<String> dimensions;
    private List<String> metrics;
    private List<ChartFilter> filters;
    private List<ChartFilter> having;
    private String timeColumn;
    private String timeGrain;
    private String orderBy;
    private Integer limit;
    /**
     * 虚拟数据集 SQL（对齐 Superset Virtual Dataset）：设置后 FROM 子句以子查询包装；
     * 由 ChartService 在解析 datasetId 后注入（已过 SqlGuard 校验），非用户直传字段。
     */
    private String virtualDatasetSql;
}
