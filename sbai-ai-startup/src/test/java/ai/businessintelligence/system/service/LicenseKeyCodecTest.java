package ai.businessintelligence.system.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LicenseKeyCodecTest {

    private static final String SECRET = "license-unit-secret";

    @Test
    @DisplayName("签发→验签：payload 字段完整还原")
    void signAndVerifyRoundtrip() {
        String key = LicenseKeyCodec.sign("enterprise", "Acme Corp", LocalDate.of(2027, 12, 31), SECRET);

        LicenseKeyCodec.Parsed parsed = LicenseKeyCodec.verify(key, SECRET);

        assertThat(parsed).isNotNull();
        assertThat(parsed.edition).isEqualTo("enterprise");
        assertThat(parsed.issuedTo).isEqualTo("Acme Corp");
        assertThat(parsed.expiry).isEqualTo(LocalDate.of(2027, 12, 31));
    }

    @Test
    @DisplayName("篡改 payload：验签失败")
    void tamperedPayloadFails() {
        String key = LicenseKeyCodec.sign("enterprise", "Acme", LocalDate.of(2027, 1, 1), SECRET);
        String[] parts = key.split("\\.");
        String tamperedPayload = parts[1].substring(0, parts[1].length() - 2) + "zz";
        String tampered = parts[0] + "." + tamperedPayload + "." + parts[2];

        assertThat(LicenseKeyCodec.verify(tampered, SECRET)).isNull();
    }

    @Test
    @DisplayName("密钥不匹配：验签失败（防自签发）")
    void wrongSecretFails() {
        String key = LicenseKeyCodec.sign("enterprise", "Acme", LocalDate.of(2027, 1, 1), SECRET);

        assertThat(LicenseKeyCodec.verify(key, "other-secret")).isNull();
    }

    @Test
    @DisplayName("格式非法/密钥缺失：验签失败")
    void malformedKeyFails() {
        assertThat(LicenseKeyCodec.verify("not-a-license", SECRET)).isNull();
        assertThat(LicenseKeyCodec.verify("v1.aaa.bbb", SECRET)).isNull();
        assertThat(LicenseKeyCodec.verify(LicenseKeyCodec.sign("enterprise", "a", null, SECRET), null)).isNull();
    }

    @Test
    @DisplayName("无有效期字段：验签通过且 expiry 为空（永久授权）")
    void perpetualLicenseHasNoExpiry() {
        String key = LicenseKeyCodec.sign("enterprise", "Acme", null, SECRET);

        LicenseKeyCodec.Parsed parsed = LicenseKeyCodec.verify(key, SECRET);
        assertThat(parsed).isNotNull();
        assertThat(parsed.expiry).isNull();
    }
}
