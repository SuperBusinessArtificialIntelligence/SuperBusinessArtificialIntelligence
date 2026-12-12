package ai.businessintelligence.common;

import java.util.List;

/** 零依赖 CSV 构建工具（RFC 4180：引号转义、逗号/换行包裹）。 */
public final class CsvUtil {

    private CsvUtil() {}

    public static byte[] toCsvBytes(List<String> headers, List<List<Object>> rows) {
        return String.join("\r\n", render(headers, rows)).getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public static List<String> render(List<String> headers, List<List<Object>> rows) {
        List<String> lines = new java.util.ArrayList<>();
        if (headers != null && !headers.isEmpty()) {
            lines.add(renderRow(headers.toArray()));
        }
        if (rows != null) {
            for (List<Object> row : rows) {
                lines.add(renderRow(row == null ? new Object[0] : row.toArray()));
            }
        }
        return lines;
    }

    private static String renderRow(Object[] cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells[i]));
        }
        return sb.toString();
    }

    private static String escape(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }
}
