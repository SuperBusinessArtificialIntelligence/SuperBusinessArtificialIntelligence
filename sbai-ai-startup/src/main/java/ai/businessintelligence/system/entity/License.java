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
    /** 授权密钥：v1.<payload>.<HMAC-SHA256>，密钥经 {env:SBAI_LICENSE_SECRET} 注入；无密钥视为人工登记（非签名授权） */
    private String licenseKey;
    /** 校验结果说明（不落库）：签名校验失败/过期原因等 */
    private String message;
    /** 签名是否通过校验（不落库） */
    private Boolean signatureVerified;
}
