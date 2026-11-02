package ai.businessintelligence.system.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class Tenant {
    private Long id;
    private String tenantCode;
    private String tenantName;
    private String packageId;
    private Integer status;
    private Integer maxUsers;
    private Integer maxDatasources;
    private Integer maxStorageGb;
    private LocalDateTime expireDate;
    private String themeConfigJson;
    private String contactName;
    private String contactPhone;
    private String contactEmail;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
