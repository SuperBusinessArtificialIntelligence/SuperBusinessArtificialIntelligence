package ai.businessintelligence.report.entity;

import lombok.Data;

@Data
public class ReportExportRequest {
    private Long reportId;
    private String format;
    private String parameters;
}
