package ai.businessintelligence.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import ai.businessintelligence.system.dao.LicenseDao;
import ai.businessintelligence.system.entity.License;
import ai.businessintelligence.system.service.LicenseKeyCodec;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class LicenseServiceTest {

    @Mock private LicenseDao licenseDao;
    @InjectMocks private LicenseService licenseService;

    @Test
    @DisplayName("无许可证时回退到 community 且保持激活")
    void checkFallsBackToCommunity() {
        ReflectionTestUtils.setField(licenseService, "licenseDao", licenseDao);
        when(licenseDao.findFirst()).thenReturn(null);

        License license = licenseService.check();

        assertThat(license.getEdition()).isEqualTo("community");
        assertThat(license.getActive()).isEqualTo(1);
    }

    @Test
    @DisplayName("已有许可证时直接返回")
    void checkReturnsExisting() {
        ReflectionTestUtils.setField(licenseService, "licenseDao", licenseDao);
        License existing = new License();
        existing.setEdition("enterprise");
        when(licenseDao.findFirst()).thenReturn(existing);

        assertThat(licenseService.check()).isSameAs(existing);
        assertThat(licenseService.list()).containsExactly(existing);
    }

    @Test
    @DisplayName("过期许可证校验后置为失效")
    void validateDeactivatesExpired() {
        License expired = new License();
        expired.setActive(1);
        expired.setExpiry(LocalDate.now().minusDays(1));

        assertThat(licenseService.validate(expired).getActive()).isEqualTo(0);
    }

    @Test
    @DisplayName("未过期许可证保持激活状态")
    void validateKeepsActiveLicense() {
        License valid = new License();
        valid.setActive(1);
        valid.setExpiry(LocalDate.now().plusDays(30));

        assertThat(licenseService.validate(valid).getActive()).isEqualTo(1);
    }

    @Test
    @DisplayName("带签名密钥：签名校验通过保持激活，且标记 signatureVerified")
    void validateSignedLicense() {
        org.springframework.test.util.ReflectionTestUtils.setField(licenseService, "licenseSecret", "license-unit-secret");
        License license = new License();
        license.setActive(1);
        license.setExpiry(LocalDate.now().plusDays(30));
        license.setLicenseKey(LicenseKeyCodec.sign("enterprise", "Acme", LocalDate.now().plusDays(30), "license-unit-secret"));

        License checked = licenseService.validate(license);

        assertThat(checked.getActive()).isEqualTo(1);
        assertThat(checked.getSignatureVerified()).isTrue();
    }

    @Test
    @DisplayName("带签名密钥：密钥不匹配/被篡改 → 失效（防自签发）")
    void validateRejectsBadSignature() {
        org.springframework.test.util.ReflectionTestUtils.setField(licenseService, "licenseSecret", "license-unit-secret");
        License license = new License();
        license.setActive(1);
        license.setExpiry(LocalDate.now().plusDays(30));
        license.setLicenseKey(LicenseKeyCodec.sign("enterprise", "Acme", LocalDate.now().plusDays(30), "another-secret"));

        License checked = licenseService.validate(license);

        assertThat(checked.getActive()).isEqualTo(0);
        assertThat(checked.getSignatureVerified()).isFalse();
        assertThat(checked.getMessage()).contains("签名");
    }

    @Test
    @DisplayName("导入授权密钥：签名有效则覆盖授权记录并回读激活状态")
    void importLicenseKeyStoresVerifiedLicense() {
        org.springframework.test.util.ReflectionTestUtils.setField(licenseService, "licenseSecret", "license-unit-secret");
        String key = LicenseKeyCodec.sign("enterprise", "Acme Corp", LocalDate.of(2027, 12, 31), "license-unit-secret");

        License imported = licenseService.importLicenseKey(key);

        assertThat(imported.getActive()).isEqualTo(1);
        assertThat(imported.getSignatureVerified()).isTrue();
        org.mockito.Mockito.verify(licenseDao).deleteAll();
        org.mockito.Mockito.verify(licenseDao).insert(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("导入授权密钥：签名无效 → 400（IllegalArgumentException）且不落库")
    void importLicenseKeyRejectsBadKey() {
        org.springframework.test.util.ReflectionTestUtils.setField(licenseService, "licenseSecret", "license-unit-secret");

        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> licenseService.importLicenseKey("v1.zm9v.zm9v"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("签名");
        org.mockito.Mockito.verify(licenseDao, org.mockito.Mockito.never()).insert(org.mockito.ArgumentMatchers.any());
    }
}
