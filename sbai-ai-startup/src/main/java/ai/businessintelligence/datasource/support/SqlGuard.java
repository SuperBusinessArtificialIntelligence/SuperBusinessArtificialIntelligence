package ai.businessintelligence.datasource.support;

import java.util.Locale;
import java.util.Set;

public final class SqlGuard {

    public static final int MAX_SQL_LENGTH = 20000;

    private static final Set<String> READ_ONLY_STARTERS = Set.of("select", "with", "show", "describe", "desc", "explain");

    private static final Set<String> FORBIDDEN_IN_CTE = Set.of(
            "insert", "update", "delete", "merge", "upsert", "replace",
            "drop", "alter", "create", "truncate", "rename",
            "grant", "revoke", "call", "execute",
            "load", "copy", "into", "outfile", "dumpfile",
            "set", "use", "lock", "unlock", "vacuum", "analyze",
            "begin", "commit", "rollback", "savepoint", "shutdown");

    private SqlGuard() {}

    public static void validate(String sql, boolean allowDml) {
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("SQL 不能为空");
        }
        String trimmed = sql.trim();
        if (trimmed.length() > MAX_SQL_LENGTH) {
            throw new IllegalArgumentException("SQL 超过最大长度限制 " + MAX_SQL_LENGTH + " 字符");
        }
        requireSingleStatement(trimmed);
        if (!allowDml) {
            requireReadOnly(trimmed);
        }
    }

    public static void requireSingleStatement(String sql) {
        String stripped = strip(sql);
        int semicolon = stripped.indexOf(';');
        if (semicolon >= 0 && semicolon < stripped.length() - 1) {
            throw new IllegalArgumentException("一次仅允许执行单条 SQL 语句");
        }
    }

    public static void requireReadOnly(String sql) {
        String head = strip(sql).trim();
        while (head.startsWith("(")) {
            head = head.substring(1).trim();
        }
        if (head.isEmpty()) {
            throw new IllegalArgumentException("SQL 不能为空");
        }
        String first = head.split("[\\s(]+", 2)[0].toLowerCase(Locale.ROOT);
        if (!READ_ONLY_STARTERS.contains(first)) {
            throw new IllegalArgumentException(
                    "默认仅允许查询类语句（SELECT/WITH/SHOW/DESCRIBE/EXPLAIN），当前语句以 "
                            + first.toUpperCase(Locale.ROOT) + " 开头");
        }
        if ("with".equals(first)) {
            String lower = head.toLowerCase(Locale.ROOT);
            for (String word : FORBIDDEN_IN_CTE) {
                if (containsWord(lower, word)) {
                    throw new IllegalArgumentException(
                            "CTE 查询中不允许出现 " + word.toUpperCase(Locale.ROOT) + " 等写操作");
                }
            }
        }
    }

    private static boolean containsWord(String text, String word) {
        int idx = text.indexOf(word);
        while (idx >= 0) {
            boolean startOk = idx == 0 || !isWordChar(text.charAt(idx - 1));
            int end = idx + word.length();
            boolean endOk = end >= text.length() || !isWordChar(text.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            idx = text.indexOf(word, idx + 1);
        }
        return false;
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    static String strip(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        boolean single = false;
        boolean backtick = false;
        boolean lineComment = false;
        boolean blockComment = false;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            char next = i + 1 < sql.length() ? sql.charAt(i + 1) : '\0';
            if (lineComment) {
                if (c == '\n') {
                    lineComment = false;
                    out.append(' ');
                }
                continue;
            }
            if (blockComment) {
                if (c == '*' && next == '/') {
                    blockComment = false;
                    i++;
                    out.append(' ');
                }
                continue;
            }
            if (single) {
                if (c == '\'') {
                    if (next == '\'') {
                        i++;
                    } else {
                        single = false;
                    }
                }
                continue;
            }
            if (backtick) {
                if (c == '`') {
                    backtick = false;
                }
                continue;
            }
            if (c == '-' && next == '-') {
                lineComment = true;
                i++;
                continue;
            }
            if (c == '#') {
                lineComment = true;
                continue;
            }
            if (c == '/' && next == '*') {
                blockComment = true;
                i++;
                continue;
            }
            if (c == '\'') {
                single = true;
                continue;
            }
            if (c == '`') {
                backtick = true;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }
}
