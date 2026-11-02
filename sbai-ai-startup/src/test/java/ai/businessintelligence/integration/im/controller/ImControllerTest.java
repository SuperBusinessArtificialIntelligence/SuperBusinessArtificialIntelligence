package ai.businessintelligence.integration.im.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.integration.im.ImWebhookService;
import ai.businessintelligence.integration.im.dao.ImConfigDao;
import ai.businessintelligence.integration.im.entity.ImConfig;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ImControllerTest {

    @Mock private ImConfigDao imConfigDao;
    @Mock private ImWebhookService imWebhookService;
    @InjectMocks private ImController imController;

    private void bind() {
        ReflectionTestUtils.setField(imController, "imConfigDao", imConfigDao);
        ReflectionTestUtils.setField(imController, "imWebhookService", imWebhookService);
    }

    @Test
    @DisplayName("读取 IM 配置列表")
    void getConfigList() {
        bind();
        ImConfig config = new ImConfig();
        config.setPlatform("dingtalk");
        when(imConfigDao.findAll()).thenReturn(List.of(config));

        ApiResponse<?> resp = imController.getConfig();

        assertThat(resp.getCode()).isEqualTo(200);
        assertThat(resp.getData()).isInstanceOf(List.class);
        assertThat((List<?>) resp.getData()).hasSize(1);
        assertThat(((List<?>) resp.getData()).get(0)).isSameAs(config);
    }

    @Test
    @DisplayName("新平台配置走 insert，已存在走 update")
    void saveConfigUpserts() {
        bind();
        ImConfig config = new ImConfig();
        config.setPlatform("feishu");
        when(imConfigDao.findByPlatform("feishu")).thenReturn(null, config);

        imController.saveConfig(config);

        verify(imConfigDao).insert(config);
        verify(imConfigDao, org.mockito.Mockito.times(2)).findByPlatform("feishu");

        ImConfig existing = new ImConfig();
        existing.setPlatform("dingtalk");
        when(imConfigDao.findByPlatform("dingtalk")).thenReturn(existing);
        imController.saveConfig(existing);
        verify(imConfigDao).update(existing);
    }

    @Test
    @DisplayName("测试 webhook 委托 ImWebhookService 发送")
    void testWebhookDelegates() {
        bind();
        ApiResponse<?> resp = imController.test(Map.of("platform", "wecom", "message", "hello"));

        verify(imWebhookService).send("wecom", "hello");
        assertThat(resp.getCode()).isEqualTo(200);
        assertThat(((Map<?, ?>) resp.getData()).get("sent")).isEqualTo(true);
    }
}
