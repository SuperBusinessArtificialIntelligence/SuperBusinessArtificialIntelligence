package ai.businessintelligence.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.businessintelligence.system.dao.SystemConfigDao;
import ai.businessintelligence.system.entity.SystemConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

class SsoServiceTest {

    private SsoService service;
    private SystemConfigDao configDao;

    @BeforeEach
    void setUp() {
        service = new SsoService();
        configDao = Mockito.mock(SystemConfigDao.class);
        var configService = new ai.businessintelligence.system.service.SystemConfigService();
        ReflectionTestUtils.setField(configService, "systemConfigDao", configDao);
        ReflectionTestUtils.setField(service, "configService", configService);
    }

    private void givenConfig(String key, String value) {
        SystemConfig c = new SystemConfig();
        c.setConfigKey(key);
        c.setConfigValue(value);
        Mockito.when(configDao.findByKey(key)).thenReturn(c);
    }

    @Test
    @DisplayName("LDAP 未配置 URL 时返回失败")
    void ldapWithoutUrlFails() {
        Mockito.when(configDao.findByKey("ldap.url")).thenReturn(null);
        var result = service.testLdap(null, null, null, null);
        assertThat(result.get("ok")).isEqualTo(false);
        assertThat(String.valueOf(result.get("message"))).contains("LDAP");
    }

    @Test
    @DisplayName("OAuth 配置不完整时 testOauthConfig 失败")
    void oauthIncomplete() {
        Mockito.when(configDao.findByKey(Mockito.anyString())).thenReturn(null);
        var result = service.testOauthConfig();
        assertThat(result.get("ok")).isEqualTo(false);
    }

    @Test
    @DisplayName("OAuth 配置完整且 URL 合法时通过")
    void oauthCompleteOk() {
        givenConfig("oauth.authorizationUrl", "https://idp.example.com/authorize");
        givenConfig("oauth.tokenUrl", "https://idp.example.com/token");
        givenConfig("oauth.clientId", "client-1");
        givenConfig("oauth.redirectUri", "https://sbai.local/callback");
        var result = service.testOauthConfig();
        assertThat(result.get("ok")).isEqualTo(true);
        assertThat(result.get("urlFormat")).isEqualTo(true);
    }

    @Test
    @DisplayName("缺少 ClientId 时构造授权 URL 抛错")
    void oauthAuthorizeRequiresClientId() {
        givenConfig("oauth.authorizationUrl", "https://idp.example.com/authorize");
        Mockito.when(configDao.findByKey("oauth.clientId")).thenReturn(null);
        givenConfig("oauth.redirectUri", "https://sbai.local/callback");
        assertThatThrownBy(() -> service.oauthAuthorizeUrl("s1"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("OAuth 授权 URL 包含必要参数")
    void oauthAuthorizeUrlContainsParams() {
        givenConfig("oauth.authorizationUrl", "https://idp.example.com/authorize");
        givenConfig("oauth.clientId", "cid");
        givenConfig("oauth.redirectUri", "https://sbai.local/cb");
        givenConfig("oauth.scope", "openid email");
        var result = service.oauthAuthorizeUrl("st-1");
        assertThat(String.valueOf(result.get("authorizeUrl")))
            .contains("response_type=code")
            .contains("client_id=cid")
            .contains("state=st-1");
    }

    @Test
    @DisplayName("SAML 配置缺失时 test 失败")
    void samlIncomplete() {
        Mockito.when(configDao.findByKey(Mockito.anyString())).thenReturn(null);
        var result = service.testSamlConfig();
        assertThat(result.get("ok")).isEqualTo(false);
    }

    @Test
    @DisplayName("SAML 元数据包含 EntityID 与 ACS")
    void samlMetadataContainsEndpoints() {
        givenConfig("saml.entityId", "https://sbai.local/sp");
        givenConfig("saml.ssoUrl", "https://sbai.local/auth/saml/acs");
        String xml = service.samlSpMetadata();
        assertThat(xml).contains("https://sbai.local/sp").contains("https://sbai.local/auth/saml/acs");
    }
}
