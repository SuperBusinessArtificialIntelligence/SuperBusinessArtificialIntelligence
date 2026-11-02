package ai.businessintelligence.notification.service;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 邮件发送：未配置 spring.mail 时安全降级（仅记录日志），不影响站内信主路径。
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${sbai.mail.from:sbai@local}")
    private String from;

    @Value("${sbai.mail.enabled:false}")
    private boolean enabled;

    public MailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    public boolean isConfigured() {
        return enabled && mailSenderProvider.getIfAvailable() != null;
    }

    /** 发送简单文本邮件；失败不抛出，返回结果供调用方记录。 */
    public Map<String, Object> send(String to, String subject, String body) {
        if (!StringUtils.hasText(to)) {
            return Map.of("ok", false, "message", "收件人为空");
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (!enabled || sender == null) {
            log.info("邮件未启用或未配置 SMTP，跳过发送 to={} subject={}", to, subject);
            return Map.of("ok", false, "skipped", true, "message", "SMTP 未配置，已跳过（站内信仍可用）");
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject == null ? "SBAI 通知" : subject);
            message.setText(body == null ? "" : body);
            sender.send(message);
            return Map.of("ok", true, "to", to);
        } catch (Exception e) {
            log.warn("邮件发送失败 to={} : {}", to, e.getMessage());
            return Map.of("ok", false, "message", e.getMessage() == null ? "send failed" : e.getMessage());
        }
    }
}
