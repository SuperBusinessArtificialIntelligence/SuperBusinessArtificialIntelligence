package ai.businessintelligence.monitor.entity;

import lombok.Data;

@Data
public class ClusterNode {
    private String nodeId;
    private String host;
    private Integer port;
    private String role;
    private String status;
    private Long uptime;
    private Long memoryUsed;
    private Long memoryTotal;
}
