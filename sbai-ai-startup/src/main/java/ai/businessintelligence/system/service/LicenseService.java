package ai.businessintelligence.system.service;

import ai.businessintelligence.system.dao.LicenseDao;
import ai.businessintelligence.system.entity.License;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * License 校验（商业双轨）：
 * <ul>
 *   <li>无授权记录 → community 版（默认激活，开源可用）；</li>
 *   <li>过期（expiry &lt; 今天）→ 失效；</li>
 *   <li>带 license_key → 校验 HMAC-SHA256 签名（密钥 {env:SBAI_LICENSE_SECRET}），签名不匹配 → 失效；</li>
 *   <li>不带 license_key 的既有记录 → 人工登记，按 active/expiry 判定（兼容升级）。</li>
 * </ul>
 * 强制拦截由 {@code LicenseEnforcementFilter} 执行（{env:SBAI_LICENSE_ENFORCE}，默认关闭）。
 */
@Service
public class LicenseService {
    @Autowired private LicenseDao licenseDao;

    @Value("${sbai.license.secret:}")
    private String licenseSecret;

    public java.util.List<License> list() { return java.util.Collections.singletonList(check()); }

    public License check() {
        License l = licenseDao.findFirst();
        if (l == null) {
            l = new License();
            l.setEdition("community");
            l.setActive(1);
            l.setSignatureVerified(true);
            l.setMessage("未配置授权，运行 community 版");
            return l;
        }
        return validate(l);
    }

    public License validate(License l) {
        if (l.getActive() == null || l.getActive() != 1) {
            l.setMessage("授权已被停用");
            return l;
        }
        if (l.getExpiry() != null && l.getExpiry().isBefore(LocalDate.now())) {
            l.setActive(0);
            l.setSignatureVerified(null);
            l.setMessage("授权已过期（" + l.getExpiry() + "）");
            return l;
        }
        String key = l.getLicenseKey();
        if (key != null && !key.isBlank()) {
            LicenseKeyCodec.Parsed parsed = LicenseKeyCodec.verify(key, licenseSecret);
            if (parsed == null) {
                l.setActive(0);
                l.setSignatureVerified(false);
                l.setMessage("授权密钥签名校验失败（密钥不匹配或内容被篡改）");
                return l;
            }
            l.setSignatureVerified(true);
            l.setMessage("授权有效" + (parsed.expiry != null ? "，至 " + parsed.expiry : ""));
        } else {
            l.setSignatureVerified(null);
            l.setMessage("人工登记授权（未携带签名密钥），按有效期判定");
        }
        return l;
    }

    /**
     * 导入签名授权密钥：校验签名成功后覆盖当前授权记录（Edition/客户/有效期以密钥内容为准）。
     * 签名校验失败抛 IllegalArgumentException → 400。
     */
    public License importLicenseKey(String licenseKey) {
        LicenseKeyCodec.Parsed parsed = LicenseKeyCodec.verify(licenseKey, licenseSecret);
        if (parsed == null) {
            throw new IllegalArgumentException("授权密钥无效（签名校验失败：请检查 SBAI_LICENSE_SECRET 或密钥内容）");
        }
        licenseDao.deleteAll();
        License license = new License();
        license.setEdition(parsed.edition);
        license.setIssuedTo(parsed.issuedTo);
        license.setExpiry(parsed.expiry);
        license.setIssuedAt(LocalDate.now());
        license.setActive(1);
        license.setLicenseKey(licenseKey);
        licenseDao.insert(license);
        return check();
    }

    /** 强制拦截判定：enforce 开启时是否放行业务请求（community/有效授权放行，无效授权拒绝） */
    public boolean isUsable() {
        License l = check();
        return l.getActive() != null && l.getActive() == 1;
    }
}
