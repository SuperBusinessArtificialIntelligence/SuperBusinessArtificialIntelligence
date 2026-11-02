#!/usr/bin/env python3
"""静态校验 demo_data.sql：
1) 每表 INSERT 行数 == 期望值（33 表）
2) 语句均为单行 INSERT IGNORE INTO <table>
3) 文件内表顺序 == 拓扑顺序
4) JSON 列不含分号 ';'
5) FK 子集：user_role.user_id ⊆ t_user.id；role_id ∈ {1,2,3}；chart.data_source_id ⊆ datasource.id；
   dashboard_chart.dashboard_id/chart_id ⊆ 各自 id 集；metric_value.metric_id ⊆ metric_def.id；
   message.session_id ⊆ session.id；chunk.document_id ⊆ doc.id；column.table_id ⊆ meta_table.id；
   lineage.source/target_table_id ⊆ meta_table.id；quality_result.rule_id ⊆ quality_rule.id；
   record.form_id ⊆ form.id；notification.user_id / audit.user_id ⊆ user.id
6) ID 避让：sales≥17、marketing≥9、datasource≥2、olap_cube≥3、tenant≥2
7) INSERT 列 ⊆ schema.sql 对应表列（防止生成器列漂移）
"""
import re
import sys
from collections import OrderedDict

SQL = "sbai-ai-startup/src/main/resources/db/mysql/demo_data.sql"

EXPECTED = OrderedDict([
    ("t_tenant", 10), ("t_user", 100), ("t_user_role", 200),
    ("t_connector_datasource", 100), ("t_olap_cube", 100),
    ("sales", 100), ("marketing", 100),
    ("t_etl_pipeline", 100), ("t_etl_node", 300), ("t_etl_edge", 200), ("t_etl_task_run", 300),
    ("t_visual_dashboard", 100), ("t_visual_chart", 100), ("t_visual_dashboard_chart", 200),
    ("t_report_definition", 100),
    ("t_metric_definition", 100), ("t_metric_value", 400),
    ("t_ai_agent_session", 100), ("t_ai_agent_message", 300),
    ("t_knowledge_document", 100), ("t_knowledge_chunk", 200),
    ("t_governance_metadata_table", 100), ("t_governance_metadata_column", 300),
    ("t_governance_lineage", 200), ("t_governance_quality_rule", 100), ("t_governance_quality_result", 300),
    ("t_notification_template", 5), ("t_notification_record", 100), ("t_monitor_audit_log", 100),
    ("t_system_backup", 20), ("t_data_entry_form", 100), ("t_data_entry_record", 200),
    ("t_im_config", 4),
])

# (列名, 值类型: 'id' 取 INSERT 的第一个列值) -> 父表 id 集
FK_RULES = [
    ("t_user_role", {"user_id": "t_user", "role_id": "const:{1,2,3}"}),
    ("t_visual_chart", {"data_source_id": "t_connector_datasource"}),
    ("t_visual_dashboard_chart", {"dashboard_id": "t_visual_dashboard", "chart_id": "t_visual_chart"}),
    ("t_report_definition", {"data_source_id": "t_connector_datasource"}),
    ("t_metric_definition", {"data_source_id": "t_connector_datasource"}),
    ("t_metric_value", {"metric_id": "t_metric_definition"}),
    ("t_ai_agent_session", {"user_id": "t_user"}),
    ("t_ai_agent_message", {"session_id": "t_ai_agent_session"}),
    ("t_knowledge_chunk", {"document_id": "t_knowledge_document"}),
    ("t_governance_metadata_table", {"datasource_id": "t_connector_datasource"}),
    ("t_governance_metadata_column", {"table_id": "t_governance_metadata_table"}),
    ("t_governance_lineage", {"source_table_id": "t_governance_metadata_table",
                              "target_table_id": "t_governance_metadata_table"}),
    ("t_governance_quality_rule", {"target_table_id": "t_governance_metadata_table"}),
    ("t_governance_quality_result", {"rule_id": "t_governance_quality_rule"}),
    ("t_notification_record", {"user_id": "t_user"}),
    ("t_monitor_audit_log", {"user_id": "t_user"}),
    ("t_data_entry_record", {"form_id": "t_data_entry_form"}),
]

JSON_COLS = {
    "t_tenant": {"theme_config_json"}, "t_connector_datasource": {"conn_config_json"},
    "t_olap_cube": {"dimensions_json", "measures_json"},
    "t_etl_pipeline": {"dag_definition_json"},
    "t_etl_node": {"config_json", "position_json"},
    "t_visual_dashboard": {"layout_json"},
    "t_visual_chart": {"dataset_config_json", "chart_config_json"},
    "t_visual_dashboard_chart": {"position_json"},
    "t_report_definition": {"template_config_json"},
    "t_metric_definition": {"dimension_fields"},
    "t_metric_value": {"dimension_values_json"},
    "t_ai_agent_session": {"context_json"}, "t_ai_agent_message": {"metadata_json"},
    "t_governance_quality_rule": {"rule_config_json"},
    "t_governance_quality_result": {"error_sample_json"},
    "t_notification_template": {"params_schema_json"},
    "t_data_entry_form": {"schema_json"}, "t_data_entry_record": {"data_json"},
    "t_monitor_audit_log": {"detail_json"},
}


