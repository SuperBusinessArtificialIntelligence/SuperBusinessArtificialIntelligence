package ai.businessintelligence.report.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ReportTemplate {
    private Long id;
    private String category;
    private String nameKey;
    private String name;
    private String contentHtml;
    private String styleTemplate;
    private String pageSize;
    private String orientation;
    private Integer marginTop;
    private Integer marginBottom;
    private Integer marginLeft;
    private Integer marginRight;
    private String headerText;
    private String footerText;
    private Integer isSystem;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
