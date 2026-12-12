package ai.businessintelligence.monitor.support;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.ServletOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

class AuditResponseWrapperTest {

    @Test
    @DisplayName("写入透传到真实响应，且前缀被捕获")
    void teesThroughAndCaptures() throws Exception {
        MockHttpServletResponse real = new MockHttpServletResponse();
        AuditResponseWrapper wrapper = new AuditResponseWrapper(real, 1024);
        String body = "{\"code\":500,\"message\":\"LDAP login failed\"}";
        wrapper.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
        wrapper.getOutputStream().flush();

        assertThat(real.getContentAsByteArray()).isEqualTo(body.getBytes(StandardCharsets.UTF_8));
        assertThat(wrapper.capturedBody()).isEqualTo(body);
        assertThat(wrapper.isOverflowed()).isFalse();
    }

    @Test
    @DisplayName("超过缓冲上限后停止缓冲，但真实响应完整写出")
    void capsMemory() throws Exception {
        MockHttpServletResponse real = new MockHttpServletResponse();
        AuditResponseWrapper wrapper = new AuditResponseWrapper(real, 1024);
        byte[] chunk = new byte[256];
        java.util.Arrays.fill(chunk, (byte) 'a');
        ServletOutputStream out = wrapper.getOutputStream();
        for (int i = 0; i < 16; i++) { // 4KB >> 1KB cap
            out.write(chunk);
        }
        out.flush();

        assertThat(real.getContentAsByteArray().length).isEqualTo(16 * 256);
        assertThat(wrapper.capturedBody().getBytes(StandardCharsets.UTF_8).length).isLessThanOrEqualTo(1024);
        assertThat(wrapper.isOverflowed()).isTrue();
    }

    @Test
    @DisplayName("字符流路径同样透传且可捕获")
    void writerPath() throws Exception {
        MockHttpServletResponse real = new MockHttpServletResponse();
        AuditResponseWrapper wrapper = new AuditResponseWrapper(real, 1024);
        wrapper.getWriter().write("{\"code\":200}");
        wrapper.getWriter().flush();

        assertThat(real.getContentAsString()).contains("{\"code\":200}");
        assertThat(wrapper.capturedBody()).contains("\"code\":200");
    }
}
