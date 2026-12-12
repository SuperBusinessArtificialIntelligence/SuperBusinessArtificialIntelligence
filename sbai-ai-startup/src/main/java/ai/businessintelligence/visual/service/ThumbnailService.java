package ai.businessintelligence.visual.service;

import ai.businessintelligence.config.JwtProvider;
import ai.businessintelligence.screenshot.ScreenshotClient;
import ai.businessintelligence.visual.dao.DashboardDao;
import ai.businessintelligence.visual.entity.Dashboard;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * 看板缩略图服务（对齐 Superset Thumbnail service）：
 * 调 sbai-shot sidecar 以"服务账号"身份渲染看板视图页，截图转 data URI 写入 thumbnail_url。
 *
 * <p>安全与降级：
 * <ul>
 *   <li>触发方需看板 EDIT 权限（生成要消耗资源且会让作者负责内容呈现）；</li>
 *   <li>渲染身份：JwtProvider 铸造 userId=0 + ROLE_ADMIN 的短期服务 token
 *       （后端鉴权按 claims 判定，管理员豁免 ACL/RLS——渲染需看到全部授权视图；
 *       该 token 只传给内网 sidecar，不对外发放）；</li>
 *   <li>sidecar 未启用/不可用 → IllegalStateException（403/422 语义），绝不阻塞保存等主链路；</li>
 *   <li>缩略图宽 960（data URI 约 50–200KB，随看板列表返回可控）；预热默认每日 05:10。</li>
 * </ul>
 */
@Service
public class ThumbnailService {

    private static final Logger log = LoggerFactory.getLogger(ThumbnailService.class);
    private static final int THUMB_WIDTH = 960;
    private static final int THUMB_HEIGHT = 720;
    private static final long WAIT_MS = 1500;
    /** 渲染身份：合成服务账号（不存在于 t_user），仅内网 sidecar 使用 */
    private static final long SERVICE_USER_ID = 0L;

    @Autowired private ScreenshotClient screenshotClient;
    @Autowired private DashboardDao dashboardDao;
    @Autowired private DashboardAccessService dashboardAccessService;
    @Autowired private JwtProvider jwtProvider;

    /** 生成并持久化缩略图，返回 data URI。 */
    public Map<String, Object> generate(Long dashboardId) {
        Dashboard dashboard = dashboardDao.findById(dashboardId);
        if (dashboard == null) {
            throw new IllegalArgumentException("看板不存在: " + dashboardId);
        }
        dashboardAccessService.assertCanEdit(dashboardId);
        if (!screenshotClient.isAvailable()) {
            throw new IllegalStateException("截图服务未启用（SBAI_SHOT_ENABLED/SBAI_SHOT_SECRET）");
        }
        String token = jwtProvider.generateToken(SERVICE_USER_ID, "sbai-shot-service", List.of("ROLE_ADMIN"));
        byte[] image = screenshotClient.screenshot(
            screenshotClient.dashboardViewUrl(dashboardId), token, THUMB_WIDTH, THUMB_HEIGHT, false, WAIT_MS);
        String dataUri = "data:image/png;base64,"
            + Base64.getEncoder().encodeToString(image);
        dashboard.setThumbnailUrl(dataUri);
        dashboardDao.update(dashboard);
        Map<String, Object> out = new HashMap<>();
        out.put("thumbnailUrl", dataUri);
        out.put("bytes", image.length);
        log.info("看板缩略图已生成 id={} bytes={}", dashboardId, image.length);
        return out;
    }

    /** 每日预热（默认 05:10，SBAI_SHOT_WARM_CRON 可调）：为已配置过缩略图的看板刷新。 */
    @Scheduled(cron = "${sbai.screenshot.warm-cron:0 10 5 * * *}")
    public void warm() {
        if (!screenshotClient.isAvailable()) {
            return;
        }
        List<Dashboard> dashboards = dashboardDao.findAll();
        int ok = 0;
        int failed = 0;
        for (Dashboard dashboard : dashboards) {
            if (dashboard.getThumbnailUrl() == null || dashboard.getThumbnailUrl().isBlank()) {
                continue;
            }
            try {
                Dashboard target = dashboardDao.findById(dashboard.getId());
                if (target == null) {
                    continue;
                }
                String token = jwtProvider.generateToken(SERVICE_USER_ID, "sbai-shot-service", List.of("ROLE_ADMIN"));
                byte[] image = screenshotClient.screenshot(
                    screenshotClient.dashboardViewUrl(target.getId()), token, THUMB_WIDTH, THUMB_HEIGHT, false, WAIT_MS);
                target.setThumbnailUrl("data:image/png;base64," + Base64.getEncoder().encodeToString(image));
                dashboardDao.update(target);
                ok += 1;
            } catch (Exception e) {
                failed += 1;
                log.warn("缩略图预热失败 id={} : {}", dashboard.getId(), e.getMessage());
            }
        }
        if (ok + failed > 0) {
            log.info("缩略图预热完成 ok={} failed={}", ok, failed);
        }
    }

    static byte[] decode(String dataUri) {
        if (dataUri == null || !dataUri.startsWith("data:image/png;base64,")) {
            return new byte[0];
        }
        return Base64.getDecoder().decode(dataUri.substring("data:image/png;base64,".length()).getBytes(StandardCharsets.UTF_8));
    }
}
