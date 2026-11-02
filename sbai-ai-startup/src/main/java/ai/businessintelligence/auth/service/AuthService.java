package ai.businessintelligence.auth.service;

import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.auth.entity.Role;
import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.dao.RoleDao;
import ai.businessintelligence.config.JwtProvider;
import ai.businessintelligence.config.TokenDenylist;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {
    @Autowired private UserDao userDao;
    @Autowired private RoleDao roleDao;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtProvider jwtProvider;
    @Autowired private TokenDenylist tokenDenylist;

    public Map<String,Object> login(String username, String password) {
        User user = userDao.findByUsername(username);
        if (user == null) throw new RuntimeException("User not found");
        if (!passwordEncoder.matches(password, user.getPassword())) throw new RuntimeException("Invalid password");
        List<Role> roles = roleDao.findByUserId(user.getId());
        String token = jwtProvider.generateToken(user.getId(), user.getUsername(), roles.stream().map(Role::getCode).collect(java.util.stream.Collectors.toList()));
        java.util.Map<String,Object> result = new java.util.HashMap<>();
        result.put("token", token);
        result.put("user", user);
        return result;
    }
    public User register(User user) { user.setPassword(passwordEncoder.encode(user.getPassword())); user.setStatus(1); userDao.insert(user); return user; }
    public String refreshToken(String token) {
        if (tokenDenylist.isRevoked(token)) {
            throw new org.springframework.security.authentication.BadCredentialsException("Token 已登出，需重新登录");
        }
        Long userId = jwtProvider.getUserIdFromToken(token); String username = jwtProvider.getUsernameFromToken(token); return jwtProvider.generateToken(userId, username, java.util.Arrays.asList("ROLE_USER"));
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
}
