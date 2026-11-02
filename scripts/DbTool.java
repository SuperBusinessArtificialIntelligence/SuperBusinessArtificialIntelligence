import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** 用法：
 *  java DbTool wipe          -> DROP 并重建空库 sbai_master
 *  java DbTool counts        -> 打印 33 表演示目标表的 COUNT(*)
 *  java DbTool check <file>  -> 逐行 "table=expect"，全中退出 0，否则退出 1
 * 编译：javac -cp <mysql-connector-j-8.3.0.jar> scripts/DbTool.java
 * 运行：java -cp scripts:<mysql-connector-j-8.3.0.jar> DbTool ...
 */
public class DbTool {
    static final String URL = "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai";
    static final String USER = "root";
    static final String PASS = "password";

    static final String[] TABLES = {
        "t_tenant","t_user","t_user_role","t_connector_datasource","t_olap_cube","sales","marketing",
        "t_etl_pipeline","t_etl_node","t_etl_edge","t_etl_task_run","t_visual_dashboard","t_visual_chart",
        "t_visual_dashboard_chart","t_report_definition","t_metric_definition","t_metric_value",
        "t_ai_agent_session","t_ai_agent_message","t_knowledge_document","t_knowledge_chunk",
        "t_governance_metadata_table","t_governance_metadata_column","t_governance_lineage",
        "t_governance_quality_rule","t_governance_quality_result","t_notification_template",
        "t_notification_record","t_monitor_audit_log","t_system_backup","t_data_entry_form",
        "t_data_entry_record","t_im_config"
    };

    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        String cmd = args.length > 0 ? args[0] : "counts";
        try (Connection c = DriverManager.getConnection(URL, USER, PASS)) {
            switch (cmd) {
                case "wipe":
                    try (Statement s = c.createStatement()) {
                        s.execute("DROP DATABASE IF EXISTS sbai_master");
                        s.execute("CREATE DATABASE sbai_master DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                    }
                    System.out.println("WIPE OK: sbai_master recreated empty");
                    break;
                case "counts":
                    for (String t : TABLES) System.out.println(t + "=" + count(c, t));
                    break;
                case "check": {
                    int bad = 0;
                    for (String line : Files.readAllLines(Paths.get(args[1]))) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        String[] kv = line.split("=");
                        long actual = count(c, kv[0].trim());
                        long expect = Long.parseLong(kv[1].trim());
                        boolean ok = actual == expect;
                        if (!ok) bad++;
                        System.out.println((ok ? "OK  " : "FAIL") + " " + kv[0] + "=" + actual + " (expect " + expect + ")");
                    }
                    System.out.println(bad == 0 ? "CHECK PASS" : "CHECK FAIL: " + bad);
                    System.exit(bad == 0 ? 0 : 1);
                }
                default:
                    System.out.println("unknown cmd: " + cmd);
                    System.exit(2);
            }
        }
    }

    static long count(Connection c, String table) {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM sbai_master." + table)) {
            r.next();
            return r.getLong(1);
        } catch (SQLException e) {
            System.out.println("ERR " + table + ": " + e.getMessage().split("\n")[0]);
            return -1;
        }
    }
}
