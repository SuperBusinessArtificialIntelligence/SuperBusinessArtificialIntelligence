#!/usr/bin/env python3
"""确定性生成 sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql。

规则：
- 单行 INSERT IGNORE（每条语句恰好一行，便于 seeder 按语句计数=行数）
- JSON 一律 json.dumps(ensure_ascii=False) 且断言不含 ';'
- ID 避让 schema 既有种子（见 Global Constraints）
- 语句按拓扑顺序输出（t_tenant ... t_im_config）
"""
import json
import os
import sys

OUT = "sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql"
BCRYPT = "$2a$10$oygc7xnsXsaHHinf47N85.5PR9jUfAcByxckXttcMMOSqDGxw1XOi"

LINES = []


def esc(v):
    return str(v).replace("'", "''")


def lit(v):
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "1" if v else "0"
    if isinstance(v, (int, float)):
        return str(v)
    if isinstance(v, (dict, list)):
        s = json.dumps(v, ensure_ascii=False, separators=(",", ":"))
        assert ";" not in s, "JSON must not contain ';': " + s
        return "'" + esc(s) + "'"
    return "'" + esc(v) + "'"


def ins(table, cols, row):
    assert len(cols) == len(row), (table, cols, row)
    values = ", ".join(lit(v) for v in row)
    LINES.append(f"INSERT IGNORE INTO {table} ({', '.join(cols)}) VALUES ({values});")


def section(title):
    LINES.append("")
    LINES.append(f"-- ============================================================")
    LINES.append(f"-- {title}")
    LINES.append(f"-- ============================================================")


def dt(offset_days, hour=9, minute=0, second=0):
    from datetime import date, timedelta, datetime
    base = date(2024, 1, 1) + timedelta(days=offset_days)
    return datetime(base.year, base.month, base.day, hour, minute, second).strftime("%Y-%m-%d %H:%M:%S")


# ---------- 数据池（固定值，保证确定性） ----------
REGIONS = ["华北", "华东", "华南", "华中", "西南", "西北", "东北"]
PRODUCTS = ["智能音箱", "智能手表", "平板电脑", "蓝牙耳机", "路由器", "智能摄像头"]
CHANNELS = ["线下门店", "电商平台", "分销商", "直营旗舰", "经销商", "线上商城"]
CAMPAIGNS = ["春季大促", "夏季热卖", "秋季上新", "双11狂欢", "年货节", "618大促"]
QUARTERS = [f"{y}-Q{q}" for y in (2024, 2025) for q in (1, 2, 3, 4)]
CONN_TYPES = ["MYSQL", "POSTGRESQL", "CLICKHOUSE", "ORACLE", "SQLSERVER", "MARIADB",
              "DMDB", "KINGBASE", "TIDB", "DORIS", "STARROCKS", "HIVE", "MONGODB",
              "REDIS", "ELASTICSEARCH", "KAFKA", "NEO4J"]
DISPLAY_NAMES = ["张伟", "王芳", "李娜", "刘洋", "陈静", "杨帆", "赵磊", "黄敏", "周涛", "吴强",
                 "徐丽", "孙杰", "马超", "朱婷", "胡军", "郭靖", "林芳", "何平", "高翔", "罗云"]
DASHBOARD_TAGS = ["经营驾驶舱", "销售分析", "营销效果", "供应链", "财务", "人效"]
ACTIONS = ["LOGIN", "LOGOUT", "CREATE", "UPDATE", "DELETE", "QUERY", "EXPORT"]
RES_TYPES = ["dashboard", "datasource", "report", "metric", "etl", "user"]
RULE_TYPES = ["not_null", "uniqueness", "custom_sql", "regex", "range"]
SEVERITIES = ["high", "medium", "low"]
COL_NAMES = ["id", "name", "amount", "status", "created_at", "updated_at"]
COL_TYPES = ["BIGINT", "VARCHAR(128)", "DECIMAL(14,2)", "TINYINT", "DATETIME", "VARCHAR(64)"]


def rol(i, n):
    return i % n


