package ai.businessintelligence.datasource.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

class CredentialCipherTest {

    private static final String PASSPHRASE = "unit-test-key";
    private static final String BASE64_KEY = Base64.getEncoder().encodeToString(new byte[32]);

    private CredentialCipher cipher(String keyMaterial) {
        CredentialCipher cipher = new CredentialCipher();
        ReflectionTestUtils.setField(cipher, "keyMaterial", keyMaterial);
        cipher.init();
        return cipher;
    }

    @Test
    @DisplayName("未配置密钥：加解密透传；掩码仍生效（明文模式下同样防泄露）")
    void passthroughWhenKeyMissing() {
        CredentialCipher cipher = cipher("");

        assertThat(cipher.isActive()).isFalse();
        assertThat(cipher.encryptConfigJson("{\"password\":\"p\"}")).isEqualTo("{\"password\":\"p\"}");
        assertThat(cipher.decryptConfigJson("{\"password\":\"p\"}")).isEqualTo("{\"password\":\"p\"}");
        assertThat(cipher.maskConfigJson("{\"password\":\"p\"}")).isEqualTo("{\"password\":\"******\"}");
    }

    @Test
    @DisplayName("口令派生密钥：加密后落库带 enc:v1 前缀，解密还原明文")
    void roundtripWithPassphrase() {
        CredentialCipher cipher = cipher(PASSPHRASE);

        String encrypted = cipher.encryptConfigJson("{\"host\":\"h\",\"password\":\"s3cret\"}");

        assertThat(encrypted).contains("enc:v1:").doesNotContain("s3cret");
        assertThat(encrypted).contains("\"host\":\"h\"");
        assertThat(cipher.decryptConfigJson(encrypted)).isEqualTo("{\"host\":\"h\",\"password\":\"s3cret\"}");
    }

    @Test
    @DisplayName("32 字节 base64 密钥：与口令派生互相不兼容（各自加解密自洽）")
    void base64KeyIsUsedDirectly() {
        CredentialCipher base64Cipher = cipher(BASE64_KEY);

        String encrypted = base64Cipher.encryptConfigJson("{\"password\":\"top-secret\"}");
        assertThat(base64Cipher.decryptConfigJson(encrypted)).isEqualTo("{\"password\":\"top-secret\"}");
    }

    @Test
    @DisplayName("加密幂等：已是 enc:v1 密文与掩码 ****** 的字段不重复加密")
    void encryptionIsIdempotent() {
        CredentialCipher cipher = cipher(PASSPHRASE);
        String first = cipher.encryptConfigJson("{\"password\":\"p\"}");
        String second = cipher.encryptConfigJson(first);
        String masked = cipher.encryptConfigJson("{\"password\":\"******\"}");

        assertThat(second).isEqualTo(first);
        assertThat(masked).isEqualTo("{\"password\":\"******\"}");
    }

    @Test
    @DisplayName("密钥不符：解密显式报错，绝不静默用错误凭据连接")
    void decryptFailsWithWrongKey() {
        CredentialCipher writer = cipher(PASSPHRASE);
        String encrypted = writer.encryptConfigJson("{\"password\":\"p\"}");

        CredentialCipher reader = cipher("another-key");

        assertThatThrownBy(() -> reader.decryptConfigJson(encrypted))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("凭据解密失败");
    }

    @Test
    @DisplayName("密文被篡改：解密失败（只改密文字符、保持 JSON 合法）")
    void decryptFailsWhenTampered() {
        CredentialCipher cipher = cipher(PASSPHRASE);
        String encrypted = cipher.encryptConfigJson("{\"password\":\"p\"}");
        // 只翻转密文 base64 的最后一个字符（保持 JSON 结构合法），避免 parse 失败被静默透传
        char last = encrypted.charAt(encrypted.length() - 3);
        char flipped = last == 'A' ? 'B' : 'A';
        String tampered = encrypted.substring(0, encrypted.length() - 3) + flipped + "\"}";

        assertThatThrownBy(() -> cipher.decryptConfigJson(tampered))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("掩码：仅敏感字段被替换为 ******")
    void masksOnlySensitiveFields() {
        CredentialCipher cipher = cipher(PASSPHRASE);

        String masked = cipher.maskConfigJson("{\"host\":\"h\",\"port\":\"3306\",\"password\":\"p\",\"apiKey\":\"k\"}");

        assertThat(masked).contains("\"host\":\"h\"", "\"port\":\"3306\"");
        assertThat(masked).doesNotContain("\"p\"", "\"k\"");
        assertThat(masked).contains("******");
    }

    @Test
    @DisplayName("非合法 JSON：加解密/掩码原样返回，不阻断主流程")
    void nonJsonPassthrough() {
        CredentialCipher cipher = cipher(PASSPHRASE);

        assertThat(cipher.encryptConfigJson("not-json")).isEqualTo("not-json");
        assertThat(cipher.decryptConfigJson("")).isEmpty();
        assertThat(cipher.maskConfigJson(null)).isNull();
    }

    @Test
    @DisplayName("非敏感字段不加密：host/username 等保持明文")
    void onlySensitiveKeysEncrypted() {
        CredentialCipher cipher = cipher(PASSPHRASE);

        String encrypted = cipher.encryptConfigJson("{\"username\":\"sa\",\"host\":\"h\",\"ssl\":\"true\"}");

        assertThat(encrypted).isEqualTo("{\"username\":\"sa\",\"host\":\"h\",\"ssl\":\"true\"}");
    }
}
