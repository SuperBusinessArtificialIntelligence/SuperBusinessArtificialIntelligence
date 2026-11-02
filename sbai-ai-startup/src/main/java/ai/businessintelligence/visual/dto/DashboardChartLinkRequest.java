package ai.businessintelligence.visual.dto;

import java.util.List;
import lombok.Data;

@Data
public class DashboardChartLinkRequest {
    private List<Long> chartIds;
}