def split_row_values(values_part):
    """解析 VALUES (...)：返回按列拆分的原始字符串列表（含引号）。"""
    parts = []
    depth = 0
    cur = ""
    in_q = None
    i = 0
    while i < len(values_part):
        c = values_part[i]
        if in_q:
            cur += c
            if c == in_q:
                if i + 1 < len(values_part) and values_part[i + 1] == in_q:
                    cur += values_part[i + 1]
                    i += 2
                    continue
                in_q = None
            i += 1
            continue
        if c in "'\"":
            in_q = c
            cur += c
        elif c == "(":
            depth += 1
            cur += c
        elif c == ")":
            depth -= 1
            cur += c
        elif c == "," and depth == 0:
            parts.append(cur.strip())
            cur = ""
        else:
            cur += c
        i += 1
    if cur.strip():
        parts.append(cur.strip())
    return parts


def unquote(v):
    v = v.strip()
    if v == "NULL":
        return None
    if len(v) >= 2 and v[0] == "'" and v[-1] == "'":
        return v[1:-1].replace("''", "'")
    return v


def parse_insert(stmt):
    m = re.match(r"INSERT IGNORE INTO (\w+) \(([^)]*)\) VALUES \(([\s\S]*)\)", stmt)
    if not m:
        return None
    table, cols, values = m.group(1), m.group(2), m.group(3)
    cols = [c.strip() for c in cols.split(",")]
    # values 部分去掉最外层右括号已在正则消耗，但内部可能有多层括号（JSON）
    inner = values[: values.rfind(")")] if values.endswith(")") else values
    row = split_row_values(inner)
    assert len(row) == len(cols), f"{table}: cols={len(cols)} row={len(row)}"
    return table, cols, [unquote(v) for v in row]


def main():
    failures = []
    with open(SQL, encoding="utf-8") as f:
        stmts = [l.rstrip("\n") for l in f if l.strip() and not l.lstrip().startswith("--")]

    parsed = []
    for l in stmts:
        p = parse_insert(l)
        if p is None:
            failures.append(f"not an INSERT IGNORE: {l[:80]}")
            continue
        parsed.append(p)

    # 1+2) 行数与单行 INSERT
    counts = {}
    for table, cols, row in parsed:
        counts[table] = counts.get(table, 0) + 1
    if set(counts.keys()) != set(EXPECTED.keys()):
        failures.append(f"table set mismatch: got {sorted(counts)}, want {sorted(EXPECTED)}")
    for t, want in EXPECTED.items():
        if counts.get(t, 0) != want:
            failures.append(f"{t}: rows={counts.get(t, 0)} want={want}")

    # 3) 顺序
    order = list(dict.fromkeys(t for t, _, _ in parsed))
    if order != list(EXPECTED.keys()):
        failures.append(f"order mismatch: {order}")

    # 4) JSON 列无分号
    for table, cols, row in parsed:
        for cname, cval in zip(cols, row):
            if table in JSON_COLS and cname in JSON_COLS[table] and cval is not None:
                if ";" in cval:
                    failures.append(f"{table}.{cname} contains ';': {cval[:80]}")

    # id 集（每表首列为 id）
    id_sets = {t: set(row[0] for tt, cc, row in parsed if tt == t) for t in EXPECTED}
    # 5) FK 子集
    for table, colmap in FK_RULES:
        tcols = {c: i for i, c in enumerate(next(cc for tt, cc, _ in parsed if tt == table))}
        for col, ref in colmap.items():
            for tt, cc, row in parsed:
                if tt != table:
                    continue
                if col not in tcols:
                    failures.append(f"{table} missing col {col}")
                    break
                val = row[tcols[col]]
                if ref.startswith("const:"):
                    allowed = {int(x) for x in ref[len("const:"):].strip("{}").split(",")}
                    if val is None or int(val) not in allowed:
                        failures.append(f"{table}.{col}={val} not in {allowed}")
                else:
                    parent = ref
                    if val not in id_sets.get(parent, set()):
                        failures.append(f"{table}.{col}={val} not in {parent}.id")

    # 6) ID 避让
    min_ids = {"sales": 17, "marketing": 9, "t_connector_datasource": 2,
               "t_olap_cube": 3, "t_tenant": 2}
    for t, lo in min_ids.items():
        ids = {int(x) for x in id_sets.get(t, set()) if x is not None}
        if ids and min(ids) < lo:
            failures.append(f"{t}: min id {min(ids)} < {lo} (collides with schema seed)")

    # 7) INSERT 列必须存在于 schema.sql（防止生成器列漂移）
    schema_path = "sbai-ai-startup/src/main/resources/db/mysql/schema.sql"
    schema_cols = {}
    with open(schema_path, encoding="utf-8") as f:
        schema_sql = f.read()
    for m in re.finditer(r"CREATE TABLE IF NOT EXISTS (\w+) \(([\s\S]*?)\) ENGINE", schema_sql):
        tname, body = m.group(1), m.group(2)
        cols = set()
        for line in body.splitlines():
            cm = re.match(r"\s*(\w+)\s+(BIGINT|INT|TINYINT|SMALLINT|MEDIUMINT|VARCHAR|CHAR|DECIMAL|NUMERIC|JSON|DATETIME|TIMESTAMP|DATE|TIME|TEXT|LONGTEXT|MEDIUMTEXT|DOUBLE|FLOAT|BOOLEAN|BLOB)", line)
            if cm:
                cols.add(cm.group(1))
        schema_cols[tname] = cols
    for table, cols, _row in parsed:
        if table not in schema_cols:
            failures.append(f"{table}: not found in schema.sql")
            continue
        unknown = [c for c in cols if c not in schema_cols[table]]
        if unknown:
            failures.append(f"{table}: columns not in schema.sql: {unknown}")

    if failures:
        print("VERIFY FAILED")
        for x in failures[:60]:
            print(" -", x)
        print(f"total failures: {len(failures)}")
        sys.exit(1)
    print(f"VERIFY OK: {len(parsed)} statements, {len(EXPECTED)} tables, all checks passed")


if __name__ == "__main__":
    main()
