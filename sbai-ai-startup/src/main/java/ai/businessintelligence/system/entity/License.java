package ai.businessintelligence.system.entity;

import java.time.LocalDate;
import lombok.Data;

@Data
public class License {
    private Long id;
    private String edition;
    private String issuedTo;
    private LocalDate issuedAt;
    private LocalDate expiry;
    private Integer active;
}
