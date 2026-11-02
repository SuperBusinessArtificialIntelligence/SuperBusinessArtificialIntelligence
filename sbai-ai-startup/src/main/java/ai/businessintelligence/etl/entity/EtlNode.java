package ai.businessintelligence.etl.entity;

import lombok.Data;

@Data
public class EtlNode {
    private Long id;
    private Long pipelineId;
    private String nodeId;
    private String type;
    private String configJson;
    private String positionJson;
}
