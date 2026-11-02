package ai.businessintelligence.integration.im.controller;

import ai.businessintelligence.integration.im.entity.ImConfig;
import ai.businessintelligence.integration.im.dao.ImConfigDao;
import ai.businessintelligence.integration.im.ImWebhookService;
import ai.businessintelligence.common.ApiResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/integration/im")
public class ImController {
    @Autowired private ImConfigDao imConfigDao;
    @Autowired private ImWebhookService imWebhookService;

    @GetMapping("/config")
    public ApiResponse<?> getConfig() { return ApiResponse.ok(imConfigDao.findAll()); }

    @PostMapping("/config")
    public ApiResponse<?> saveConfig(@RequestBody ImConfig config) {
        ImConfig existing = imConfigDao.findByPlatform(config.getPlatform());
        if (existing == null) {
            imConfigDao.insert(config);
        } else {
            imConfigDao.update(config);
        }
        return ApiResponse.ok(imConfigDao.findByPlatform(config.getPlatform()));
    }

    @PostMapping("/test")
    public ApiResponse<?> test(@RequestBody Map<String, String> body) {
        imWebhookService.send(body.getOrDefault("platform", "dingtalk"), body.getOrDefault("message", "SBAI test"));
        return ApiResponse.ok(Map.of("sent", true));
    }
}
