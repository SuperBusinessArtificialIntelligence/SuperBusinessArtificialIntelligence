package ai.businessintelligence.auth.service;

import ai.businessintelligence.auth.dao.UserDao;
import ai.businessintelligence.auth.entity.User;
import ai.businessintelligence.auth.dao.RoleDao;
import ai.businessintelligence.config.JwtProvider;
import ai.businessintelligence.system.service.SystemConfigService;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.naming.Context;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * SSO 联调实现：LDAP Bind、OAuth2/OIDC 授权码、SAML SP 元数据。
 * 全部配置读写走 t_system_config，与前端 Sso.vue / Config.vue 对齐。
 */
@Service
public class SsoService {

    private static final Logger log = LoggerFactory.getLogger(SsoService.class);

    @Autowired private SystemConfigService configService;
    @Autowired private UserDao userDao;
    @Autowired private RoleDao roleDao;
    @Autowired private JwtProvider jwtProvider;
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private final RestClient restClient = RestClient.create();

    public Map<String, Object> status() {
        Map<String, Object> out = new HashMap<>();
        out.put("ldapEnabled", "true".equalsIgnoreCase(cfg("ldap.enabled")));
        out.put("ldapUrl", cfg("ldap.url"));
        out.put("oauthConfigured", notBlank(cfg("oauth.authorizationUrl")) && notBlank(cfg("oauth.tokenUrl")) && notBlank(cfg("oauth.clientId")));
        out.put("oauthAuthorizationUrl", cfg("oauth.authorizationUrl"));
        out.put("oauthRedirectUri", cfg("oauth.redirectUri"));
        out.put("samlEntityId", cfg("saml.entityId"));
        out.put("samlConfigured", notBlank(cfg("saml.entityId")) && notBlank(cfg("saml.ssoUrl")));
        return out;
    }

