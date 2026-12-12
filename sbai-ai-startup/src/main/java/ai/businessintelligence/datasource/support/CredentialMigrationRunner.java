package ai.businessintelligence.datasource.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 存量连接凭据加密迁移：应用启动后（DemoDataSeeder 之后）把
 * {@code t_connector_datasource.conn_config_json} 中仍是明文的敏感字段批量加密。
 *
 * <p>幂等：{@link CredentialCipher#encryptConfigJson} 跳过已是 {@code enc:v1:} 密文/掩码/空值的字段，
 * 重复执行无副作用。未配置 {@code SBAI_DS_CRYPTO_KEY} 时跳过并给出提示。
 */
@Component
public class CredentialMigrationRunner {

    private static final Logger log = LoggerFactory.getLogger(CredentialMigrationRunner.class);

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private CredentialCipher cipher;

    @EventListener(ApplicationReadyEvent.class)
    @Order(2)
    public void migrate() {
        if (!cipher.isActive()) {
            log.info("未配置 SBAI_DS_CRYPTO_KEY，跳过连接凭据加密迁移（连接配置保持原样）");
            return;
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, conn_config_json FROM t_connector_datasource WHERE deleted=0");
            int migrated = 0;
            for (Map<String, Object> row : rows) {
                Object id = row.get("id");
                Object json = row.get("conn_config_json");
                if (id == null || json == null) {
                    continue;
                }
                try {
                    String encrypted = cipher.encryptConfigJson(String.valueOf(json));
                    if (!encrypted.equals(String.valueOf(json))) {
                        jdbcTemplate.update(
                            "UPDATE t_connector_datasource SET conn_config_json=? WHERE id=?",
                            encrypted, id);
                        migrated++;
                    }
                } catch (Exception e) {
                    log.warn("数据源 {} 凭据加密迁移失败，跳过：{}", id, e.getMessage());
                }
            }
            log.info("连接凭据加密迁移完成：扫描 {} 条数据源，加密 {} 条", rows.size(), migrated);
        } catch (Exception e) {
            log.warn("连接凭据加密迁移未执行（查询失败）：{}", e.getMessage());
        }
    }
}
