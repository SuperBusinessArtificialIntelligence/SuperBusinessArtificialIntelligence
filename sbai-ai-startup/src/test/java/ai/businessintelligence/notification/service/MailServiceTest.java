package ai.businessintelligence.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

class MailServiceTest {

    @SuppressWarnings("unchecked")
    private MailService serviceWith(JavaMailSender sender, boolean enabled) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        MailService service = new MailService(provider);
        ReflectionTestUtils.setField(service, "enabled", enabled);
        ReflectionTestUtils.setField(service, "from", "sbai@test");
        return service;
    }

    @Test
    @DisplayName("带附件发送：multipart 含文本与附件（PDF 字节透传）")
    void sendWithAttachment() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        when(sender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
        MailService service = serviceWith(sender, true);

        byte[] pdf = new byte[]{1, 2, 3, 4, 5};
        Map<String, Object> result = service.sendWithAttachment("a@b.c", "日报", "见附件", "daily-report.pdf", pdf);

        assertThat(result.get("ok")).isEqualTo(true);
        assertThat(result.get("attachment")).isEqualTo("daily-report.pdf");

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(captor.capture());
        Multipart multipart = (Multipart) captor.getValue().getContent();
        assertThat(multipart.getCount()).isEqualTo(2);
        boolean foundAttachment = false;
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            if (part.getFileName() != null && part.getFileName().contains("daily-report")) {
                foundAttachment = true;
                try (var in = part.getInputStream()) {
                    assertThat(in.readAllBytes()).isEqualTo(pdf);
                }
            }
        }
        assertThat(foundAttachment).as("附件部件必须存在且字节一致").isTrue();
    }

    @Test
    @DisplayName("无附件走简单文本邮件；SMTP 未配置安全跳过")
    void plainAndSkip() {
        JavaMailSender sender = mock(JavaMailSender.class);
        when(sender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
        MailService service = serviceWith(sender, true);

        Map<String, Object> plain = service.send("a@b.c", "hi", "body");
        assertThat(plain.get("ok")).isEqualTo(true);
        verify(sender).send(any(SimpleMailMessage.class));

        MailService unconfigured = serviceWith(sender, false);
        Map<String, Object> skipped = unconfigured.send("a@b.c", "hi", "body");
        assertThat(skipped.get("ok")).isEqualTo(false);
        assertThat(skipped.get("skipped")).isEqualTo(true);

        Map<String, Object> attachmentSkipped = unconfigured.sendWithAttachment("a@b.c", "hi", "body", "f.pdf", new byte[]{1});
        assertThat(attachmentSkipped.get("skipped")).isEqualTo(true);
    }
}