    /** LDAP 连通性与 Bind 测试（不落库密码） */
    public Map<String, Object> testLdap(String url, String baseDn, String bindDn, String bindPassword) {
        long start = System.currentTimeMillis();
        String effectiveUrl = firstNonBlank(url, cfg("ldap.url"));
        String effectiveBase = firstNonBlank(baseDn, cfg("ldap.baseDn"));
        if (!notBlank(effectiveUrl)) {
            return Map.of("ok", false, "message", "未配置 LDAP URL", "elapsedMs", 0);
        }
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, effectiveUrl);
        env.put(Context.REFERRAL, "ignore");
        env.put("com.sun.jndi.ldap.connect.timeout", "5000");
        env.put("com.sun.jndi.ldap.read.timeout", "5000");
        String principal = notBlank(bindDn) ? bindDn : (notBlank(effectiveBase) ? effectiveBase : effectiveUrl);
        env.put(Context.SECURITY_PRINCIPAL, principal);
        env.put(Context.SECURITY_CREDENTIALS, bindPassword == null ? "" : bindPassword);
        DirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            if (notBlank(effectiveBase)) {
                try {
                    ctx.getAttributes(effectiveBase, new String[]{"dn"});
                } catch (Exception ignored) {
                    // Base DN 查询失败不影响 Bind 成功结论
                }
            }
            return Map.of("ok", true, "message", "LDAP Bind 成功",
                "providerUrl", effectiveUrl, "elapsedMs", System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.warn("LDAP test failed: {}", e.getMessage());
            return Map.of("ok", false, "message", "LDAP Bind 失败：" + rootMessage(e),
                "providerUrl", effectiveUrl, "elapsedMs", System.currentTimeMillis() - start);
        } finally {
            if (ctx != null) {
                try {
                    ctx.close();
                } catch (Exception ignored) {
                    // ignore close errors
                }
            }
        }
    }

    /** 用户 DN 模板 Bind（目录用户登录联调） */
    public Map<String, Object> loginWithLdap(String username, String password) {
        if (!"true".equalsIgnoreCase(cfg("ldap.enabled"))) {
            return Map.of("ok", false, "message", "LDAP 登录未启用");
        }
        String url = cfg("ldap.url");
        String pattern = firstNonBlank(cfg("ldap.userDnPattern"), "uid={0},ou=people");
        if (!notBlank(url) || !notBlank(username) || !notBlank(password)) {
            return Map.of("ok", false, "message", "LDAP 配置或凭证不完整");
        }
        String userDn = pattern.replace("{0}", username);
        Map<String, Object> bind = testLdap(url, cfg("ldap.baseDn"), userDn, password);
        if (!Boolean.TRUE.equals(bind.get("ok"))) {
            return bind;
        }
        User upserted = provisionLocalUser(username, username + "@ldap.local");
        if (isDisabled(upserted)) {
            return Map.of("ok", false, "message", "账号已被禁用，请联系管理员");
        }
        return buildSsoAuthPayload(bind, upserted, null);
    }

    /** SSO 认证载荷与本地登录同构：token/refreshToken/userId/username/displayName/roles/permissions */
    private Map<String, Object> buildSsoAuthPayload(Map<String, Object> base, User user, String state) {
        List<ai.businessintelligence.auth.entity.Role> roles = roleDao.findByUserId(user.getId());
        String token = jwtProvider.generateToken(user.getId(), user.getUsername(),
            roles.stream().map(ai.businessintelligence.auth.entity.Role::getCode).toList());
        Map<String, Object> result = new HashMap<>();
        if (base != null) {
            result.putAll(base);
        }
        result.put("ok", true);
        result.put("token", token);
        result.put("refreshToken", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("displayName", user.getDisplayName() == null ? user.getUsername() : user.getDisplayName());
        result.put("user", user);
        result.put("roles", roles.stream().map(ai.businessintelligence.auth.entity.Role::getCode).toList());
        result.put("permissions", roles.stream().map(ai.businessintelligence.auth.entity.Role::getCode).toList());
        if (state != null) {
            result.put("state", state);
        }
        return result;
    }

    private boolean isDisabled(User user) {
        return (user.getDeleted() != null && user.getDeleted() == 1)
                || (user.getStatus() != null && user.getStatus() != 1);
    }

    /** 构造 OAuth2 授权跳转信息（前端跳转用） */
    public Map<String, Object> oauthAuthorizeUrl(String state) {
        String authorizationUrl = cfg("oauth.authorizationUrl");
        String clientId = cfg("oauth.clientId");
        String redirectUri = cfg("oauth.redirectUri");
        String scope = firstNonBlank(cfg("oauth.scope"), "openid profile email");
        if (!notBlank(authorizationUrl) || !notBlank(clientId) || !notBlank(redirectUri)) {
            throw new IllegalArgumentException("OAuth2 授权 URL / ClientId / RedirectUri 未配置");
        }
        String finalState = notBlank(state) ? state : UUID.randomUUID().toString();
        String sep = authorizationUrl.contains("?") ? "&" : "?";
        String url = authorizationUrl + sep
            + "response_type=code"
            + "&client_id=" + encode(clientId)
            + "&redirect_uri=" + encode(redirectUri)
            + "&scope=" + encode(scope)
            + "&state=" + encode(finalState);
        return Map.of("authorizeUrl", url, "state", finalState);
    }

    /** OAuth2 授权码兑换 + userinfo → 本地用户映射 → JWT */
    public Map<String, Object> oauthCallback(String code, String state) {
        String tokenUrl = cfg("oauth.tokenUrl");
        String clientId = cfg("oauth.clientId");
        String clientSecret = cfg("oauth.clientSecret");
        String redirectUri = cfg("oauth.redirectUri");
        if (!notBlank(code) || !notBlank(tokenUrl) || !notBlank(clientId)) {
            throw new IllegalArgumentException("OAuth2 code 或 Token 端点未配置");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", redirectUri);
        form.add("client_id", clientId);
        if (notBlank(clientSecret)) {
            form.add("client_secret", clientSecret);
        }
        Map<?, ?> tokenResponse;
        try {
            tokenResponse = restClient.post()
                .uri(tokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);
        } catch (Exception e) {
            throw new IllegalStateException("OAuth2 Token 兑换失败：" + rootMessage(e));
        }
        String accessToken = tokenResponse == null ? null : String.valueOf(tokenResponse.get("access_token"));
        if (!notBlank(accessToken) || "null".equals(accessToken)) {
            throw new IllegalStateException("OAuth2 未返回 access_token");
        }
        String username = accessToken;
        String email = null;
        String userinfoUrl = cfg("oauth.userinfoUrl");
        if (notBlank(userinfoUrl)) {
            try {
                Map<?, ?> info = restClient.get()
                    .uri(userinfoUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(Map.class);
                if (info != null) {
                    Object preferred = info.get("preferred_username");
                    Object upn = info.get("upn");
                    Object mail = info.get("email");
                    if (preferred != null) username = String.valueOf(preferred);
                    else if (upn != null) username = String.valueOf(upn);
                    if (mail != null) email = String.valueOf(mail);
                }
            } catch (Exception e) {
                log.warn("OAuth2 userinfo failed: {}", e.getMessage());
            }
        }
        User upserted = provisionLocalUser(username, email);
        if (isDisabled(upserted)) {
            throw new IllegalStateException("账号已被禁用，请联系管理员");
        }
        return buildSsoAuthPayload(null, upserted, state);
    }

    /** 生成/返回 SAML SP 元数据（供 IdP 导入） */
    public String samlSpMetadata() {
        String entityId = firstNonBlank(cfg("saml.entityId"), "https://sbai.local/saml/metadata");
        String acsUrl = firstNonBlank(cfg("saml.ssoUrl"), "https://sbai.local/auth/saml/acs");
        String nameIdFormat = firstNonBlank(cfg("saml.nameIdFormat"),
            "urn:oasis:names:tc:SAML:1.1:nameid-format:emailAddress");
        return """
            <?xml version="1.0" encoding="UTF-8"?>
            <md:EntityDescriptor xmlns:md="urn:oasis:names:tc:SAML:2.0:metadata" entityID="%s">
              <md:SPSSODescriptor AuthnRequestsSigned="false" WantAssertionsSigned="true"
                  protocolSupportEnumeration="urn:oasis:names:tc:SAML:2.0:protocol">
                <md:NameIDFormat>%s</md:NameIDFormat>
                <md:AssertionConsumerService Binding="urn:oasis:names:tc:SAML:2.0:bindings:HTTP-POST"
                    Location="%s" index="0"/>
              </md:SPSSODescriptor>
            </md:EntityDescriptor>
            """.formatted(entityId, nameIdFormat, acsUrl);
    }

    /** 校验 SAML 配置完整性（完整断言校验依赖 IdP 联调，本方法做配置级验证） */
    public Map<String, Object> testSamlConfig() {
        boolean ok = notBlank(cfg("saml.entityId")) && notBlank(cfg("saml.ssoUrl"));
        Map<String, Object> out = new HashMap<>();
        out.put("ok", ok);
        out.put("message", ok ? "SAML SP 配置完整，可从元数据开始联调" : "SAML EntityId 或 ACS 地址未配置");
        out.put("entityId", firstNonBlank(cfg("saml.entityId"), ""));
        out.put("acsUrl", firstNonBlank(cfg("saml.ssoUrl"), ""));
        out.put("hasIdpCert", notBlank(cfg("saml.certificate")));
        return out;
    }

    /** 校验 OAuth 配置（端点可达性可选） */
    public Map<String, Object> testOauthConfig() {
        boolean ok = notBlank(cfg("oauth.authorizationUrl")) && notBlank(cfg("oauth.tokenUrl")) && notBlank(cfg("oauth.clientId"));
        Map<String, Object> out = new HashMap<>();
        out.put("ok", ok);
        out.put("message", ok ? "OAuth2 配置完整" : "OAuth2 端点或 ClientId 未配置完整");
        out.put("authorizationUrl", cfg("oauth.authorizationUrl"));
        out.put("tokenUrl", cfg("oauth.tokenUrl"));
        out.put("redirectUri", cfg("oauth.redirectUri"));
        if (ok) {
            try {
                new URL(cfg("oauth.authorizationUrl")).getHost();
                new URL(cfg("oauth.tokenUrl")).getHost();
                out.put("urlFormat", true);
            } catch (Exception e) {
                out.put("urlFormat", false);
                out.put("message", "OAuth2 URL 格式非法：" + rootMessage(e));
                out.put("ok", false);
            }
        }
        return out;
    }

    private User provisionLocalUser(String username, String email) {
        if (!notBlank(username)) {
            throw new IllegalArgumentException("SSO 未返回可用用户名");
        }
        User existing = userDao.findByUsername(username);
        if (existing != null) {
            return existing;
        }
        User user = new User();
        user.setUsername(username);
        user.setDisplayName(username);
        user.setEmail(notBlank(email) ? email : username + "@sso.local");
        user.setStatus(1);
        user.setCreatedBy("sso");
        // 随机不可用密码：SSO 用户不能走本地密码登录
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        try {
            userDao.insert(user);
            // 自动开通：SSO 首次登录用户赋予默认角色（对齐注册治理），保证 token 携带角色、可进授权体系
            userDao.assignDefaultRole(user.getId(), "ROLE_USER");
        } catch (Exception e) {
            User again = userDao.findByUsername(username);
            if (again != null) {
                return again;
            }
            throw e;
        }
        User saved = userDao.findByUsername(username);
        return saved != null ? saved : user;
    }

    private String cfg(String key) {
        try {
            var config = configService.findByKey(key);
            if (config == null) return null;
            return config.getConfigValue();
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (notBlank(v)) return v;
        }
        return null;
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String rootMessage(Throwable e) {
        Throwable current = e;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.getClass().getSimpleName() : current.getMessage();
    }
}