# ---------- 1. t_tenant（10 条，id 2-11） ----------
section("t_tenant（演示租户 10 条，id 2-11）")
TENANTS = [
    ("tenant_huadong", "华东数据科技"), ("tenant_huabei", "华北智能制造"),
    ("tenant_huanan", "华南零售连锁"), ("tenant_xinan", "西南能源集团"),
    ("tenant_huazhong", "华中物流网络"), ("tenant_dongbei", "东北重工集团"),
    ("tenant_xibei", "西北新能源"), ("tenant_dongnan", "东南金融科技"),
    ("tenant_zhongyuan", "中原教育集团"), ("tenant_huanbo", "环渤海生物医药"),
]
for i, (code, name) in enumerate(TENANTS, start=2):
    ins("t_tenant",
        ["id", "tenant_code", "tenant_name", "package_id", "status", "max_users",
         "max_datasources", "max_storage_gb", "expire_date", "theme_config_json",
         "contact_name", "contact_phone", "contact_email", "created_by", "created_at",
         "deleted"],
        [i, code, name, f"PKG-{(i % 3) + 1}", 1 if i % 4 else 3, 500, 80, 200,
         dt(365 + i * 30), {"primaryColor": f"#{(i * 12345) % 0xFFFFFF:06x}"},
         DISPLAY_NAMES[rol(i, 20)], f"138{i:08d}", f"contact{i}@sbai.demo",
         "demo-setup", dt(i * 5), 0])

# ---------- 2. t_user（100 条，id 1-100） ----------
section("t_user（演示账号 3 + 普通用户 97，密码统一 demo123456）")
USERNAME_BY_ID = {1: "admin", 2: "analyst", 3: "demo"}
DNAME_BY_ID = {1: "系统管理员", 2: "数据分析师", 3: "演示用户"}
for uid in range(1, 101):
    uname = USERNAME_BY_ID.get(uid, f"user{uid:03d}")
    dname = DNAME_BY_ID.get(uid, DISPLAY_NAMES[rol(uid, 20)])
    ins("t_user",
        ["id", "username", "password", "display_name", "email", "phone",
         "avatar", "status", "mfa_enabled", "pwd_expire_at", "login_fail_count",
         "last_login_at", "created_by", "created_at", "deleted"],
        [uid, uname, BCRYPT, dname, f"{uname}@sbai.demo",
         f"13{uid % 100:08d}", f"https://sbai.demo/avatar/{uid}.png", 1, 0,
         dt(730), 0, dt(uid * 3, 10, 30), "demo-setup", dt(uid * 2), 0])

# ---------- 3. t_user_role（200 条） ----------
section("t_user_role（100 行 ROLE_USER + 60 行 ROLE_ANALYST + 40 行 ROLE_ADMIN）")
rid = 1
for uid in range(1, 101):
    ins("t_user_role", ["id", "user_id", "role_id", "created_at"], [rid, uid, 3, dt(uid)])
    rid += 1
for uid in range(1, 61):
    ins("t_user_role", ["id", "user_id", "role_id", "created_at"], [rid, uid, 2, dt(uid)])
    rid += 1
for uid in range(1, 41):
    ins("t_user_role", ["id", "user_id", "role_id", "created_at"], [rid, uid, 1, dt(uid)])
    rid += 1
assert rid - 1 == 200

# ---------- 4. t_connector_datasource（100 条，id 2-101） ----------
section("t_connector_datasource（100 条，id 2-101）")
for i in range(2, 102):
    tc = CONN_TYPES[rol(i, len(CONN_TYPES))]
    port = {"MYSQL": 3306, "POSTGRESQL": 5432, "CLICKHOUSE": 8123, "ORACLE": 1521,
            "SQLSERVER": 1433, "MARIADB": 3306, "DMDB": 5236, "KINGBASE": 54321,
            "TIDB": 4000, "DORIS": 9030, "STARROCKS": 9030, "HIVE": 10000,
            "MONGODB": 27017, "REDIS": 6379, "ELASTICSEARCH": 9200, "KAFKA": 9092,
            "NEO4J": 7687}.get(tc, 3306)
    if tc == "MYSQL":
        cfg = {"host": "localhost", "port": str(port), "database": "sbai_master",
               "username": "root", "password": "password"}
    else:
        cfg = {"host": f"db{i - 1:02d}.sbai.demo", "port": str(port),
               "database": f"demo_db{i - 1:02d}", "username": "sbai", "password": "Sbai@2026!"}
    ins("t_connector_datasource",
        ["id", "name", "type_code", "conn_config_json", "description",
         "health_status", "last_heartbeat_at", "created_by", "created_at", "deleted"],
        [i, f"演示数据源{i - 1:02d}", tc, cfg,
         f"{tc} 演示数据源 {i - 1}", 1, dt(i * 2, 8, 15), "demo-setup", dt(i * 2), 0])

