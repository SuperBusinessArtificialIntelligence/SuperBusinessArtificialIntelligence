package ai.businessintelligence.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    private static final Logger log = LoggerFactory.getLogger(JwtProvider.class);

    @Value("${jwt.secret:}") private String secret;
    @Value("${jwt.expiration:86400000}") private long expiration;

    private SecretKey key;
    private boolean ephemeralKey;

    @PostConstruct
    public void init() {
        if (secret == null || secret.isBlank()) {
            byte[] random = new byte[32];
            new SecureRandom().nextBytes(random);
            this.key = Keys.hmacShaKeyFor(random);
            this.ephemeralKey = true;
            log.warn("未配置 jwt.secret，已生成一次性随机密钥：重启后所有 JWT 将失效。生产环境请注入环境变量 JWT_SECRET。");
        } else {
            this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            this.ephemeralKey = false;
        }
    }

    public String generateToken(Long userId, String username, List<String> roles) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("roles", roles == null ? Collections.emptyList() : roles)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }

    public Long getUserIdFromToken(String token) {
        return Long.parseLong(getClaims(token).getSubject());
    }

    public String getUsernameFromToken(String token) {
        return getClaims(token).get("username", String.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> getRolesFromToken(String token) {
        return getRolesFromToken(getClaims(token));
    }

    @SuppressWarnings("unchecked")
    public List<String> getRolesFromToken(Claims claims) {
        List<String> roles = claims.get("roles", List.class);
        return roles == null ? Collections.emptyList() : roles;
    }

    public boolean validateToken(String token) {
        return parseClaims(token) != null;
    }

    public boolean isEphemeralKey() {
        return ephemeralKey;
    }

    public Claims parseClaims(String token) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (Exception e) {
            return null;
        }
    }

    private Claims getClaims(String token) {
        Claims claims = parseClaims(token);
        if (claims == null) {
            throw new IllegalArgumentException("无效的 JWT token");
        }
        return claims;
    }
}
