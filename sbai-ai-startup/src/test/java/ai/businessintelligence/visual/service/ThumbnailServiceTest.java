package ai.businessintelligence.visual.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.config.JwtProvider;
import ai.businessintelligence.screenshot.ScreenshotClient;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Dashboard;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ThumbnailServiceTest {

    private ScreenshotClient screenshotClient;
    private DashboardDao dashboardDao;
    private DashboardAccessService dashboardAccessService;
    private JwtProvider jwtProvider;
    private ThumbnailService service;

    @BeforeEach
    void setUp() {
        screenshotClient = mock(ScreenshotClient.class);
        dashboardDao = mock(DashboardDao.class);
        dashboardAccessService = mock(DashboardAccessService.class);
        jwtProvider = new JwtProvider();
        ReflectionTestUtils.setField(jwtProvider, "secret", "unit-test-secret-0123456789abcdef0123456789abcdef");
        jwtProvider.init();
        service = new ThumbnailService();
        ReflectionTestUtils.setField(service, "screenshotClient", screenshotClient);
        ReflectionTestUtils.setField(service, "dashboardDao", dashboardDao);
        ReflectionTestUtils.setField(service, "dashboardAccessService", dashboardAccessService);
        ReflectionTestUtils.setField(service, "jwtProvider", jwtProvider);
    }

    private Dashboard dashboard(Long id) {
        Dashboard d = new Dashboard();
        d.setId(id);
        d.setName("销售看板");
        return d;
    }

    @Test
    @DisplayName("生成：EDIT 权限校验 → sidecar 截图 → data URI 落库并返回")
    void generatePersistsDataUri() {
        when(dashboardDao.findById(7L)).thenReturn(dashboard(7L));
        when(screenshotClient.isAvailable()).thenReturn(true);
        when(screenshotClient.dashboardViewUrl(7L)).thenReturn("http://app/visualize/view/7");
        when(screenshotClient.screenshot(anyString(), anyString(), anyInt(), anyInt(), eq(false), anyLong()))
            .thenReturn(new byte[]{1, 2, 3, 4});
        when(dashboardDao.update(any())).thenReturn(1);

        Map<String, Object> out = service.generate(7L);

        verify(dashboardAccessService).assertCanEdit(7L);
        String uri = String.valueOf(out.get("thumbnailUrl"));
        assertThat(uri).startsWith("data:image/png;base64,");
        assertThat((int) out.get("bytes")).isEqualTo(4);

        org.mockito.ArgumentCaptor<Dashboard> captor = org.mockito.ArgumentCaptor.forClass(Dashboard.class);
        verify(dashboardDao).update(captor.capture());
        assertThat(captor.getValue().getThumbnailUrl()).isEqualTo(uri);
    }

    @Test
    @DisplayName("sidecar 未启用/密钥缺失 → 明确报错且不落库")
    void generateFailsClosedWhenUnavailable() {
        when(dashboardDao.findById(7L)).thenReturn(dashboard(7L));
        when(screenshotClient.isAvailable()).thenReturn(false);

        assertThatThrownBy(() -> service.generate(7L))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("截图服务未启用");
        verify(dashboardDao, never()).update(any());
    }

    @Test
    @DisplayName("sidecar 调用异常向上传播，不静默伪造缩略图")
    void generatePropagatesSidecarFailure() {
        when(dashboardDao.findById(7L)).thenReturn(dashboard(7L));
        when(screenshotClient.isAvailable()).thenReturn(true);
        when(screenshotClient.dashboardViewUrl(7L)).thenReturn("http://app/visualize/view/7");
        when(screenshotClient.screenshot(anyString(), anyString(), anyInt(), anyInt(), eq(false), anyLong()))
            .thenThrow(new IllegalStateException("截图服务不可用：connect refused"));

        assertThatThrownBy(() -> service.generate(7L)).isInstanceOf(IllegalStateException.class);
        verify(dashboardDao, never()).update(any());
    }

    @Test
    @DisplayName("看板不存在报 400 语义异常")
    void generateRejectsUnknownDashboard() {
        when(dashboardDao.findById(99L)).thenReturn(null);
        assertThatThrownBy(() -> service.generate(99L)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("预热：仅刷新已有缩略图的看板，单图失败不中断")
    void warmSkipsWithoutThumbnailAndContinuesOnError() {
        when(screenshotClient.isAvailable()).thenReturn(true);
        Dashboard withThumb = dashboard(1L);
        withThumb.setThumbnailUrl("data:image/png;base64,AAAA");
        Dashboard fresh = dashboard(2L);
        when(dashboardDao.findAll()).thenReturn(List.of(withThumb, fresh));
        when(dashboardDao.findById(1L)).thenReturn(withThumb);
        when(dashboardDao.findById(2L)).thenReturn(fresh);
        when(screenshotClient.dashboardViewUrl(1L)).thenReturn("http://app/visualize/view/1");
        when(screenshotClient.screenshot(anyString(), anyString(), anyInt(), anyInt(), eq(false), anyLong()))
            .thenReturn(new byte[]{5})
            .thenThrow(new IllegalStateException("down"));

        service.warm();

        // fresh 无缩略图：跳过（findById 仅对已有缩略图的看板调用）
        verify(dashboardDao).findById(1L);
        verify(dashboardDao, never()).findById(2L);
        verify(dashboardDao).update(withThumb);
        verify(dashboardDao, never()).update(fresh);
    }

    @Test
    @DisplayName("decode：合法 data URI 解码，非法返回空数组")
    void decodeDataUri() {
        byte[] raw = new byte[]{1, 2, 3};
        String uri = "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(raw);
        assertThat(ThumbnailService.decode(uri)).isEqualTo(raw);
        assertThat(ThumbnailService.decode("http://x/a.png")).isEmpty();
        assertThat(ThumbnailService.decode(null)).isEmpty();
    }
}