# ---------- 5. t_olap_cube（100 条，id 3-102） ----------
section("t_olap_cube（100 条，id 3-102）")
for i in range(3, 103):
    src = "sales" if rol(i, 2) == 0 else "marketing"
    dims = ["Region", "Product", "Time"] if src == "sales" else ["Channel", "Campaign", "Time"]
    measures = ["Revenue", "Quantity", "Profit"] if src == "sales" else ["Impressions", "Clicks", "Conversions", "Spend"]
    ins("t_olap_cube",
        ["id", "name", "description", "source_table", "dimensions_json",
         "measures_json", "status", "created_by", "created_at", "deleted"],
        [i, f"多维分析模型{i - 2:02d}", f"{src} 分析模型 {i - 2}", src, dims, measures,
         1, "demo-setup", dt(i * 2), 0])

# ---------- 6. sales（100 条，id 17-116） ----------
section("sales（100 条，id 17-116，列名与 schema 一致）")
for i in range(17, 117):
    region = REGIONS[rol(i, len(REGIONS))]
    product = PRODUCTS[rol(i, len(PRODUCTS))]
    quarter = QUARTERS[rol(i, len(QUARTERS))]
    revenue = round(40000 + rol(i * 7, 4000) * 100, 2)
    qty = 300 + rol(i * 13, 900)
    ins("sales",
        ["id", "Region", "Product", "Time", "Revenue", "Quantity", "Profit"],
        [i, region, product, quarter, revenue, qty, round(revenue * 0.24, 2)])

# ---------- 7. marketing（100 条，id 9-108） ----------
section("marketing（100 条，id 9-108）")
for i in range(9, 109):
    ins("marketing",
        ["id", "Channel", "Campaign", "Time", "Impressions", "Clicks", "Conversions", "Spend"],
        [i, CHANNELS[rol(i, len(CHANNELS))], CAMPAIGNS[rol(i, len(CAMPAIGNS))],
         QUARTERS[rol(i, len(QUARTERS))], 50000 + rol(i * 11, 500000),
         800 + rol(i * 17, 8000), 20 + rol(i * 5, 400), round(3000 + rol(i * 3, 2000) * 10, 2)])

# ---------- 8. t_etl_pipeline（100 条） ----------
section("t_etl_pipeline（100 条，id 1-100）")
for i in range(1, 101):
    dag = {"nodes": ["source", "transform", "load"], "edges": [["source", "transform"], ["transform", "load"]]}
    ins("t_etl_pipeline",
        ["id", "name", "description", "dag_definition_json", "schedule_cron",
         "run_mode", "status", "last_run_at", "created_by", "created_at", "deleted"],
        [i, f"ETL流水线{i:02d}", f"演示 ETL {i}", dag, "0 0 2 * * ?",
         "batch", rol(i, 4), dt(i * 3, 2, 0, 0), "demo-setup", dt(i * 3), 0])

# ---------- 9. t_etl_node（300 条，3/流水线） ----------
section("t_etl_node（300 条，3/流水线）")
for i in range(1, 301):
    pid = (i - 1) // 3 + 1
    t = ["source", "transform", "load"][(i - 1) % 3]
    ins("t_etl_node",
        ["id", "pipeline_id", "node_id", "type", "config_json", "position_json"],
        [i, pid, f"node_{pid}_{t}", t,
         {"type": t, "table": "sales" if t == "source" else "result",
          "sql": f"SELECT * FROM t WHERE id < {pid * 100}"},
         {"x": 100 + (i % 3) * 180, "y": 120 + (pid % 5) * 60}])

