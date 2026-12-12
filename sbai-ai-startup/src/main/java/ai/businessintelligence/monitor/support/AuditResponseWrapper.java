package ai.businessintelligence.monitor.support;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 审计专用响应包装：把响应体前 N 字节暂存到内存缓冲（默认 16KB，超出后停止缓冲、直接透传），
 * 供 {@link AuditInterceptor} 在 afterCompletion 阶段解析业务码。
 *
 * <p>动机：本项目的业务失败统一返回 {@code HTTP 200 + {"code":500,"message":...}}
 * （如 {@code SsoController} 的 LDAP 登录失败），仅按 HTTP 状态判定会把业务失败记成"成功"。
 *
 * <p>设计约束：
 * <ul>
 *   <li><b>不延迟写出</b>——所有字节先写真实流、再镜像进缓冲，业务响应时序不受影响，也无需 copyBodyToResponse；</li>
 *   <li><b>内存上限恒定</b>——审计只需要解析 {@code ApiResponse} 的 code/message（不到 200 字节），
 *       缓冲达到上限即停，CSV/大数据导出不会撑大内存；</li>
 *   <li><b>只在审计路径生效</b>——由 {@link AuditBodyCaptureFilter} 按前缀包装。</li>
 * </ul>
 */
public class AuditResponseWrapper extends HttpServletResponseWrapper {

    /** 缓冲上限：解析 {"code":..,"message":..} 绰绰有余 */
    static final int DEFAULT_CAP_BYTES = 16 * 1024;

    private final int cap;
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private boolean overflow;
    private ServletOutputStream outputStream;
    private PrintWriter writer;

    public AuditResponseWrapper(HttpServletResponse response) {
        this(response, DEFAULT_CAP_BYTES);
    }

    public AuditResponseWrapper(HttpServletResponse response, int cap) {
        super(response);
        this.cap = Math.max(1024, cap);
    }

    /** 已捕获的响应体。字符集取响应声明值；未显式声明（ISO-8859-1 默认值）时按 UTF-8 解码——
     *  Spring 的 JSON 输出为 UTF-8 但常不显式设置字符集，审计解析按 JSON 惯例兜底。 */
    public String capturedBody() {
        Charset charset = StandardCharsets.UTF_8;
        try {
            String name = getResponse().getCharacterEncoding();
            if (name != null && !"ISO-8859-1".equalsIgnoreCase(name)) {
                charset = Charset.forName(name);
            }
        } catch (Exception ignored) {
            // 保持 UTF-8
        }
        return new String(buffer.toByteArray(), charset);
    }

    public boolean isOverflowed() {
        return overflow;
    }

    @Override
    public ServletOutputStream getOutputStream() throws IOException {
        if (outputStream == null) {
            outputStream = new TeeStream(super.getOutputStream());
        }
        return outputStream;
    }

    @Override
    public PrintWriter getWriter() throws IOException {
        if (writer == null) {
            writer = new PrintWriter(new TeeWriter(super.getWriter()), true);
        }
        return writer;
    }

    private synchronized void capture(byte[] b, int off, int len) {
        if (overflow) {
            return;
        }
        int room = cap - buffer.size();
        int n = Math.min(len, room);
        if (n > 0) {
            buffer.write(b, off, n);
        }
        if (buffer.size() >= cap) {
            overflow = true;
        }
    }

    /** 字节流镜像：全部透传，前 cap 字节镜像进缓冲。 */
    private class TeeStream extends ServletOutputStream {
        private final ServletOutputStream delegate;

        TeeStream(ServletOutputStream delegate) {
            this.delegate = delegate;
        }

        @Override
        public void write(int b) throws IOException {
            delegate.write(b);
            capture(new byte[]{(byte) b}, 0, 1);
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            delegate.write(b, off, len);
            capture(b, off, len);
        }

        @Override
        public void flush() throws IOException {
            delegate.flush();
        }

        @Override
        public void close() throws IOException {
            delegate.close();
        }

        @Override
        public boolean isReady() {
            return delegate.isReady();
        }

        @Override
        public void setWriteListener(WriteListener listener) {
            delegate.setWriteListener(listener);
        }
    }

    /** 字符流镜像：透传给真实 writer，同时把字符按默认字符集序列化进缓冲（仅用于审计解析）。 */
    private class TeeWriter extends Writer {
        private final Writer delegate;

        TeeWriter(Writer delegate) {
            this.delegate = delegate;
        }

        @Override
        public void write(char[] cbuf, int off, int len) throws IOException {
            delegate.write(cbuf, off, len);
            byte[] bytes = new String(cbuf, off, len).getBytes(StandardCharsets.UTF_8);
            capture(bytes, 0, bytes.length);
        }

        @Override
        public void flush() throws IOException {
            delegate.flush();
        }

        @Override
        public void close() throws IOException {
            delegate.close();
        }
    }
}
