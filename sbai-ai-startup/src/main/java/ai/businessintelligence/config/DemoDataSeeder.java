package ai.businessintelligence.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Component
public class DemoDataSeeder {
    @Autowired private JdbcTemplate jdbcTemplate;
    @EventListener(ApplicationReadyEvent.class)
    @Order(1)
    public void seed() {
        try { runScript("db/mysql/demo_data.sql"); runScript("db/mysql/demo_supplement.sql"); } catch (Exception e) {}
    }
    private void runScript(String path) {
        try {
            ClassPathResource resource = new ClassPathResource(path);
            if (!resource.exists()) return;
            String sql = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)).lines().collect(Collectors.joining("\n"));
            for (String stmt : SqlScriptUtils.splitStatements(sql)) {
                String trimmed = stmt.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) { try { jdbcTemplate.execute(trimmed); } catch (Exception ignored) {} }
            }
        } catch (Exception e) {}
    }
}