# ---------- 10. t_etl_edge（200 条，2/流水线） ----------
section("t_etl_edge（200 条，2/流水线）")
for i in range(1, 201):
    pid = (i - 1) // 2 + 1
    pairs = [("source", "transform"), ("transform", "load")]
    s, t = pairs[(i - 1) % 2]
    ins("t_etl_edge",
        ["id", "pipeline_id", "edge_id", "source_node_id", "target_node_id"],
        [i, pid, f"edge_{pid}_{s}_{t}", f"node_{pid}_{s}", f"node_{pid}_{t}"])

# ---------- 11. t_etl_task_run（300 条，3/流水线） ----------
section("t_etl_task_run（300 条，3/流水线）")
for i in range(1, 301):
    pid = (i - 1) // 3 + 1
    st = [1, 2, 0][(i - 1) % 3]
    ins("t_etl_task_run",
        ["id", "pipeline_id", "status", "started_at", "finished_at", "log", "error_message"],
        [i, pid, st, dt(i * 2, 2, 0, 0),
         dt(i * 2, 2, 0, 30) if st != 0 else None,
         f"task run {i} for pipeline {pid}",
         "timeout" if st == 0 else None])

# ---------- 12. t_visual_dashboard（100 条） ----------
section("t_visual_dashboard（100 条，id 1-100）")
for i in range(1, 101):
    layout = [{"i": f"chart{i}", "x": 0, "y": 0, "w": 6, "h": 4}]
    ins("t_visual_dashboard",
        ["id", "name", "description", "layout_json", "auto_refresh_seconds",
         "share_status", "tags", "thumbnail_url", "created_by", "created_at", "deleted"],
        [i, f"经营驾驶舱{i:02d}", f"演示仪表盘 {i}", layout, 30,
         rol(i, 2), DASHBOARD_TAGS[rol(i, len(DASHBOARD_TAGS))],
         f"/thumbnails/dash_{i:02d}.png", "demo-setup", dt(i * 2), 0])

# ---------- 13. t_visual_chart（100 条） ----------
section("t_visual_chart（100 条，id 1-100，data_source_id 指向 2-101）")
CHART_TYPES = ["bar", "line", "pie", "scatter", "area"]
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_visual_chart",
        ["id", "name", "description", "chart_type", "data_source_id",
         "dataset_config_json", "chart_config_json", "created_by", "created_at", "deleted"],
        [i, f"图表{i:02d}", f"演示图表 {i}", CHART_TYPES[rol(i, len(CHART_TYPES))], ds,
         {"table": "sales", "fields": ["Time", "Revenue"]},
         {"xAxis": "Time", "yAxis": ["Revenue"], "legend": True},
         "demo-setup", dt(i * 2), 0])

# ---------- 14. t_visual_dashboard_chart（200 条，2/仪表盘） ----------
section("t_visual_dashboard_chart（200 条，2/仪表盘，uk(dashboard_id, chart_id) 唯一）")
i = 1
for d in range(1, 101):
    for c in (d, (d % 100) + 1):
        ins("t_visual_dashboard_chart",
            ["id", "dashboard_id", "chart_id", "position_json", "created_at"],
            [i, d, c, {"x": 0, "y": 0, "w": 6, "h": 4}, dt(d)])
        i += 1
assert i - 1 == 200

# ---------- 15. t_report_definition（100 条） ----------
section("t_report_definition（100 条，id 1-100）")
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_report_definition",
        ["id", "name", "description", "report_type", "data_source_id",
         "template_config_json", "schedule_cron", "export_format", "status",
         "created_by", "created_at", "deleted"],
        [i, f"业务报表{i:02d}", f"演示报表 {i}", ["tabular", "summary", "chart"][rol(i, 3)], ds,
         {"header": f"报表 {i}", "footer": "SBAI 演示"}, "0 0 8 * * MON",
         "pdf", rol(i, 2), "demo-setup", dt(i * 2), 0])

# ---------- 16. t_metric_definition（100 条） ----------
section("t_metric_definition（100 条，id 1-100，code 唯一）")
AGGS = ["SUM", "AVG", "COUNT", "DISTINCT", "MIN", "MAX"]
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_metric_definition",
        ["id", "code", "name", "description", "expression", "aggregation_type",
         "data_source_id", "source_table", "dimension_fields", "filter_condition", "unit",
         "refresh_interval", "status", "created_by", "created_at", "deleted"],
        [i, f"METRIC_{i:03d}", f"指标{i:02d}", f"演示指标 {i}", "SUM(Revenue)",
         AGGS[rol(i, len(AGGS))], ds, "sales", "[\"Region\",\"Product\"]", "1=1",
         ["元", "件", "%"][rol(i, 3)], 3600, 1, "demo-setup", dt(i * 2), 0])

