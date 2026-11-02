package ai.businessintelligence.auth.controller;

import ai.businessintelligence.auth.service.SsoService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/sso")
public class SsoController {

    @Autowired private SsoService ssoService;

    @GetMapping("/status")
    public ApiResponse<?> status() {
        return ApiResponse.ok(ssoService.status());
    }

    @PostMapping("/ldap/test")
    public ApiResponse<?> testLdap(@RequestBody(required = false) Map<String, String> body) {
        Map<String, String> req = body == null ? Map.of() : body;
        return ApiResponse.ok(ssoService.testLdap(
            req.get("url"), req.get("baseDn"), req.get("bindDn"), req.get("bindPassword")));
    }

    @PostMapping("/ldap/login")
    public ApiResponse<?> ldapLogin(@RequestBody Map<String, String> body) {
        Map<String, Object> result = ssoService.loginWithLdap(body.get("username"), body.get("password"));
        if (!Boolean.TRUE.equals(result.get("ok"))) {
            return ApiResponse.fail(String.valueOf(result.getOrDefault("message", "LDAP 登录失败")));
        }
        return ApiResponse.ok(result);
    }

    @GetMapping("/oauth/authorize")
    public ApiResponse<?> oauthAuthorize(@RequestParam(required = false) String state) {
        return ApiResponse.ok(ssoService.oauthAuthorizeUrl(state));
    }

    @PostMapping("/oauth/callback")
    public ApiResponse<?> oauthCallback(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(ssoService.oauthCallback(body.get("code"), body.get("state")));
    }

    @PostMapping("/oauth/test")
    public ApiResponse<?> testOauth() {
        return ApiResponse.ok(ssoService.testOauthConfig());
    }

    @PostMapping("/saml/test")
    public ApiResponse<?> testSaml() {
        return ApiResponse.ok(ssoService.testSamlConfig());
    }

    @GetMapping(value = "/saml/metadata", produces = MediaType.APPLICATION_XML_VALUE)
    public String samlMetadata() {
        return ssoService.samlSpMetadata();
    }
}
