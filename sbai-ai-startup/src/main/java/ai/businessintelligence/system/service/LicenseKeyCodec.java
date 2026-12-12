package ai.businessintelligence.system.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * License 授权密钥编解码：{@code v1.<base64url(payload)>.<base64url(HMAC-SHA256)>}。
 * payload = JSON {edition, issuedTo, expiry(ISO-8601 日期)}。
 * 密钥派生与 CredentialCipher 同口径：32 字节 base64 原文直接用，其余口令 SHA-256 派生。
 * 篡改 payload 或用错误密钥签发 → 校验失败。
 */
public final class LicenseKeyCodec {

    public static final String VERSION = "v1";

    private LicenseKeyCodec() {}

    public static String sign(String edition, String issuedTo, LocalDate expiry, String secret) {
        try {
            String payloadJson = new ObjectMapper().writeValueAsString(Map.of(
                "edition", edition == null ? "community" : edition,
                "issuedTo", issuedTo == null ? "" : issuedTo,
                "expiry", expiry == null ? "" : expiry.toString()));
            byte[] payload = payloadJson.getBytes(StandardCharsets.UTF_8);
            return VERSION + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(payload) + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(hmac(payload, secret));
        } catch (Exception e) {
            throw new IllegalStateException("License 密钥生成失败：" + e.getMessage(), e);
        }
    }

    /** 校验并解析 payload；签名不匹配/格式非法/字段缺失返回 null */
    public static Parsed verify(String licenseKey, String secret) {
        if (licenseKey == null || licenseKey.isBlank() || secret == null || secret.isBlank()) {
            return null;
        }
        String[] parts = licenseKey.split("\\.");
        if (parts.length != 3 || !VERSION.equals(parts[0])) {
            return null;
        }
        try {
            byte[] payload = Base64.getUrlDecoder().decode(parts[1]);
            byte[] expected = hmac(payload, secret);
            byte[] actual = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expected, actual)) {
                return null;
            }
            Map<?, ?> json = new ObjectMapper().readValue(payload, Map.class);
            Parsed parsed = new Parsed();
            parsed.edition = json.get("edition") == null ? null : String.valueOf(json.get("edition"));
            parsed.issuedTo = json.get("issuedTo") == null ? null : String.valueOf(json.get("issuedTo"));
            parsed.expiry = json.get("expiry") == null || String.valueOf(json.get("expiry")).isBlank()
                ? null : LocalDate.parse(String.valueOf(json.get("expiry")));
            return parsed;
        } catch (Exception e) {
            return null;
        }
    }

    public static class Parsed {
        public String edition;
        public String issuedTo;
        public LocalDate expiry;
    }

    private static byte[] hmac(byte[] payload, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(deriveKey(secret), "HmacSHA256"));
        return mac.doFinal(payload);
    }

    private static byte[] deriveKey(String material) {
        try {
            byte[] decoded = Base64.getDecoder().decode(material.trim());
            if (decoded.length == 32) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
            // 非 base64，按口令派生
        }
        try {
            return MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("License 密钥派生失败：" + e.getMessage(), e);
        }
    }
}