# ---------- 17. t_metric_value（400 条，4/指标） ----------
section("t_metric_value（400 条，4/指标）")
PERIODS = ["hourly", "daily", "weekly", "monthly"]
for i in range(1, 401):
    mid = (i - 1) // 4 + 1
    p = PERIODS[(i - 1) % 4]
    ins("t_metric_value",
        ["id", "metric_id", "value", "dimension_values_json", "period_type",
         "period_start", "period_end", "calculated_at"],
        [i, mid, round(rol(i * 31, 2000000) / 100, 4), {"Region": REGIONS[rol(i, len(REGIONS))]},
         p, dt(i * 2, 0, 0, 0), dt(i * 2 + 1, 0, 0, 0), dt(i * 2 + 1, 1, 0, 0)])

# ---------- 18. t_ai_agent_session（100 条） ----------
section("t_ai_agent_session（100 条，id 1-100，user_id 1-100）")
AGENT_TYPES = ["DATA_ANALYSIS", "NL2SQL", "CHART_RECOMMEND", "INSIGHT", "PREDICT"]
for i in range(1, 101):
    ins("t_ai_agent_session",
        ["id", "user_id", "title", "agent_type", "context_json", "status",
         "created_by", "created_at", "deleted"],
        [i, i, f"分析会话{i}", AGENT_TYPES[rol(i, len(AGENT_TYPES))],
         {"topic": "销售趋势"}, 1, "demo-setup", dt(i * 2), 0])

# ---------- 19. t_ai_agent_message（300 条，3/会话） ----------
section("t_ai_agent_message（300 条，3/会话）")
for i in range(1, 301):
    sid = (i - 1) // 3 + 1
    role = ["user", "assistant", "system"][(i - 1) % 3]
    mtype = ["text", "sql", "json"][(i - 1) % 3]
    content = {"user": f"请分析第 {sid} 个会话的销售趋势", "assistant": "已生成分析结论",
               "system": "会话上下文就绪"}[role]
    ins("t_ai_agent_message",
        ["id", "session_id", "role", "message_type", "content", "metadata_json",
         "tokens_used", "created_at"],
        [i, sid, role, mtype, content, {"model": "gpt-4"}, 128, dt(i * 2)])

# ---------- 20. t_knowledge_document（100 条） ----------
section("t_knowledge_document（100 条，id 1-100）")
DOC_TYPES = ["PDF", "Excel", "Word", "PPT", "HTML", "TXT", "MD"]
for i in range(1, 101):
    ins("t_knowledge_document",
        ["id", "name", "type", "size", "status", "chunk_count", "file_path",
         "created_by", "created_at", "deleted"],
        [i, f"数据资产文档{i:02d}", DOC_TYPES[rol(i, len(DOC_TYPES))], 102400 + i * 1000,
         "indexed", 2, f"/docs/demo_{i:02d}.pdf", "demo-setup", dt(i * 2), 0])

