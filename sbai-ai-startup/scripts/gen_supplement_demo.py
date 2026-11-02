#!/usr/bin/env python3
"""Generate supplementary demo data for all SBAI functional areas (10 records each)."""
import random

random.seed(42)

lines = []
lines.append("")
lines.append("-- ============================================================")
lines.append("-- 补充演示数据：每个功能模块10笔（Supplementary Demo Data）")
lines.append("-- 生成器：scripts/gen_supplement_demo.py")
lines.append("-- 幂等：INSERT IGNORE + 固定 ID")
lines.append("-- ============================================================")

def emit(table, columns, rows):
    cols = ", ".join(columns)
    for row in rows:
        vals = ", ".join(row)
        lines.append(f"INSERT IGNORE INTO {table} ({cols}) VALUES ({vals});")
    lines.append("")

# ── 1. t_role（补充自定义角色 10 条，id 4-13）──────────────────
emit("t_role", ["id","code","name","description","type","created_by","created_at","deleted"], [
    ["4",  "'ROLE_VIEWER'",    "'数据查看员'",  "'仅查看数据和报表'",         "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["5",  "'ROLE_DEVELOPER'", "'开发工程师'",  "'可管理ETL和数据源'",        "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["6",  "'ROLE_PM'",        "'项目经理'",    "'可管理项目和任务'",         "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["7",  "'ROLE_FINANCE'",   "'财务人员'",    "'可查看财务报表和指标'",      "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["8",  "'ROLE_HR'",        "'人事专员'",    "'可管理人员信息和考勤'",      "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["9",  "'ROLE_SALES'",     "'销售代表'",    "'可查看销售数据和客户信息'",   "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["10", "'ROLE_OPS'",       "'运维工程师'",  "'可管理系统配置和监控'",      "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["11", "'ROLE_DATA'",      "'数据分析师'",  "'可使用AI分析和OLAP查询'",   "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["12", "'ROLE_MARKETING'", "'市场专员'",    "'可查看市场数据和营销报表'",   "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
    ["13", "'ROLE_EXECUTIVE'", "'高管'",        "'可查看所有数据和全局概览'",   "1", "'demo-setup'", "'2024-01-01 09:00:00'", "0"],
])

# ── 2. t_permission（补充权限 10 条，id 16-25）──────────────────
emit("t_permission", ["id","code","name","resource_type","resource_action","description","created_at","deleted"], [
    ["16", "'etl.execute'",       "'执行ETL任务'",     "'etl'",      "'execute'",  "'可执行ETL管道任务'",       "'2024-01-01 09:00:00'", "0"],
    ["17", "'etl.schedule'",      "'调度ETL任务'",     "'etl'",      "'schedule'", "'可设置ETL调度计划'",       "'2024-01-01 09:00:00'", "0"],
    ["18", "'metric.create'",     "'创建指标'",        "'metric'",   "'create'",   "'可创建新的业务指标'",      "'2024-01-01 09:00:00'", "0"],
    ["19", "'metric.delete'",     "'删除指标'",        "'metric'",   "'delete'",   "'可删除业务指标定义'",      "'2024-01-01 09:00:00'", "0"],
    ["20", "'governance.manage'", "'管理数据治理'",     "'governance'","'manage'",  "'可管理数据治理规则'",      "'2024-01-01 09:00:00'", "0"],
    ["21", "'ai.query'",          "'AI查询'",          "'ai'",       "'query'",    "'可使用AI自然语言查询'",    "'2024-01-01 09:00:00'", "0"],
    ["22", "'report.export'",     "'导出报表'",        "'report'",   "'export'",   "'可导出报表为PDF/Excel'",   "'2024-01-01 09:00:00'", "0"],
    ["23", "'notification.send'", "'发送通知'",        "'notification'","'send'",  "'可发送系统通知'",          "'2024-01-01 09:00:00'", "0"],
    ["24", "'embed.manage'",      "'管理嵌入应用'",     "'embed'",    "'manage'",   "'可管理嵌入式BI应用'",      "'2024-01-01 09:00:00'", "0"],
    ["25", "'backup.create'",     "'创建备份'",        "'backup'",   "'create'",   "'可创建系统备份'",          "'2024-01-01 09:00:00'", "0"],
])

# ── 3. t_role_permission（补充角色权限映射 10 条，id 16-25）──────────
emit("t_role_permission", ["id","role_id","permission_id","created_at"], [
    ["16", "4", "1",  "'2024-01-01 09:00:00'"],
    ["17", "5", "17", "'2024-01-01 09:00:00'"],
    ["18", "6", "18", "'2024-01-01 09:00:00'"],
    ["19", "7", "22", "'2024-01-01 09:00:00'"],
    ["20", "8", "23", "'2024-01-01 09:00:00'"],
    ["21", "9", "18", "'2024-01-01 09:00:00'"],
    ["22", "10","17", "'2024-01-01 09:00:00'"],
    ["23", "11","21", "'2024-01-01 09:00:00'"],
    ["24", "12","22", "'2024-01-01 09:00:00'"],
    ["25", "13","24", "'2024-01-01 09:00:00'"],
])

# ── 4. t_report_template（补充报表模板 10 条，id 13-22）──────────
emit("t_report_template", ["id","category","name_key","name","content_html","style_template","page_size","orientation","margin_top","margin_bottom","margin_left","margin_right","header_text","footer_text","is_system","created_by","created_at","deleted"], [
    ["13", "'finance'",   "'revenue_analysis'",     "'营收分析报表'",    "'<h1>营收分析</h1><p>按产品线分析营收构成</p>'",    "'Professional'", "'A4'", "'Portrait'",  "25", "25", "20", "20", "'SBAI营收分析'",   "'机密文件'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["14", "'finance'",   "'cost_analysis'",        "'成本分析报表'",    "'<h1>成本分析</h1><p>各部门成本支出明细</p>'",      "'Professional'", "'A4'", "'Portrait'",  "25", "25", "20", "20", "'SBAI成本分析'",   "'机密文件'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["15", "'sales'",     "'customer_ranking'",     "'客户排名报表'",    "'<h1>客户排名</h1><p>TOP 20客户销售额排名</p>'",   "'Modern'",       "'A4'", "'Landscape'", "20", "20", "15", "15", "'SBAI客户排名'",   "'内部资料'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["16", "'sales'",     "'product_performance'",  "'产品表现报表'",    "'<h1>产品表现</h1><p>各产品销售与利润对比</p>'",    "'Modern'",       "'A4'", "'Portrait'",  "25", "25", "20", "20", "'SBAI产品表现'",   "'内部资料'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["17", "'marketing'", "'roi_analysis'",         "'营销ROI报表'",     "'<h1>营销ROI</h1><p>各渠道投入产出比分析</p>'",    "'Professional'", "'A4'", "'Portrait'",  "25", "25", "20", "20", "'SBAI营销ROI'",    "'市场部专用'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["18", "'hr'",        "'attendance_report'",    "'考勤统计报表'",    "'<h1>考勤统计</h1><p>月度考勤异常汇总</p>'",       "'Classic'",      "'A4'", "'Portrait'",  "25", "25", "20", "20", "'SBAI考勤统计'",   "'人事部专用'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["19", "'ops'",       "'server_monitor'",       "'服务器监控报表'",  "'<h1>服务器监控</h1><p>集群资源使用率报告</p>'",   "'Modern'",       "'A3'", "'Landscape'", "30", "30", "25", "25", "'SBAI监控报告'",   "'运维组专用'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["20", "'general'",   "'weekly_summary'",       "'周报汇总'",        "'<h1>周报汇总</h1><p>各部门本周工作总结</p>'",     "'Classic'",      "'A4'", "'Portrait'",  "25", "25", "20", "20", "'SBAI周报'",       "'全员'",     "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["21", "'general'",   "'annual_review'",        "'年度回顾'",        "'<h1>年度回顾</h1><p>全年经营数据回顾</p>'",       "'Professional'", "'A4'", "'Landscape'", "25", "25", "20", "20", "'SBAI年度回顾'",   "'管理层'",   "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
    ["22", "'custom'",    "'data_quality_report'",  "'数据质量报告'",    "'<h1>数据质量报告</h1><p>数据质量规则执行结果</p>'","'Modern'",       "'A4'", "'Portrait'",  "25", "25", "20", "20", "'SBAI数据质量'",   "'数据治理组'", "1", "'demo-setup'", "'2024-01-15 10:00:00'", "0"],
])

# ── 5. t_ai_model（补充AI模型 10 条，id 2-11）──────────────────
emit("t_ai_model", ["id","name","provider","model_type","endpoint","api_key","max_tokens","temperature","enabled","created_at","updated_at"], [
    ["2",  "'gpt-4-turbo'",       "'openai'",     "'chat'",    "'https://api.openai.com/v1/chat/completions'",       "'sk-demo-xxxx4'",  "4096", "0.7",  "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["3",  "'gpt-3.5-turbo'",     "'openai'",     "'chat'",    "'https://api.openai.com/v1/chat/completions'",       "'sk-demo-xxxx5'",  "4096", "0.8",  "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["4",  "'claude-3-opus'",     "'anthropic'",  "'chat'",    "'https://api.anthropic.com/v1/messages'",             "'sk-ant-demo6'",   "8192", "0.5",  "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["5",  "'claude-3-sonnet'",   "'anthropic'",  "'chat'",    "'https://api.anthropic.com/v1/messages'",             "'sk-ant-demo7'",   "4096", "0.6",  "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["6",  "'qwen-max'",          "'alibaba'",    "'chat'",    "'https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation'", "'sk-demo8'", "8192", "0.7", "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["7",  "'qwen-plus'",         "'alibaba'",    "'chat'",    "'https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation'", "'sk-demo9'", "4096", "0.8", "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["8",  "'glm-4'",             "'zhipu'",      "'chat'",    "'https://open.bigmodel.cn/api/paas/v4/chat/completions'", "'sk-demo10'", "4096", "0.7", "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["9",  "'deepseek-chat'",     "'deepseek'",   "'chat'",    "'https://api.deepseek.com/v1/chat/completions'",     "'sk-demo11'",      "4096", "0.7",  "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["10", "'text-embedding-3-small'", "'openai'", "'embedding'", "'https://api.openai.com/v1/embeddings'",         "'sk-demo12'",      "1536", "0.0",  "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
    ["11", "'moonshot-v1-8k'",    "'moonshot'",   "'chat'",    "'https://api.moonshot.cn/v1/chat/completions'",      "'sk-demo13'",      "8192", "0.7",  "1", "'2024-02-01 10:00:00'", "'2024-02-01 10:00:00'"],
])

# ── 6. t_masking_rule（脱敏规则 10 条，id 2-11）──────────────────
emit("t_masking_rule", ["id","name","data_type","replacement","target_fields","enabled","deleted","created_at","updated_at"], [
    ["2",  "'身份证号脱敏'",   "'id_card'",     "'110***********1234'",   "'id_card,identity_no'",      "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["3",  "'银行卡号脱敏'",   "'bank_card'",   "'6222************1234'", "'bank_account,card_no'",     "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["4",  "'邮箱脱敏'",       "'email'",       "'z***g@example.com'",    "'email,mail_address'",       "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["5",  "'地址脱敏'",       "'address'",     "'***路***号'",            "'address,home_addr'",        "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["6",  "'IP地址脱敏'",     "'ip_address'",  "'192.168.***.***'",       "'ip,client_ip'",             "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["7",  "'车牌号脱敏'",     "'plate_number'",  "'***1234'",              "'plate_no,vehicle_plate'",    "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["8",  "'姓名脱敏'",       "'name'",        "'张*'",                   "'name,real_name'",           "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["9",  "'金额脱敏'",       "'amount'",      "'***.**'",                "'salary,bonus,amount'",      "0", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["10", "'日期脱敏'",       "'date'",        "'2024-**-**'",            "'birth_date,join_date'",     "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
    ["11", "'自定义SQL脱敏'",  "'custom'",      "'CONCAT(LEFT(name,1),'****')'", "'employee_name'",      "1", "0", "'2024-01-10 10:00:00'", "'2024-01-10 10:00:00'"],
])

# ── 7. t_license（许可证 10 条，id 2-11）──────────────────
emit("t_license", ["id","edition","issued_to","issued_at","expiry","active"], [
    ["2",  "'enterprise'",  "'华东数据科技有限公司'", "'2024-01-01'", "'2025-12-31'", "1"],
    ["3",  "'enterprise'",  "'华北智能制造集团'",     "'2024-02-01'", "'2025-06-30'", "1"],
    ["4",  "'professional'","'华南零售连锁股份'",     "'2024-03-01'", "'2025-03-01'", "1"],
    ["5",  "'enterprise'",  "'西南能源集团'",         "'2024-01-15'", "'2026-01-15'", "1"],
    ["6",  "'standard'",    "'华中物流网络有限公司'",  "'2024-04-01'", "'2025-04-01'", "1"],
    ["7",  "'enterprise'",  "'东北重工集团'",         "'2024-01-01'", "'2025-12-31'", "1"],
    ["8",  "'professional'","'西北新能源科技'",       "'2024-05-01'", "'2025-05-01'", "1"],
    ["9",  "'enterprise'",  "'东南金融科技有限公司'",  "'2024-01-01'", "'2026-12-31'", "1"],
    ["10", "'standard'",    "'中原教育集团'",         "'2024-06-01'", "'2025-06-01'", "1"],
    ["11", "'enterprise'",  "'环渤海生物医药有限公司'", "'2024-01-01'", "'2025-12-31'", "1"],
])

# ── 8. t_tenant_usage（资源使用 10 条）──────────────────
emit("t_tenant_usage", ["id","resource_type","used","updated_at"], [
    ["1",  "'charts'",      "156",  "'2024-06-15 10:00:00'"],
    ["2",  "'dashboards'",  "42",   "'2024-06-15 10:00:00'"],
    ["3",  "'reports'",     "78",   "'2024-06-15 10:00:00'"],
    ["4",  "'ai_queries'",  "320",  "'2024-06-15 10:00:00'"],
    ["5",  "'data_sources'", "15",  "'2024-06-15 10:00:00'"],
    ["6",  "'etl_pipelines'", "28", "'2024-06-15 10:00:00'"],
    ["7",  "'users'",       "65",   "'2024-06-15 10:00:00'"],
    ["8",  "'storage_gb'",  "120",  "'2024-06-15 10:00:00'"],
    ["9",  "'embed_apps'",  "8",    "'2024-06-15 10:00:00'"],
    ["10", "'quality_rules'", "35", "'2024-06-15 10:00:00'"],
])

# ── 9. t_realtime_subscription（实时订阅 10 条，id 2-11）──────────
emit("t_realtime_subscription", ["id","user_id","datasource_id","topic","status","created_at"], [
    ["2",  "1",  "2",  "'ds-2-orders-realtime'",      "'active'",   "'2024-06-01 09:00:00'"],
    ["3",  "2",  "5",  "'ds-5-inventory-updates'",    "'active'",   "'2024-06-02 10:00:00'"],
    ["4",  "3",  "8",  "'ds-8-user-behavior'",        "'active'",   "'2024-06-03 11:00:00'"],
    ["5",  "1",  "10", "'ds-10-financial-flow'",      "'paused'",   "'2024-06-04 09:00:00'"],
    ["6",  "4",  "12", "'ds-12-iot-sensor'",          "'active'",   "'2024-06-05 10:00:00'"],
    ["7",  "5",  "15", "'ds-15-log-stream'",          "'active'",   "'2024-06-06 11:00:00'"],
    ["8",  "2",  "20", "'ds-20-sales-realtime'",      "'active'",   "'2024-06-07 09:00:00'"],
    ["9",  "3",  "25", "'ds-25-marketing-events'",    "'paused'",   "'2024-06-08 10:00:00'"],
    ["10", "6",  "30", "'ds-30-clickstream'",         "'active'",   "'2024-06-09 11:00:00'"],
    ["11", "1",  "35", "'ds-35-alert-feed'",          "'active'",   "'2024-06-10 09:00:00'"],
])

# ── 10. t_embed_app（嵌入应用 10 条，id 2-11）──────────────────
emit("t_embed_app", ["id","name","description","dashboard_id","app_key","app_secret","allowed_domains","enabled","created_by","created_at","updated_at"], [
    ["2",  "'销售驾驶舱嵌入'",   "'嵌入到CRM系统的销售驾驶舱'",   "2",  "'app_sales_001'",    "'secret_sales_001'",    "'https://crm.example.com,https://erp.example.com'",     "1", "'demo-setup'", "'2024-03-01 10:00:00'", "'2024-03-01 10:00:00'"],
    ["3",  "'财务报表嵌入'",     "'嵌入到OA系统的财务报表'",      "5",  "'app_finance_001'",  "'secret_finance_001'",  "'https://oa.example.com'",                              "1", "'demo-setup'", "'2024-03-02 10:00:00'", "'2024-03-02 10:00:00'"],
    ["4",  "'库存监控嵌入'",     "'嵌入到WMS系统的库存监控'",     "8",  "'app_inventory_001'","'secret_inventory_001'","'https://wms.example.com,https://portal.example.com'", "1", "'demo-setup'", "'2024-03-03 10:00:00'", "'2024-03-03 10:00:00'"],
    ["5",  "'客户分析嵌入'",     "'嵌入到客服平台的客户分析'",     "12", "'app_customer_001'", "'secret_customer_001'", "'https://cs.example.com'",                              "1", "'demo-setup'", "'2024-03-04 10:00:00'", "'2024-03-04 10:00:00'"],
    ["6",  "'人效看板嵌入'",     "'嵌入到HR系统的人效看板'",       "15", "'app_hr_001'",       "'secret_hr_001'",       "'https://hr.example.com'",                              "1", "'demo-setup'", "'2024-03-05 10:00:00'", "'2024-03-05 10:00:00'"],
    ["7",  "'运维大屏嵌入'",     "'嵌入到运维平台的监控大屏'",     "18", "'app_ops_001'",      "'secret_ops_001'",      "'https://ops.example.com,https://noc.example.com'",     "1", "'demo-setup'", "'2024-03-06 10:00:00'", "'2024-03-06 10:00:00'"],
    ["8",  "'营销效果嵌入'",     "'嵌入到营销中台的效果看板'",     "22", "'app_mkt_001'",      "'secret_mkt_001'",      "'https://mkt.example.com'",                             "1", "'demo-setup'", "'2024-03-07 10:00:00'", "'2024-03-07 10:00:00'"],
    ["9",  "'生产监控嵌入'",     "'嵌入到MES系统的生产监控'",     "25", "'app_prod_001'",     "'secret_prod_001'",     "'https://mes.example.com'",                             "1", "'demo-setup'", "'2024-03-08 10:00:00'", "'2024-03-08 10:00:00'"],
    ["10", "'物流追踪嵌入'",     "'嵌入到TMS系统的物流追踪'",     "30", "'app_logistics_001'","'secret_logistics_001'","'https://tms.example.com'",                             "1", "'demo-setup'", "'2024-03-09 10:00:00'", "'2024-03-09 10:00:00'"],
    ["11", "'决策驾驶舱嵌入'",   "'嵌入到高管门户的决策驾驶舱'",   "1",  "'app_exec_001'",     "'secret_exec_001'",     "'https://portal.example.com,https://exec.example.com'", "1", "'demo-setup'", "'2024-03-10 10:00:00'", "'2024-03-10 10:00:00'"],
])

# ── 11. t_governance_quality_score（质量评分 10 条，id 2-11）──────────
emit("t_governance_quality_score", ["id","source_type","source_id","score","rule_count","pass_count","checked_at","created_at"], [
    ["2",  "'table'", "2",  "92.5", "5", "4", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["3",  "'table'", "5",  "87.3", "4", "3", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["4",  "'table'", "8",  "95.1", "6", "5", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["5",  "'table'", "10", "78.0", "3", "2", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["6",  "'table'", "15", "88.6", "5", "4", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["7",  "'table'", "20", "91.2", "4", "3", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["8",  "'table'", "25", "85.7", "6", "5", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["9",  "'table'", "30", "93.4", "3", "2", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["10", "'table'", "35", "76.8", "5", "3", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
    ["11", "'table'", "40", "89.9", "4", "4", "'2024-06-15 10:00:00'", "'2024-06-15 10:00:00'"],
])

# ── 12. t_system_config（系统配置 10 条，id 11-20）──────────────────
emit("t_system_config", ["id","config_key","config_value","config_group","description","created_by","created_at","updated_by","updated_at"], [
    ["11", "'sbai.smtp.host'",         "'smtp.sbai.demo'",           "'email'",     "'SMTP服务器地址'",        "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["12", "'sbai.smtp.port'",         "'465'",                     "'email'",     "'SMTP服务器端口'",        "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["13", "'sbai.smtp.username'",     "'noreply@sbai.demo'",       "'email'",     "'SMTP用户名'",           "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["14", "'sbai.storage.type'",      "'local'",                   "'storage'",   "'文件存储类型'",          "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["15", "'sbai.storage.path'",      "'/data/sbai/files'",         "'storage'",   "'文件存储路径'",          "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["16", "'sbai.cache.ttl'",         "'3600'",                    "'cache'",     "'缓存过期时间(秒)'",      "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["17", "'sbai.log.level'",         "'INFO'",                    "'logging'",   "'日志级别'",              "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["18", "'sbai.security.session_timeout'", "'7200'",             "'security'",  "'会话超时时间(秒)'",      "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["19", "'sbai.security.max_login_attempts'", "'5'",             "'security'",  "'最大登录失败次数'",      "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
    ["20", "'sbai.scheduler.timezone'", "'Asia/Shanghai'",          "'scheduler'", "'调度时区'",              "'demo-setup'", "'2024-01-01 09:00:00'", "'demo-setup'", "'2024-01-01 09:00:00'"],
])

# ── 13. t_knowledge_setting（知识库设置 10 条，id 2-11）──────────
emit("t_knowledge_setting", ["id","chunk_size","chunk_overlap","embedding_model","updated_by","updated_at"], [
    ["2",  "256",  "32",  "'text-embedding-3-small'", "'admin'",     "'2024-06-01 10:00:00'"],
    ["3",  "512",  "64",  "'text-embedding-3-small'", "'admin'",     "'2024-06-02 10:00:00'"],
    ["4",  "1024", "128", "'text-embedding-3-small'", "'admin'",     "'2024-06-03 10:00:00'"],
    ["5",  "256",  "64",  "'bge-large-zh-v1.5'",     "'analyst'",   "'2024-06-04 10:00:00'"],
    ["6",  "512",  "32",  "'bge-large-zh-v1.5'",     "'analyst'",   "'2024-06-05 10:00:00'"],
    ["7",  "768",  "96",  "'text-embedding-3-small'", "'admin'",     "'2024-06-06 10:00:00'"],
    ["8",  "384",  "48",  "'m3e-base'",               "'demo'",      "'2024-06-07 10:00:00'"],
    ["9",  "512",  "64",  "'text-embedding-3-small'", "'admin'",     "'2024-06-08 10:00:00'"],
    ["10", "256",  "32",  "'bge-large-zh-v1.5'",     "'analyst'",   "'2024-06-09 10:00:00'"],
    ["11", "1024", "256", "'text-embedding-3-small'", "'admin'",     "'2024-06-10 10:00:00'"],
])

# ── 14. t_excel_import（Excel导入记录 10 条，id 2-11）──────────────
emit("t_excel_import", ["id","file_name","original_file_name","row_count","status","error_message","created_by","created_at"], [
    ["2",  "'upload_20240601.xlsx'",  "'销售数据_202406.xlsx'",  "500",  "'success'",  "NULL",   "'admin'",     "'2024-06-01 10:00:00'"],
    ["3",  "'upload_20240602.xlsx'",  "'客户信息_202406.xlsx'",  "1200", "'success'",  "NULL",   "'analyst'",   "'2024-06-02 11:00:00'"],
    ["4",  "'upload_20240603.xlsx'",  "'库存清单_202406.xlsx'",  "300",  "'success'",  "NULL",   "'admin'",     "'2024-06-03 09:00:00'"],
    ["5",  "'upload_20240604.xlsx'",  "'财务报表_202405.xlsx'",  "800",  "'error'",    "'第15行数据格式错误'", "'demo'", "'2024-06-04 10:00:00'"],
    ["6",  "'upload_20240605.xlsx'",  "'员工花名册.xlsx'",        "200",  "'success'",  "NULL",   "'admin'",     "'2024-06-05 14:00:00'"],
    ["7",  "'upload_20240606.xlsx'",  "'订单明细_202406.xlsx'",  "2500", "'success'",  "NULL",   "'analyst'",   "'2024-06-06 09:00:00'"],
    ["8",  "'upload_20240607.xlsx'",  "'供应商列表.xlsx'",        "150",  "'success'",  "NULL",   "'admin'",     "'2024-06-07 11:00:00'"],
    ["9",  "'upload_20240608.xlsx'",  "'产品目录_2024.xlsx'",    "400",  "'error'",    "'文件格式不支持'", "'demo'",     "'2024-06-08 10:00:00'"],
    ["10", "'upload_20240609.xlsx'",  "'市场调研数据.xlsx'",      "600",  "'success'",  "NULL",   "'analyst'",   "'2024-06-09 09:00:00'"],
    ["11", "'upload_20240610.xlsx'",  "'设备台账.xlsx'",          "180",  "'success'",  "NULL",   "'admin'",     "'2024-06-10 14:00:00'"],
])

# ── 15. t_ai_sql_example（NL2SQL示例 10 条，id 2-11）──────────────
emit("t_ai_sql_example", ["id","question","sql_text","embedding","source","usage_count","created_at"], [
    ["2",  "'查询华东地区的总销售额'",       "'SELECT SUM(Revenue) FROM sales WHERE Region=\"华东\"'",                  "NULL", "'demo'", "15", "'2024-02-01 10:00:00'"],
    ["3",  "'统计各产品线的利润'",            "'SELECT Product, SUM(Profit) FROM sales GROUP BY Product'",             "NULL", "'demo'", "12", "'2024-02-01 10:00:00'"],
    ["4",  "'查询Q1季度销售排名前5的区域'",   "'SELECT Region, SUM(Revenue) AS total FROM sales WHERE Time=\"Q1\" GROUP BY Region ORDER BY total DESC LIMIT 5'", "NULL", "'demo'", "10", "'2024-02-01 10:00:00'"],
    ["5",  "'各渠道营销投入产出比'",           "'SELECT Channel, SUM(Spend)/SUM(Conversions) AS roi FROM marketing GROUP BY Channel'", "NULL", "'demo'", "8", "'2024-02-01 10:00:00'"],
    ["6",  "'查询最近30天的活跃用户数'",       "'SELECT COUNT(DISTINCT user_id) FROM t_ai_agent_session WHERE created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)'", "NULL", "'demo'", "20", "'2024-02-01 10:00:00'"],
    ["7",  "'各数据源的健康状态统计'",          "'SELECT type_code, health_status, COUNT(*) FROM t_connector_datasource GROUP BY type_code, health_status'", "NULL", "'demo'", "6", "'2024-02-01 10:00:00'"],
    ["8",  "'质量规则通过率低于80%的表'",       "'SELECT table_name, score FROM t_governance_quality_score WHERE score < 80'", "NULL", "'demo'", "9", "'2024-02-01 10:00:00'"],
    ["9",  "'各报表类型的数量分布'",            "'SELECT report_type, COUNT(*) AS cnt FROM t_report_definition GROUP BY report_type ORDER BY cnt DESC'", "NULL", "'demo'", "7", "'2024-02-01 10:00:00'"],
    ["10", "'查询超时的ETL任务'",              "'SELECT pipeline_id, started_at, finished_at FROM t_etl_task_run WHERE status=2 AND TIMESTAMPDIFF(SECOND, started_at, finished_at) > 3600'", "NULL", "'demo'", "11", "'2024-02-01 10:00:00'"],
    ["11", "'本月通知发送成功率'",              "'SELECT COUNT(CASE WHEN status=1 THEN 1 END)*100.0/COUNT(*) AS success_rate FROM t_notification_record WHERE created_at >= DATE_FORMAT(NOW(),'%Y-%m-01')'", "NULL", "'demo'", "5", "'2024-02-01 10:00:00'"],
])

# ── 16. t_ai_embedding（向量嵌入 10 条，id 2-11）──────────────────
emit("t_ai_embedding", ["id","source_type","source_id","content","embedding","created_at"], [
    ["2",  "'document'",  "1",  "'SBAI商业智能平台是一款企业级数据分析工具'",       "NULL", "'2024-02-01 10:00:00'"],
    ["3",  "'document'",  "2",  "'支持30种以上数据源连接器，覆盖主流数据库'",       "NULL", "'2024-02-01 10:00:00'"],
    ["4",  "'document'",  "3",  "'AI驱动的自然语言查询功能，支持NL2SQL'",          "NULL", "'2024-02-01 10:00:00'"],
    ["5",  "'metadata'",  "1",  "'t_sales表存储销售数据，包含区域、产品、收入等字段'", "NULL", "'2024-02-01 10:00:00'"],
    ["6",  "'metadata'",  "2",  "'t_customer表存储客户信息，包含姓名、联系方式等'",   "NULL", "'2024-02-01 10:00:00'"],
    ["7",  "'metric'",    "1",  "'总销售额指标：按区域汇总的Revenue字段总和'",        "NULL", "'2024-02-01 10:00:00'"],
    ["8",  "'metric'",    "2",  "'客户增长率：本月新增客户数/上月总客户数'",          "NULL", "'2024-02-01 10:00:00'"],
    ["9",  "'report'",    "1",  "'月度销售报表：展示各区域各产品的销售趋势'",         "NULL", "'2024-02-01 10:00:00'"],
    ["10", "'knowledge'", "1",  "'数据治理规范：定义数据质量检查规则和标准'",          "NULL", "'2024-02-01 10:00:00'"],
    ["11", "'knowledge'", "2",  "'ETL开发手册：数据抽取转换加载的最佳实践'",          "NULL", "'2024-02-01 10:00:00'"],
])

# ── 17. t_system_backup（系统备份 10 条，id 21-30）──────────────
emit("t_system_backup", ["id","type","status","file_path","file_size","started_at","finished_at","created_by","created_at"], [
    ["21", "'full'",     "1", "'/backup/sbai_full_20240601.sql.gz'",     "104857600", "'2024-06-01 02:00:00'", "'2024-06-01 02:15:00'", "'system'", "'2024-06-01 02:00:00'"],
    ["22", "'full'",     "1", "'/backup/sbai_full_20240608.sql.gz'",     "115343360", "'2024-06-08 02:00:00'", "'2024-06-08 02:18:00'", "'system'", "'2024-06-08 02:00:00'"],
    ["23", "'incremental'","1","'/backup/sbai_incr_20240610.sql.gz'",     "10485760",  "'2024-06-10 03:00:00'", "'2024-06-10 03:02:00'", "'system'", "'2024-06-10 03:00:00'"],
    ["24", "'full'",     "1", "'/backup/sbai_full_20240615.sql.gz'",     "125829120", "'2024-06-15 02:00:00'", "'2024-06-15 02:20:00'", "'system'", "'2024-06-15 02:00:00'"],
    ["25", "'incremental'","1","'/backup/sbai_incr_20240617.sql.gz'",     "15728640",  "'2024-06-17 03:00:00'", "'2024-06-17 03:03:00'", "'system'", "'2024-06-17 03:00:00'"],
    ["26", "'full'",     "0", "'/backup/sbai_full_20240622.sql.gz'",     "0",         "'2024-06-22 02:00:00'", "NULL",                   "'system'", "'2024-06-22 02:00:00'"],
    ["27", "'schema'",   "1", "'/backup/sbai_schema_20240623.sql'",      "524288",    "'2024-06-23 04:00:00'", "'2024-06-23 04:01:00'", "'system'", "'2024-06-23 04:00:00'"],
    ["28", "'full'",     "1", "'/backup/sbai_full_20240629.sql.gz'",     "136314880", "'2024-06-29 02:00:00'", "'2024-06-29 02:22:00'", "'system'", "'2024-06-29 02:00:00'"],
    ["29", "'incremental'","1","'/backup/sbai_incr_20240630.sql.gz'",     "20971520",  "'2024-06-30 03:00:00'", "'2024-06-30 03:04:00'", "'system'", "'2024-06-30 03:00:00'"],
    ["30", "'full'",     "1", "'/backup/sbai_full_20240706.sql.gz'",     "146800640", "'2024-07-06 02:00:00'", "'2024-07-06 02:25:00'", "'system'", "'2024-07-06 02:00:00'"],
])

# ── 18. t_monitor_audit_log（审计日志 10 条，id 101-110）──────────
emit("t_monitor_audit_log", ["id","user_id","username","action","resource_type","resource_id","detail_json","client_ip","user_agent","duration","status","created_at"], [
    ["101", "1",  "'admin'",     "'login'",        "'auth'",       "'1'",  "'{\"method\":\"password\"}'",                       "'192.168.1.100'", "'Mozilla/5.0 Chrome/120'", "120",  "1", "'2024-06-15 09:00:00'"],
    ["102", "2",  "'analyst'",   "'query'",        "'datasource'", "'5'",  "'{\"sql\":\"SELECT COUNT(*) FROM sales\"}'",         "'192.168.1.101'", "'Mozilla/5.0 Firefox/121'", "350", "1", "'2024-06-15 09:15:00'"],
    ["103", "1",  "'admin'",     "'export'",       "'report'",     "'10'", "'{\"format\":\"pdf\",\"pages\":5}'",                 "'192.168.1.100'", "'Mozilla/5.0 Chrome/120'", "2500","1", "'2024-06-15 09:30:00'"],
    ["104", "3",  "'demo'",      "'create'",       "'dashboard'",  "'25"', "'{\"name\":\"月度经营驾驶舱\"}'",                   "'192.168.1.102'", "'Mozilla/5.0 Safari/17'",  "800", "1", "'2024-06-15 10:00:00'"],
    ["105", "2",  "'analyst'",   "'execute'",      "'etl'",        "'5'",  "'{\"pipeline\":\"数据清洗\"}'",                     "'192.168.1.101'", "'Mozilla/5.0 Firefox/121'", "15000","1","'2024-06-15 10:30:00'"],
    ["106", "4",  "'user004'",   "'login_fail'",   "'auth'",       "'4'",  "'{\"reason\":\"password_wrong\",\"attempt\":1}'",    "'192.168.1.103'", "'Mozilla/5.0 Chrome/120'", "50",  "0", "'2024-06-15 11:00:00'"],
    ["107", "5",  "'user005'",   "'update'",       "'metric'",     "'12'", "'{\"field\":\"expression\",\"old\":\"SUM(revenue)\"}'", "'192.168.1.104'", "'Mozilla/5.0 Edge/120'", "200", "1", "'2024-06-15 11:30:00'"],
    ["108", "1",  "'admin'",     "'delete'",       "'datasource'", "'50'", "'{\"name\":\"旧测试数据源\"}'",                    "'192.168.1.100'", "'Mozilla/5.0 Chrome/120'", "100", "1", "'2024-06-15 12:00:00'"],
    ["109", "3",  "'demo'",      "'ai_query'",     "'ai'",         "'1'",  "'{\"question\":\"本月销售额趋势\"}'",              "'192.168.1.102'", "'Mozilla/5.0 Safari/17'",  "3200","1", "'2024-06-15 13:00:00'"],
    ["110", "6",  "'user006'",   "'view'",         "'governance'", "'1'",  "'{\"table\":\"t_governance_metadata_table\"}'",     "'192.168.1.105'", "'Mozilla/5.0 Chrome/120'", "80",  "1", "'2024-06-15 14:00:00'"],
])

# ── 19. t_notification_record（通知记录 10 条，id 101-110）──────────
emit("t_notification_record", ["id","user_id","type","title","content","channel","status","read_flag","sent_at","read_at","created_at"], [
    ["101", "1",  "'system'",    "'系统升级通知'",     "'系统将于今晚22:00进行升级维护'",          "'email'",  "1", "1", "'2024-06-15 09:00:00'", "'2024-06-15 09:30:00'", "'2024-06-15 09:00:00'"],
    ["102", "2",  "'alert'",     "'数据源连接失败'",   "'MySQL生产库连接超时，请检查'",            "'email'",  "1", "0", "'2024-06-15 10:00:00'", "NULL",                   "'2024-06-15 10:00:00'"],
    ["103", "1",  "'report'",    "'报表生成完成'",     "'月度销售报表已生成，请查阅'",              "'email'",  "1", "1", "'2024-06-15 11:00:00'", "'2024-06-15 11:05:00'", "'2024-06-15 11:00:00'"],
    ["104", "3",  "'etl'",       "'ETL任务失败'",     "'数据清洗管道执行失败，请检查日志'",        "'dingtalk'","1", "0", "'2024-06-15 12:00:00'", "NULL",                   "'2024-06-15 12:00:00'"],
    ["105", "4",  "'quality'",   "'质量规则告警'",     "'客户表数据质量评分低于80分'",              "'feishu'", "1", "0", "'2024-06-15 13:00:00'", "NULL",                   "'2024-06-15 13:00:00'"],
    ["106", "2",  "'system'",    "'许可证即将到期'",   "'您的企业版许可证将于30天后到期'",          "'email'",  "1", "1", "'2024-06-15 14:00:00'", "'2024-06-15 14:10:00'", "'2024-06-15 14:00:00'"],
    ["107", "5",  "'ai'",        "'AI分析完成'",      "'您发起的销售趋势AI分析已完成'",           "'email'",  "1", "0", "'2024-06-15 15:00:00'", "NULL",                   "'2024-06-15 15:00:00'"],
    ["108", "1",  "'security'",  "'异常登录告警'",     "'检测到异地登录尝试，IP: 10.0.0.50'",      "'sms'",    "1", "1", "'2024-06-15 16:00:00'", "'2024-06-15 16:01:00'", "'2024-06-15 16:00:00'"],
    ["109", "3",  "'backup'",    "'备份完成'",         "'每日全量备份已完成，大小: 120MB'",         "'email'",  "1", "1", "'2024-06-15 17:00:00'", "'2024-06-15 17:05:00'", "'2024-06-15 17:00:00'"],
    ["110", "6",  "'system'",    "'新功能上线通知'",   "'实时数据流功能已正式上线'",                "'wecom'",  "1", "0", "'2024-06-15 18:00:00'", "NULL",                   "'2024-06-15 18:00:00'"],
])

# ── 20. t_data_entry_form（补充数据录入表单 10 条，id 101-110）──────
emit("t_data_entry_form", ["id","name","description","datasource_id","target_table","schema_json","status","created_by","created_at","updated_by","updated_at","deleted"], [
    ["101", "'设备巡检表单'",     "'生产设备日常巡检记录'",    "2",  "'t_equipment_inspection'", "'{\"fields\":[{\"name\":\"设备编号\",\"type\":\"text\"},{\"name\":\"巡检结果\",\"type\":\"select\"},{\"name\":\"备注\",\"type\":\"textarea\"}]}'", "1", "'admin'",     "'2024-06-01 10:00:00'", "'admin'",     "'2024-06-01 10:00:00'", "0"],
    ["102", "'采购申请表单'",     "'物资采购申请与审批'",      "5",  "'t_purchase_request'",     "'{\"fields\":[{\"name\":\"物资名称\",\"type\":\"text\"},{\"name\":\"数量\",\"type\":\"number\"},{\"name\":\"预算\",\"type\":\"number\"}]}'",   "1", "'analyst'",   "'2024-06-02 10:00:00'", "'analyst'",   "'2024-06-02 10:00:00'", "0"],
    ["103", "'请假申请表单'",     "'员工请假审批流程'",        "8",  "'t_leave_request'",        "'{\"fields\":[{\"name\":\"请假类型\",\"type\":\"select\"},{\"name\":\"开始日期\",\"type\":\"date\"},{\"name\":\"结束日期\",\"type\":\"date\"}]}'", "1", "'admin'", "'2024-06-03 10:00:00'", "'admin'", "'2024-06-03 10:00:00'", "0"],
    ["104", "'报销申请表单'",     "'差旅费用报销'",            "10", "'t_expense_claim'",        "'{\"fields\":[{\"name\":\"费用类型\",\"type\":\"select\"},{\"name\":\"金额\",\"type\":\"number\"},{\"name\":\"发票\",\"type\":\"file\"}]}'", "1", "'demo'", "'2024-06-04 10:00:00'", "'demo'", "'2024-06-04 10:00:00'", "0"],
    ["105", "'客户反馈表单'",     "'客户满意度调查'",          "12", "'t_customer_feedback'",    "'{\"fields\":[{\"name\":\"评分\",\"type\":\"number\"},{\"name\":\"评价\",\"type\":\"textarea\"},{\"name\":\"建议\",\"type\":\"textarea\"}]}'", "1", "'analyst'", "'2024-06-05 10:00:00'", "'analyst'", "'2024-06-05 10:00:00'", "0"],
    ["106", "'项目立项表单'",     "'新项目立项审批'",          "15", "'t_project_init'",         "'{\"fields\":[{\"name\":\"项目名称\",\"type\":\"text\"},{\"name\":\"预算\",\"type\":\"number\"},{\"name\":\"负责人\",\"type\":\"text\"}]}'", "1", "'admin'", "'2024-06-06 10:00:00'", "'admin'", "'2024-06-06 10:00:00'", "0"],
    ["107", "'资产领用表单'",     "'固定资产领用登记'",        "20", "'t_asset_receipt'",        "'{\"fields\":[{\"name\":\"资产编号\",\"type\":\"text\"},{\"name\":\"资产名称\",\"type\":\"text\"},{\"name\":\"领用人\",\"type\":\"text\"}]}'", "1", "'admin'", "'2024-06-07 10:00:00'", "'admin'", "'2024-06-07 10:00:00'", "0"],
    ["108", "'会议纪要表单'",     "'会议记录与跟踪'",          "25", "'t_meeting_minutes'",      "'{\"fields\":[{\"name\":\"会议主题\",\"type\":\"text\"},{\"name\":\"参会人员\",\"type\":\"text\"},{\"name\":\"决议\",\"type\":\"textarea\"}]}'", "1", "'demo'", "'2024-06-08 10:00:00'", "'demo'", "'2024-06-08 10:00:00'", "0"],
    ["109", "'培训签到表单'",     "'员工培训签到记录'",        "30", "'t_training_signin'",      "'{\"fields\":[{\"name\":\"培训主题\",\"type\":\"text\"},{\"name\":\"签到时间\",\"type\":\"datetime\"},{\"name\":\"考核成绩\",\"type\":\"number\"}]}'", "1", "'analyst'", "'2024-06-09 10:00:00'", "'analyst'", "'2024-06-09 10:00:00'", "0"],
    ["110", "'库存盘点表单'",     "'仓库库存盘点'",            "35", "'t_inventory_check'",      "'{\"fields\":[{\"name\":\"仓库编号\",\"type\":\"text\"},{\"name\":\"物料编码\",\"type\":\"text\"},{\"name\":\"实际数量\",\"type\":\"number\"}]}'", "1", "'admin'", "'2024-06-10 10:00:00'", "'admin'", "'2024-06-10 10:00:00'", "0"],
])

# ── Write output ─────────────────────────────────────────────────
output = "\n".join(lines) + "\n"
with open("src/main/resources/db/mysql/demo_supplement.sql", "w", encoding="utf-8") as f:
    f.write(output)
print(f"Generated {len(lines)} lines → demo_supplement.sql")
