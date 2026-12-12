package ai.businessintelligence.auth.service;

import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.auth.entity.Role;
import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.dao.RoleDao;
import ai.businessintelligence.config.JwtProvider;
import ai.businessintelligence.config.TokenDenylist;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {
    @Autowired private UserDao userDao;
    @Autowired private RoleDao roleDao;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtProvider jwtProvider;
    @Autowired private TokenDenylist tokenDenylist;

    // 登录防爆破：失败阈值与锁定时长（{env:VAR} 注入；单元测试未注入时为 null → 不启用锁定）
    @Value("${sbai.security.login.max-fail-attempts:5}")
    private Integer maxFailAttempts;
    @Value("${sbai.security.login.lock-minutes:15}")
    private Integer lockMinutes;
    // 开放注册治理：open（默认，兼容演示）/ invite-code（需邀请码）/ closed（关闭注册）
    @Value("${sbai.security.registration.mode:open}")
    private String registrationMode;
    @Value("${sbai.security.registration.invite-code:}")
    private String registrationInviteCode;
    @Value("${sbai.security.registration.default-role:ROLE_USER}")
    private String registrationDefaultRole;

    public Map<String,Object> login(String username, String password) {
        User user = userDao.findByUsername(username);
        // 不区分"用户不存在/密码错误"，避免账号枚举
        if (user == null) throw new BadCredentialsException("用户名或密码错误");
        if (isDisabled(user)) throw new BadCredentialsException("账号已被禁用，请联系管理员");
        LocalDateTime now = LocalDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new BadCredentialsException("账号已锁定，请稍后再试或联系管理员解锁");
        }
        if (user.getPwdExpireAt() != null && user.getPwdExpireAt().isBefore(now)) {
            throw new BadCredentialsException("密码已过期，请联系管理员重置");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            handleLoginFailure(user);
        }
        // 登录成功：清零失败计数、解除锁定、记录最后登录时间
        userDao.recordLoginSuccess(user.getId());
        return buildAuthPayload(user);
    }

    /** 防爆破：失败计数 +1，达到阈值锁定账号 lock-minutes 分钟 */
    private void handleLoginFailure(User user) {
        int fails = (user.getLoginFailCount() == null ? 0 : user.getLoginFailCount()) + 1;
        userDao.updateLoginFailCount(user.getId(), fails);
        if (maxFailAttempts != null && maxFailAttempts > 0 && fails >= maxFailAttempts) {
            int minutes = lockMinutes == null ? 15 : lockMinutes;
            userDao.lock(user.getId(), LocalDateTime.now().plusMinutes(minutes));
            throw new BadCredentialsException("失败次数过多，账号已锁定 " + minutes + " 分钟");
        }
        throw new BadCredentialsException("用户名或密码错误");
    }

    /**
     * 注册治理：open（开放）/ invite-code（须携带有效邀请码）/ closed（关闭注册，仅管理员创建账号）。
     * 注册成功即赋予默认角色（ROLE_USER），保证登录后 token 携带角色。
     */
    public User register(User user, String inviteCode) {
        if ("closed".equalsIgnoreCase(registrationMode)) {
            throw new BadCredentialsException("注册已关闭，请联系管理员开通账号");
        }
        if ("invite-code".equalsIgnoreCase(registrationMode)) {
            if (registrationInviteCode == null || registrationInviteCode.isBlank()
                    || inviteCode == null || !registrationInviteCode.equals(inviteCode)) {
                throw new BadCredentialsException("注册需要有效的邀请码");
            }
        }
        if (user.getUsername() == null || user.getUsername().isBlank()
                || user.getPassword() == null || user.getPassword().isBlank()) {
            throw new BadCredentialsException("用户名和密码不能为空");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus(1);
        userDao.insert(user);
        userDao.assignDefaultRole(user.getId(), registrationDefaultRole == null ? "ROLE_USER" : registrationDefaultRole);
        return user;
    }
public Map<String,Object> refreshToken(String token) {
        if (tokenDenylist.isRevoked(token)) {
            throw new BadCredentialsException("Token 已登出，需重新登录");
        }
        Long userId = jwtProvider.getUserIdFromToken(token);
        String username = jwtProvider.getUsernameFromToken(token);
        User user = userDao.findById(userId);
        if (user == null || isDisabled(user)) {
            throw new BadCredentialsException("用户不存在或已禁用，请重新登录");
        }
        // 从数据库重取当前角色：修复原实现硬编码 ROLE_USER 导致刷新后管理员掉权
        return buildAuthPayload(user, username);
    }

    /** 登出：把该 token 加入吊销名单，使其在到期前即刻失效（原来为空实现） */
    public void logout(String token) {
        io.jsonwebtoken.Claims claims = jwtProvider.parseClaims(token);
        if (claims == null) return; // 已过期/伪造的 token 无需吊销
        long expireAt = claims.getExpiration() == null
                ? System.currentTimeMillis() + 60_000L
                : claims.getExpiration().getTime();
        tokenDenylist.revoke(token, expireAt);
    }

    /**
     * 组装认证载荷：对齐前端 stores/auth.js 的字段契约
     * （token/refreshToken/userId/username/displayName/roles/permissions），
     * 修复"登录不返回 roles/permissions、前端权限形同虚设"。permissions 当前以角色编码承载，
     * 细粒度权限（t_role_permission）接入后在此替换。
     */
    private Map<String,Object> buildAuthPayload(User user) {
        return buildAuthPayload(user, user.getUsername());
    }

    private Map<String,Object> buildAuthPayload(User user, String username) {
        List<String> roles = roleDao.findByUserId(user.getId()).stream()
                .map(Role::getCode).collect(java.util.stream.Collectors.toList());
        String token = jwtProvider.generateToken(user.getId(), username, roles);
        java.util.Map<String,Object> result = new java.util.HashMap<>();
        result.put("token", token);
        result.put("refreshToken", token);
        result.put("userId", user.getId());
        result.put("username", username);
        result.put("displayName", user.getDisplayName() == null ? username : user.getDisplayName());
        result.put("user", user);
        result.put("roles", roles);
        result.put("permissions", roles);
        return result;
    }

    private boolean isDisabled(User user) {
        return (user.getDeleted() != null && user.getDeleted() == 1)
                || (user.getStatus() != null && user.getStatus() != 1);
    }
}
