package ai.businessintelligence.datasource.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Set;

/**
 * 数据源连接凭据加密（AES-256-GCM）。
 *
 * <p>对 {@code t_connector_datasource.conn_config_json} 中的敏感字段（password/apiKey 等，
 * 清单与前端 {@code config/datasource-types.js} 保持一致）实现：
 * <ul>
 *   <li><b>落库加密</b>：{@link #encryptConfigJson} 在 create/update 保存前调用；</li>
 *   <li><b>用时解密</b>：{@link #decryptConfigJson} 在构建连接池时调用；</li>
 *   <li><b>出参掩码</b>：{@link #maskConfigJson} 在 list/get/update 响应时调用，密钥永不回传前端；</li>
 *   <li><b>密文格式</b>：{@code enc:v1:<base64(iv)>:<base64(ciphertext+tag)>}，幂等（已是密文的值不重复加密）。</li>
 * </ul>
 *
 * <p>密钥注入：{@code SBAI_DS_CRYPTO_KEY}（{env:VAR}，禁止硬编码）。支持两种取值：
 * 32 字节的 base64 原文直接作为密钥；其余任意口令经 SHA-256 派生为 32 字节。
 * <b>未配置时进入透传模式（明文存储，仅限开发环境）</b>，日志告警提示。
 * 更换密钥后旧密文不可解密（解密失败将显式报错，绝不静默用错误口令连接）。
 */
@Component
public class CredentialCipher {

    private static final Logger log = LoggerFactory.getLogger(CredentialCipher.class);

    /** 密文前缀（含版本号，便于后续算法升级） */
    public static final String ENC_PREFIX = "enc:v1:";
    /** 掩码哨兵：接口出参与前端编辑回传的统一占位符 */
    public static final String MASK = "******";

    /** 敏感字段清单：与前端 config/datasource-types.js 的密钥类字段一致 */
    public static final Set<String> SENSITIVE_KEYS = Set.of(
            "password", "secretKey", "apiKey", "apiToken", "clientSecret", "refreshToken",
            "accountKey", "sharedAccessKey", "authToken", "appPassword", "credentialsJson",
            "accessToken", "integrationToken", "developerToken");

    private static final String CIPHER_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_BYTES = 32;

    @Value("${sbai.datasource.crypto-key:}")
    private String keyMaterial;

    private SecretKeySpec key;
    private boolean active;
    private final SecureRandom random = new SecureRandom();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void init() {
        if (keyMaterial == null || keyMaterial.isBlank()) {
            this.active = false;
            log.warn("未配置 SBAI_DS_CRYPTO_KEY：数据源连接凭据将以明文存储（仅限开发环境）。"
                    + "生产环境必须注入该环境变量以启用 AES-256-GCM 加密。");
            return;
        }
        this.key = new SecretKeySpec(deriveKey(keyMaterial), "AES");
        this.active = true;
        log.info("数据源连接凭据加密已启用（AES-256-GCM，密钥来源：SBAI_DS_CRYPTO_KEY）");
    }

    public boolean isActive() {
        return active;
    }

    /** 保存前加密：仅加密敏感字段中"非密文、非掩码、非空"的值；非合法 JSON 原样返回 */
    public String encryptConfigJson(String json) {
        if (!active || json == null || json.isBlank()) {
            return json;
        }
        Map<String, Object> config = parse(json);
        if (config == null) {
            return json;
        }
        boolean changed = false;
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            if (!(entry.getValue() instanceof String value) || !SENSITIVE_KEYS.contains(entry.getKey())) {
                continue;
            }
            if (value.isBlank() || value.startsWith(ENC_PREFIX) || MASK.equals(value)) {
                continue;
            }
            entry.setValue(encrypt(value));
            changed = true;
        }
        return changed ? write(config) : json;
    }

    /** 使用时解密：解密失败显式抛错（密钥不符/密文被篡改），绝不带错误凭据静默连接 */
    public String decryptConfigJson(String json) {
        if (!active || json == null || json.isBlank() || !json.contains(ENC_PREFIX)) {
            return json;
        }
        Map<String, Object> config = parse(json);
        if (config == null) {
            return json;
        }
        boolean changed = false;
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            if (!(entry.getValue() instanceof String value)
                    || !value.startsWith(ENC_PREFIX) || !SENSITIVE_KEYS.contains(entry.getKey())) {
                continue;
            }
            entry.setValue(decrypt(value));
            changed = true;
        }
        return changed ? write(config) : json;
    }

    /** 接口出参掩码：敏感字段统一替换为 {@link #MASK}（与是否配置加密密钥无关——明文模式下同样防泄露）；非合法 JSON 原样返回 */
    public String maskConfigJson(String json) {
        if (json == null || json.isBlank() || !json.contains("\"")) {
            return json;
        }
        Map<String, Object> config = parse(json);
        if (config == null) {
            return json;
        }
        boolean changed = false;
        for (Map.Entry<String, Object> entry : config.entrySet()) {
            if (entry.getValue() instanceof String value && SENSITIVE_KEYS.contains(entry.getKey())
                    && !value.isBlank() && !MASK.equals(value)) {
                entry.setValue(MASK);
                changed = true;
            }
        }
        return changed ? write(config) : json;
    }

    /** 判断字段值是否为掩码哨兵 */
    public static boolean isMasked(String value) {
        return MASK.equals(value);
    }

    public String encrypt(String plain) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return ENC_PREFIX
                + Base64.getEncoder().encodeToString(iv) + ":"
                + Base64.getEncoder().encodeToString(ct);
        } catch (Exception e) {
            throw new IllegalStateException("凭据加密失败：" + e.getMessage(), e);
        }
    }

    public String decrypt(String stored) {
        String body = stored.substring(ENC_PREFIX.length());
        String[] parts = body.split(":");
        if (parts.length != 2) {
            throw new IllegalStateException("凭据密文格式非法，请重新保存该数据源的连接配置");
        }
        try {
            byte[] iv = Base64.getDecoder().decode(parts[0]);
            byte[] ct = Base64.getDecoder().decode(parts[1]);
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException(
                "凭据解密失败：请确认 SBAI_DS_CRYPTO_KEY 与加密时一致（密钥更换后旧密文不可恢复，需重新保存连接配置）", e);
        }
    }

    /** 32 字节 base64 原文直接作为密钥；其余口令经 SHA-256 派生 */
    private static byte[] deriveKey(String material) {
        try {
            byte[] decoded = Base64.getDecoder().decode(material.trim());
            if (decoded.length == KEY_BYTES) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
            // 非 base64（或长度不符），按口令派生
        }
        try {
            return MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("加密密钥派生失败：" + e.getMessage(), e);
        }
    }

    private Map<String, Object> parse(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return null;
        }
    }

    private String write(Map<String, Object> config) {
        try {
            return objectMapper.writeValueAsString(config);
        } catch (Exception e) {
            throw new IllegalStateException("连接配置序列化失败：" + e.getMessage(), e);
        }
    }
}
