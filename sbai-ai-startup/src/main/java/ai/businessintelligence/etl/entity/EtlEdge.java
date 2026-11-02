package ai.businessintelligence.etl.entity;

import lombok.Data;

@Data
public class EtlEdge {
    private Long id;
    private Long pipelineId;
    private String edgeId;
    private String sourceNodeId;
    private String targetNodeId;
}
