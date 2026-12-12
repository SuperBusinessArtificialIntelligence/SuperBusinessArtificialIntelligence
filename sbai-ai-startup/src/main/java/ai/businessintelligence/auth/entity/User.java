package ai.businessintelligence.auth.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class User {
    private Long id;
    private String username;
    /** 只允许反序列化（登录/注册请求体），永不序列化输出，避免 bcrypt 哈希随响应泄露 */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String displayName;
    private String email;
    private String phone;
    private String avatar;
    private Integer status;
    /** 所属租户（NULL 视为默认租户 1） */
    private Long tenantId;
    private Integer mfaEnabled;
    private LocalDateTime pwdExpireAt;
    private Integer loginFailCount;
    /** 锁定截止时间（登录防爆破，超过阈值后禁止登录直至到期） */
    private LocalDateTime lockedUntil;
    private LocalDateTime lastLoginAt;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
