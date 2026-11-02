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
    private Integer mfaEnabled;
    private LocalDateTime pwdExpireAt;
    private Integer loginFailCount;
    private LocalDateTime lastLoginAt;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
