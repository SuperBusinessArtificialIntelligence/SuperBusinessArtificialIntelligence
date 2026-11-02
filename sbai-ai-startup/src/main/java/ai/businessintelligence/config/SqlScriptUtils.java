package ai.businessintelligence.config;

import java.util.ArrayList;
import java.util.List;

public class SqlScriptUtils {
    public static List<String> splitStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : sql.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--")) continue;
            current.append(line).append("\n");
            if (trimmed.endsWith(";")) { statements.add(current.toString().trim()); current.setLength(0); }
        }
        if (current.length() > 0) statements.add(current.toString().trim());
        return statements;
    }
}
