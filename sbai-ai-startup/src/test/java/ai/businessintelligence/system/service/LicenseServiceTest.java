package ai.businessintelligence.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import ai.businessintelligence.system.dao.LicenseDao;
import ai.businessintelligence.system.entity.License;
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
}
