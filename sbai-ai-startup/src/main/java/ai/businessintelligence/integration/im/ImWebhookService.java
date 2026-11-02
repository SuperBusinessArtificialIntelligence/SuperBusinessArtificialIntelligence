package ai.businessintelligence.integration.im;

import ai.businessintelligence.integration.im.dao.ImConfigDao;
import ai.businessintelligence.integration.im.entity.ImConfig;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** 钉钉/企微/飞书 Webhook 真实推送（未配置时安全跳过）。 */
@Service
public class ImWebhookService {

    private static final Logger log = LoggerFactory.getLogger(ImWebhookService.class);

    @Autowired private ImConfigDao imConfigDao;
    private final RestClient restClient = RestClient.create();

    public Map<String, Object> send(String platform, String message) {
        List<ImConfig> configs = imConfigDao.findAll();
        ImConfig config = configs.stream()
            .filter(c -> platform == null || platform.equalsIgnoreCase(c.getPlatform()))
            .filter(c -> c.getEnabled() == null || c.getEnabled() == 1)
            .filter(c -> c.getWebhookUrl() != null && !c.getWebhookUrl().isBlank())
            .findFirst()
            .orElse(null);
        if (config == null) {
            log.info("IM 推送跳过：platform={} 未配置可用 webhook", platform);
            return Map.of("ok", false, "skipped", true, "message", "未配置 webhook 或未启用");
        }
        try {
            Map<String, Object> payload = buildPayload(config.getPlatform(), message);
            restClient.post()
                .uri(config.getWebhookUrl())
                .body(payload)
                .retrieve()
                .toBodilessEntity();
            return Map.of("ok", true, "platform", config.getPlatform());
        } catch (Exception e) {
            log.warn("IM 推送失败 platform={} : {}", platform, e.getMessage());
            return Map.of("ok", false, "message", e.getMessage() == null ? "send failed" : e.getMessage());
        }
    }

    Map<String, Object> buildPayload(String platform, String message) {
        Map<String, Object> payload = new HashMap<>();
        String p = platform == null ? "" : platform.toLowerCase();
        if (p.contains("ding") || p.contains("钉")) {
            payload.put("msgtype", "text");
            payload.put("text", Map.of("content", message));
        } else if (p.contains("wecom") || p.contains("work") || p.contains("企业微信") || p.contains("qywx")) {
            payload.put("msgtype", "text");
            payload.put("text", Map.of("content", message));
        } else if (p.contains("feishu") || p.contains("lark") || p.contains("飞书")) {
            payload.put("msg_type", "text");
            payload.put("content", Map.of("text", message));
        } else {
            payload.put("msgtype", "text");
            payload.put("text", Map.of("content", message));
            payload.put("msg_type", "text");
            payload.put("content", Map.of("text", message));
        }
        return payload;
    }
}