# ---------- 21. t_knowledge_chunk（200 条，2/文档） ----------
section("t_knowledge_chunk（200 条，2/文档）")
for i in range(1, 201):
    ins("t_knowledge_chunk",
        ["id", "document_id", "chunk_index", "content", "created_at"],
        [i, (i - 1) // 2 + 1, (i - 1) % 2, f"知识片段 {i}（文档 {(i - 1) // 2 + 1} 第 {(i - 1) % 2 + 1} 段）", dt(i)])

# ---------- 22. t_governance_metadata_table（100 条） ----------
section("t_governance_metadata_table（100 条，id 1-100，datasource_id 2-101）")
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_governance_metadata_table",
        ["id", "datasource_id", "schema_name", "table_name", "table_comment",
         "table_type", "row_count", "size_bytes", "sync_status", "last_sync_at",
         "created_by", "created_at", "deleted"],
        [i, ds, "sbai_demo", f"biz_table_{i:02d}", f"演示业务表 {i}", "TABLE",
         1000 + i * 10, (1 << 20) + i * 4096, 1, dt(i * 3), "demo-setup", dt(i * 2), 0])

# ---------- 23. t_governance_metadata_column（300 条，3/表） ----------
section("t_governance_metadata_column（300 条，3/表）")
for i in range(1, 301):
    tid = (i - 1) // 3 + 1
    pos = (i - 1) % 3 + 1
    ins("t_governance_metadata_column",
        ["id", "table_id", "column_name", "column_type", "column_comment", "nullable",
         "primary_key", "default_value", "ordinal_position", "deleted"],
        [i, tid, COL_NAMES[rol(i, len(COL_NAMES))], COL_TYPES[rol(i, len(COL_TYPES))],
         f"列 {i} 注释", 1 if pos != 1 else 0, 1 if pos == 1 else 0, None, pos, 0])

# ---------- 24. t_governance_lineage（200 条，2/表） ----------
section("t_governance_lineage（200 条，2/表）")
TRANSFORMS = ["direct", "transform", "aggregate", "filter", "join"]
for i in range(1, 201):
    src = (i - 1) // 2 + 1
    tgt = ((i - 1) // 2 + 50) % 100 + 1
    ins("t_governance_lineage",
        ["id", "source_table_id", "source_column", "target_table_id",
         "target_column", "transformation_type", "etl_task_id", "created_by", "created_at", "deleted"],
        [i, src, "amount", tgt, "total_amount", TRANSFORMS[rol(i, len(TRANSFORMS))],
         (i - 1) // 2 + 1, "demo-setup", dt(i), 0])

# ---------- 25. t_governance_quality_rule（100 条） ----------
section("t_governance_quality_rule（100 条，id 1-100，target_table_id 1-100）")
for i in range(1, 101):
    ins("t_governance_quality_rule",
        ["id", "name", "description", "rule_type", "target_table_id",
         "target_column", "rule_config_json", "severity", "schedule_cron", "status",
         "created_by", "created_at", "deleted"],
        [i, f"质量规则{i:02d}", f"演示质量规则 {i}", RULE_TYPES[rol(i, len(RULE_TYPES))],
         i, "amount", {"min": 0}, SEVERITIES[rol(i, len(SEVERITIES))],
         "0 0 3 * * ?", 1, "demo-setup", dt(i * 2), 0])

# ---------- 26. t_governance_quality_result（300 条，3/规则） ----------
section("t_governance_quality_result（300 条，3/规则）")
RES_STATUS = ["pass", "fail", "error"]
for i in range(1, 301):
    rl = (i - 1) // 3 + 1
    st = RES_STATUS[(i - 1) % 3]
    ins("t_governance_quality_result",
        ["id", "rule_id", "run_id", "status", "actual_value", "expected_value",
         "error_count", "total_count", "error_sample_json", "checked_at", "created_at"],
        [i, rl, f"run_{i:05d}", st, "1000", ">=0", 0 if st == "pass" else 5,
         1000, [] if st == "pass" else [{"id": i}], dt(i * 2, 3, 0, 0), dt(i * 2)])

# ---------- 27. t_notification_template（5 条，id 1-5） ----------
section("t_notification_template（5 条，id 1-5）")
TPL = [
    ("TPL_LOGIN", "登录提醒", "email", "登录成功通知", "您的账号 {username} 于 {time} 登录", ["username", "time"]),
    ("TPL_ALERT", "告警通知", "webhook", "指标告警", "指标 {metric} 超过阈值 {threshold}", ["metric", "threshold"]),
    ("TPL_DAILY", "日报推送", "email", "每日数据日报", "今日关键指标：{summary}", ["summary"]),
    ("TPL_SMS", "短信验证", "sms", "验证码", "您的验证码是 {code}", ["code"]),
    ("TPL_INAPP", "站内信", "in-app", "系统消息", "您有一条新消息：{message}", ["message"]),
]
for i, (code, name, channel, subj, content, params) in enumerate(TPL, start=1):
    ins("t_notification_template",
        ["id", "code", "name", "channel", "subject_template", "content_template",
         "params_schema_json", "created_by", "created_at", "deleted"],
        [i, code, name, channel, subj, content, params, "demo-setup", dt(i), 0])

# ---------- 28. t_notification_record（100 条） ----------
section("t_notification_record（100 条，id 1-100）")
NTYPES = ["system", "alert", "daily", "weekly"]
for i in range(1, 101):
    st = rol(i, 2)
    ins("t_notification_record",
        ["id", "user_id", "type", "title", "content", "channel", "status",
         "read_flag", "sent_at", "read_at", "created_at"],
        [i, i, NTYPES[rol(i, len(NTYPES))], f"通知 {i}", f"演示通知内容 {i}",
         ["email", "in-app", "webhook"][rol(i, 3)], st, rol(i, 2),
         dt(i * 2, 9) if st else None, dt(i * 2, 18) if rol(i, 2) else None, dt(i * 2)])

# ---------- 29. t_monitor_audit_log（100 条） ----------
section("t_monitor_audit_log（100 条，id 1-100）")
for i in range(1, 101):
    uname = USERNAME_BY_ID.get(i, f"user{i:03d}")
    ins("t_monitor_audit_log",
        ["id", "user_id", "username", "action", "resource_type",
         "resource_id", "detail_json", "client_ip", "user_agent", "duration", "status", "created_at"],
        [i, i, uname, ACTIONS[rol(i, len(ACTIONS))], RES_TYPES[rol(i, len(RES_TYPES))],
         str((i % 100) + 1), {"note": f"操作 {i}"}, f"192.168.1.{rol(i, 255)}",
         "Mozilla/5.0 (Macintosh)", rol(i * 37, 3000), 1, dt(i * 2)])

# ---------- 30. t_system_backup（20 条，id 1-20） ----------
section("t_system_backup（20 条，id 1-20）")
for i in range(1, 21):
    ins("t_system_backup",
        ["id", "type", "status", "file_path", "file_size", "started_at", "finished_at",
         "created_by", "created_at"],
        [i, "full" if rol(i, 3) == 0 else "incremental", 1, f"/backups/sbai_{i:02d}.sql",
         50 * (1 << 20) + i * (1 << 20), dt(i * 5, 1), dt(i * 5, 1, 30), "system", dt(i * 5)])

# ---------- 31. t_data_entry_form（100 条） ----------
section("t_data_entry_form（100 条，id 1-100，datasource_id 2-101）")
for i in range(1, 101):
    ds = (i % 100) + 2
    ins("t_data_entry_form",
        ["id", "name", "description", "datasource_id", "target_table",
         "schema_json", "status", "created_by", "created_at", "deleted"],
        [i, f"填报表单{i:02d}", f"演示填报表单 {i}", ds, f"biz_table_{i:02d}",
         {"fields": [{"name": "amount", "type": "number"}, {"name": "remark", "type": "string"}]},
         1, "demo-setup", dt(i * 2), 0])

# ---------- 32. t_data_entry_record（200 条，2/表单） ----------
section("t_data_entry_record（200 条，2/表单）")
for i in range(1, 201):
    ins("t_data_entry_record",
        ["id", "form_id", "data_json", "status", "created_by", "created_at"],
        [i, (i - 1) // 2 + 1, {"amount": rol(i * 29, 100000), "remark": f"记录 {i}"},
         1, f"user{(i - 1) // 2 + 1:03d}", dt(i * 2)])

# ---------- 33. t_im_config（4 条，id 1-4） ----------
section("t_im_config（4 条，id 1-4，platform 唯一）")
for i, plat in enumerate(["dingtalk", "feishu", "wecom", "slack"], start=1):
    ins("t_im_config",
        ["id", "platform", "webhook_url", "secret", "enabled",
         "created_by", "created_at"],
        [i, plat, f"https://open.sbai.demo/webhook/{plat}", f"secret_{plat}", 1,
         "demo-setup", dt(i)])


def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    out = os.path.join(root, OUT)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8") as f:
        f.write("-- SBAI 演示数据（Demo Data）\n")
        f.write("-- 生成器：scripts/gen_demo_data.py（确定性，可复现）\n")
        f.write("-- 幂等：INSERT IGNORE + 固定 ID；TOP_UP 档避开 schema 既有种子\n")
        f.write("\n".join(LINES))
        f.write("\n")
    print(f"generated {out}: {len(LINES) - len([l for l in LINES if l.startswith('--') or not l.strip()])} statements")


if __name__ == "__main__":
    main()
