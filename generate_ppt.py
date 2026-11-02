#!/usr/bin/env python3
"""Generate SBAI Overall Solution PPT"""

from pptx import Presentation
from pptx.util import Inches, Pt, Emu
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE
import os

# Colors
PRIMARY = RGBColor(0x1A, 0x56, 0xDB)    # Blue
SECONDARY = RGBColor(0x0D, 0x92, 0x76)  # Teal
DARK = RGBColor(0x1F, 0x29, 0x37)       # Dark gray
LIGHT = RGBColor(0xF3, 0xF4, 0xF6)      # Light gray
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
ACCENT = RGBColor(0xF5, 0x9E, 0x0B)     # Orange
GREEN = RGBColor(0x10, 0xB9, 0x81)      # Green

prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)

def add_bg(slide, color):
    bg = slide.background
    fill = bg.fill
    fill.solid()
    fill.fore_color.rgb = color

def add_shape(slide, left, top, width, height, color, radius=None):
    shape = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, left, top, width, height)
    shape.fill.solid()
    shape.fill.fore_color.rgb = color
    shape.line.fill.background()
    shape.shadow.inherit = False
    return shape

def add_text_box(slide, left, top, width, height, text, font_size=14, bold=False, color=DARK, alignment=PP_ALIGN.LEFT):
    txBox = slide.shapes.add_textbox(left, top, width, height)
    tf = txBox.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = text
    p.font.size = Pt(font_size)
    p.font.bold = bold
    p.font.color.rgb = color
    p.alignment = alignment
    return txBox

def add_table(slide, left, top, width, height, data, col_widths=None):
    rows = len(data)
    cols = len(data[0])
    table_shape = slide.shapes.add_table(rows, cols, left, top, width, height)
    table = table_shape.table
    
    if col_widths:
        for i, w in enumerate(col_widths):
            table.columns[i].width = w
    
    for i, row in enumerate(data):
        for j, cell_text in enumerate(row):
            cell = table.cell(i, j)
            cell.text = str(cell_text)
            for paragraph in cell.text_frame.paragraphs:
                paragraph.font.size = Pt(10)
                paragraph.alignment = PP_ALIGN.CENTER
                if i == 0:
                    paragraph.font.bold = True
                    paragraph.font.color.rgb = WHITE
            if i == 0:
                cell.fill.solid()
                cell.fill.fore_color.rgb = PRIMARY
            elif i % 2 == 0:
                cell.fill.solid()
                cell.fill.fore_color.rgb = LIGHT
    return table

# ========== Slide 1: Title ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, PRIMARY)

# Decorative shapes
shape = add_shape(slide, Inches(0), Inches(0), Inches(2), Inches(7.5), SECONDARY)
shape.fill.solid()
shape.fill.fore_color.rgb = RGBColor(0x0A, 0x73, 0x5E)

add_text_box(slide, Inches(1), Inches(1.5), Inches(11), Inches(1.5),
             "SBAI 超级商业智能平台", 48, True, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(3.2), Inches(11), Inches(1),
             "AI Agent 驱动的下一代企业级 BI 平台", 28, False, RGBColor(0xBF, 0xDB, 0xFE), PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(4.5), Inches(11), Inches(0.6),
             "整体解决方案", 36, True, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(5.8), Inches(11), Inches(0.5),
             "基于全球 Top 20 + 中国 Top 5 BI 工具深度对标分析", 16, False, RGBColor(0xBF, 0xDB, 0xFE), PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(6.5), Inches(11), Inches(0.5),
             "2026.08", 14, False, RGBColor(0xBF, 0xDB, 0xFE), PP_ALIGN.CENTER)

# ========== Slide 2: 目录 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "目  录", 36, True, PRIMARY, PP_ALIGN.LEFT)

# Decorative line
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(3), Inches(0.06), ACCENT)

chapters = [
    ("01", "项目定位与价值主张"),
    ("02", "行业痛点与市场机会"),
    ("03", "技术架构总览"),
    ("04", "16大核心功能模块"),
    ("05", "5大AI Agent架构"),
    ("06", "核心差异化优势"),
    ("07", "商业模式与定价"),
    ("08", "财务预测"),
    ("09", "实施里程碑"),
    ("10", "融资计划"),
]

for i, (num, title) in enumerate(chapters):
    y = Inches(1.6 + i * 0.55)
    # Number box
    shape = add_shape(slide, Inches(1), y, Inches(0.7), Inches(0.45), PRIMARY)
    add_text_box(slide, Inches(1), y, Inches(0.7), Inches(0.45),
                 num, 16, True, WHITE, PP_ALIGN.CENTER)
    # Title
    add_text_box(slide, Inches(2), y, Inches(8), Inches(0.45),
                 title, 18, False, DARK, PP_ALIGN.LEFT)

# ========== Slide 3: 项目定位 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "01 项目定位与价值主张", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

# Core proposition box
box = add_shape(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(1.2), PRIMARY)
add_text_box(slide, Inches(1), Inches(1.6), Inches(11.3), Inches(1),
             '整合 25 款主流 BI 工具核心优势，以 AI Agent 驱动，\n打造"连接一切数据、洞察一切业务"的全能型企业级 BI 平台',
             18, True, WHITE, PP_ALIGN.CENTER)

# Key metrics
metrics = [
    ("100+", "数据源接入", "Power BI 150+\nTableau 80+"),
    ("5 个", "专业 AI Agent", "Power BI 1个\nTableau 1个"),
    ("16 个", "核心功能模块", "FineBI 15+\nPower BI 20+"),
    ("CMMI5", "质量体系", "SCAMPI Class A\n评估就绪"),
]

for i, (value, label, benchmark) in enumerate(metrics):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(3.0), Inches(2.9), Inches(3.8), LIGHT)
    add_text_box(slide, x, Inches(3.2), Inches(2.9), Inches(1),
                 value, 36, True, PRIMARY, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(4.2), Inches(2.9), Inches(0.5),
                 label, 18, True, DARK, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(4.8), Inches(2.9), Inches(1.5),
                 f"行业对标：\n{benchmark}", 12, False, RGBColor(0x6B, 0x72, 0x80), PP_ALIGN.CENTER)

# ========== Slide 4: 行业痛点 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "02 行业痛点与市场机会", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

pain_points = [
    ("工具碎片化", "企业深陷数据孤岛", [
        "企业平均使用 3-5 个数据分析工具",
        "各系统数据无法打通，无法支撑全局经营决策",
        "业务人员依赖 IT 出报表，平均等待 3-7 天",
        "多工具采购与维护成本持续攀升"
    ]),
    ("AI 能力薄弱", "现有 BI 缺乏智能内核", [
        "现有 BI 的 AI 仅是辅助功能",
        "不能自动发现数据异常、趋势与潜在机会",
        "国际工具中文 NLP 能力有限",
        "业务人员依赖专业分析师"
    ]),
    ("国际垄断", "信创缺口窗口开启", [
        "Tableau / Power BI / Qlik 占据高端市场",
        "境外产品存在数据出境与供应链安全风险",
        "高端 BI 按用户授权，千人规模 5 年成本超 3,000 万",
        "缺乏全面支持信创环境的国产 BI 平台"
    ]),
]

for i, (title, subtitle, items) in enumerate(pain_points):
    x = Inches(0.5 + i * 4.2)
    # Title box
    box = add_shape(slide, x, Inches(1.5), Inches(3.9), Inches(1.0), PRIMARY)
    add_text_box(slide, x, Inches(1.55), Inches(3.9), Inches(0.5),
                 f"痛点{i+1}：{title}", 18, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.0), Inches(3.9), Inches(0.4),
                 subtitle, 14, False, RGBColor(0xBF, 0xDB, 0xFE), PP_ALIGN.CENTER)
    
    # Items
    for j, item in enumerate(items):
        y = Inches(2.8 + j * 0.6)
        add_text_box(slide, x + Inches(0.2), y, Inches(3.5), Inches(0.5),
                     f"• {item}", 12, False, DARK)

# Market opportunity
box = add_shape(slide, Inches(0.5), Inches(5.5), Inches(12.3), Inches(1.5), RGBColor(0xEC, 0xFD, 0xF5))
add_text_box(slide, Inches(1), Inches(5.6), Inches(4), Inches(0.5),
             "市场机会", 20, True, SECONDARY)
add_text_box(slide, Inches(1), Inches(6.1), Inches(11), Inches(0.8),
             "2026 年全球 BI 市场规模 333 亿美元  |  中国 BI 市场年复合增长率 >20%  |  目标：3 年内进入 Top 5，市场份额 ≥ 8%",
             14, False, DARK)

# ========== Slide 5: 技术架构 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "03 技术架构总览", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

# Architecture layers
layers = [
    ("应用层", "Vue 3 Web  |  可视化引擎  |  移动端  |  嵌入式 BI", PRIMARY),
    ("智能层", "AI Agent ×5  |  NL2SQL  |  RAG  |  指标中心  |  数据血缘", SECONDARY),
    ("计算层", "Flink 流计算  |  Spark 批计算  |  ClickHouse OLAP", ACCENT),
    ("存储层", "MySQL  |  Redis  |  Elasticsearch  |  Kafka  |  对象存储", RGBColor(0x7C, 0x3A, 0xED)),
    ("基础层", "Kubernetes 云原生  |  信创 OS/CPU  |  等保三级  |  多租户", RGBColor(0xDC, 0x26, 0x26)),
]

for i, (name, tech, color) in enumerate(layers):
    y = Inches(1.5 + i * 1.1)
    box = add_shape(slide, Inches(0.5), y, Inches(2.5), Inches(0.9), color)
    add_text_box(slide, Inches(0.5), y, Inches(2.5), Inches(0.9),
                 name, 16, True, WHITE, PP_ALIGN.CENTER)
    box = add_shape(slide, Inches(3.2), y, Inches(9.5), Inches(0.9), LIGHT)
    add_text_box(slide, Inches(3.4), y, Inches(9.1), Inches(0.9),
                 tech, 14, False, DARK, PP_ALIGN.LEFT)

# ========== Slide 6: 16大核心功能模块 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "04 16 大核心功能模块", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

modules = [
    ("01", "数据连接器", "100+ 数据源"),
    ("02", "ETL 处理引擎", "批流一体"),
    ("03", "OLAP 分析引擎", "多维·即席·实时"),
    ("04", "AI Agent 引擎", "5 大智能体"),
    ("05", "NLP / NL2SQL", "自然语言查询"),
    ("06", "可视化引擎", "50+ 图表·大屏"),
    ("07", "指标中心", "统一指标·血缘"),
    ("08", "数据治理", "质量·元数据·目录"),
    ("09", "数据安全", "权限·脱敏·审计"),
    ("10", "嵌入式 BI", "iframe/SDK·白标"),
    ("11", "移动端", "iOS/Android/小程序"),
    ("12", "协作与分享", "评论·预警·推送"),
    ("13", "Excel 融合", "在线编辑·导入导出"),
    ("14", "多租户管理", "隔离·配额·计费"),
    ("15", "开放 API 平台", "RESTful·Webhook·SDK"),
    ("16", "运维监控", "监控·日志·性能"),
]

for i, (num, name, desc) in enumerate(modules):
    row = i // 4
    col = i % 4
    x = Inches(0.5 + col * 3.2)
    y = Inches(1.5 + row * 1.45)
    
    box = add_shape(slide, x, y, Inches(2.9), Inches(1.25), LIGHT)
    # Number badge
    badge = add_shape(slide, x + Inches(0.1), y + Inches(0.1), Inches(0.5), Inches(0.4), PRIMARY)
    add_text_box(slide, x + Inches(0.1), y + Inches(0.1), Inches(0.5), Inches(0.4),
                 num, 12, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.7), y + Inches(0.1), Inches(2.1), Inches(0.4),
                 name, 13, True, DARK)
    add_text_box(slide, x + Inches(0.7), y + Inches(0.5), Inches(2.1), Inches(0.6),
                 desc, 11, False, RGBColor(0x6B, 0x72, 0x80))

# ========== Slide 7: 5大AI Agent ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "05 5 大 AI Agent 架构", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

agents = [
    ("数据探索 Agent", "自动发现数据特征与关联", "统计分析 + 元数据挖掘"),
    ("NL2SQL Agent", "自然语言转 SQL 查询", "LLM + Schema 感知 + Few-shot"),
    ("可视化推荐 Agent", "智能推荐最佳图表类型", "规则引擎 + ML 模型"),
    ("洞察分析 Agent", "自动发现数据洞察与异常", "异常检测 + 趋势分析"),
    ("数据质量 Agent", "质量监控与智能修复", "规则引擎 + ML"),
]

for i, (name, ability, tech) in enumerate(agents):
    col = i % 3
    row = i // 3
    x = Inches(0.5 + col * 4.2)
    y = Inches(1.5 + row * 2.5)
    
    box = add_shape(slide, x, y, Inches(3.9), Inches(2.2), LIGHT)
    badge = add_shape(slide, x, y, Inches(3.9), Inches(0.6), PRIMARY)
    add_text_box(slide, x, y, Inches(3.9), Inches(0.6),
                 name, 16, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.2), y + Inches(0.75), Inches(3.5), Inches(0.5),
                 f"能力：{ability}", 12, False, DARK)
    add_text_box(slide, x + Inches(0.2), y + Inches(1.3), Inches(3.5), Inches(0.5),
                 f"技术：{tech}", 12, False, RGBColor(0x6B, 0x72, 0x80))

# LLM Gateway
box = add_shape(slide, Inches(0.5), Inches(5.5), Inches(12.3), Inches(1.5), RGBColor(0xEC, 0xFD, 0xF5))
add_text_box(slide, Inches(1), Inches(5.6), Inches(4), Inches(0.5),
             "LLM Gateway", 18, True, SECONDARY)
add_text_box(slide, Inches(1), Inches(6.1), Inches(11), Inches(0.8),
             "支持 Mock 模式（开发测试）  |  API 模式（通义千问/GLM/OpenAI）  |  Ollama 模式（私有化部署）\nNL2SQL 准确率目标 ≥ 95%，行业当前水平 85%-92%",
             13, False, DARK)

# ========== Slide 8: 核心差异化优势 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "06 核心差异化优势", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

advantages = [
    ("开源生态", "Apache 2.0 协议\n无许可证风险", PRIMARY),
    ("信创原生", "100% 国产化技术栈\n4芯片×3OS×5国产库", SECONDARY),
    ("中文原生", "5 语言 i18n\n中/英/日/韩/繁中", ACCENT),
    ("AI 全栈", "NL2SQL+RAG+归因\n+预测+Copilot", RGBColor(0x7C, 0x3A, 0xED)),
    ("数据源", "100+ 数据源\n统一接入", RGBColor(0xDC, 0x26, 0x26)),
    ("实时能力", "Flink ETL\nWebSocket+Kafka", GREEN),
    ("企业级", "指标中心+数据血缘\nRBAC/ABAC+等保三级", RGBColor(0x0D, 0x92, 0x76)),
    ("嵌入式", "钉钉/飞书/企微\nExcel 三向融合", RGBColor(0xEA, 0x58, 0x0C)),
]

for i, (title, desc, color) in enumerate(advantages):
    row = i // 4
    col = i % 4
    x = Inches(0.5 + col * 3.2)
    y = Inches(1.5 + row * 2.8)
    
    box = add_shape(slide, x, y, Inches(2.9), Inches(2.5), LIGHT)
    badge = add_shape(slide, x + Inches(0.8), y + Inches(0.3), Inches(1.3), Inches(1.3), color)
    add_text_box(slide, x + Inches(0.8), y + Inches(0.3), Inches(1.3), Inches(1.3),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.2), y + Inches(1.8), Inches(2.5), Inches(0.6),
                 desc, 11, False, DARK, PP_ALIGN.CENTER)

# ========== Slide 9: 竞品对比 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "06 竞品对比矩阵", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

table_data = [
    ["维度", "Power BI", "Tableau", "Qlik", "FineBI", "SBAI"],
    ["数据源数", "150+", "80+", "80+", "50+", "100+"],
    ["图表类型", "50+", "50+", "40+", "50+", "50+"],
    ["AI Agent", "1个", "1个", "有限", "有限", "5大"],
    ["NL2SQL", "Copilot", "Agent", "Advisor", "FineChatBI", "Agent"],
    ["指标中心", "有限", "有限", "✅", "✅", "✅"],
    ["数据血缘", "✅", "✅", "✅", "✅", "✅"],
    ["信创支持", "❌", "❌", "有限", "✅", "✅"],
    ["等保三级", "✅", "✅", "✅", "✅", "✅"],
]

add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(5.5), table_data)

# ========== Slide 10: 商业模式 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "07 商业模式与定价", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

revenue = [
    ("许可证收入", "2,000万", "500客户×4万/年", PRIMARY),
    ("SaaS 收入", "1,500万", "2,000客户×7,500/年", SECONDARY),
    ("定制开发", "800万", "大行业解决方案", ACCENT),
    ("技术服务", "500万", "培训+咨询+运维", GREEN),
]

for i, (name, amount, desc, color) in enumerate(revenue):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(2.2), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), color)
    add_text_box(slide, x, Inches(1.5), Inches(2.9), Inches(0.6),
                 name, 16, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.3), Inches(2.9), Inches(0.6),
                 amount, 28, True, DARK, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(3.0), Inches(2.9), Inches(0.5),
                 desc, 12, False, RGBColor(0x6B, 0x72, 0x80), PP_ALIGN.CENTER)

# Total
box = add_shape(slide, Inches(0.5), Inches(4.0), Inches(12.3), Inches(0.8), PRIMARY)
add_text_box(slide, Inches(0.5), Inches(4.0), Inches(12.3), Inches(0.8),
             "首年收入合计：4,800 万元", 24, True, WHITE, PP_ALIGN.CENTER)

# Pricing
pricing_data = [
    ["产品", "月费(USD)", "年费(CNY)", "SBAI 对标"],
    ["Power BI Pro", "$10/月", "¥864/年", "SBAI 基础版 ¥1,200/年"],
    ["Power BI Premium", "$20/月", "¥1,728/年", "SBAI 专业版 ¥3,600/年"],
    ["Tableau Creator", "$75/月", "¥6,480/年", "SBAI 企业版 ¥40,000/年"],
    ["Qlik Sense", "$30-70/月", "¥2,592-6,048/年", "SBAI 企业版 ¥40,000/年"],
]

add_table(slide, Inches(0.5), Inches(5.0), Inches(12.3), Inches(2.2), pricing_data)

# ========== Slide 11: 财务预测 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "08 财务预测", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

# Investment breakdown
inv_data = [
    ["类别", "金额(万)", "占比", "说明"],
    ["人力成本", "1,200", "48.0%", "30人×18个月"],
    ["硬件设备", "200", "8.0%", "开发服务器、测试设备"],
    ["云资源", "300", "12.0%", "阿里云/华为云环境"],
    ["软件授权", "200", "8.0%", "AI 模型 API、商业组件"],
    ["开源工具", "100", "4.0%", "开源组件维护升级"],
    ["培训推广", "200", "8.0%", "团队培训、产品推广"],
    ["风险预留", "300", "12.0%", "不可预见费用"],
]

add_table(slide, Inches(0.5), Inches(1.5), Inches(6), Inches(4.5), inv_data)

# ROI metrics
roi = [
    ("投资回收期", "约 7 个月"),
    ("内部收益率 IRR", "约 85%"),
    ("3 年净现值 NPV", "约 6,500 万"),
    ("首年投入产出比", "1 : 1.92"),
]

for i, (label, value) in enumerate(roi):
    y = Inches(1.5 + i * 1.2)
    box = add_shape(slide, Inches(7), y, Inches(5.8), Inches(1.0), LIGHT)
    add_text_box(slide, Inches(7.2), y + Inches(0.05), Inches(5.4), Inches(0.4),
                 label, 14, False, RGBColor(0x6B, 0x72, 0x80))
    add_text_box(slide, Inches(7.2), y + Inches(0.4), Inches(5.4), Inches(0.5),
                 value, 24, True, PRIMARY)

# ========== Slide 12: 实施里程碑 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "09 实施里程碑", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

milestones = [
    ("M1", "2026-08", "项目启动", "团队组建、环境就绪", PRIMARY),
    ("M2", "2026-09", "需求冻结", "需求规格签署", SECONDARY),
    ("M3", "2026-10", "架构评审", "架构设计通过", ACCENT),
    ("M4", "2026-12", "Alpha 版", "数据连接+ETL+OLAP", GREEN),
    ("M5", "2027-03", "Beta 版", "5 个 Agent 上线", RGBColor(0x7C, 0x3A, 0xED)),
    ("M6", "2027-06", "RC 版", "16 模块完整", RGBColor(0xDC, 0x26, 0x26)),
    ("M7", "2027-07", "测试优化", "性能/安全测试", RGBColor(0xEA, 0x58, 0x0C)),
    ("M8", "2027-09", "GA 发布", "正式商用", PRIMARY),
]

# Timeline line
shape = add_shape(slide, Inches(1), Inches(3.7), Inches(11.3), Inches(0.08), LIGHT)

for i, (name, time, title, desc, color) in enumerate(milestones):
    x = Inches(0.5 + i * 1.55)
    # Circle
    circle = slide.shapes.add_shape(MSO_SHAPE.OVAL, x + Inches(0.55), Inches(3.5), Inches(0.5), Inches(0.5))
    circle.fill.solid()
    circle.fill.fore_color.rgb = color
    circle.line.fill.background()
    
    # Above
    add_text_box(slide, x, Inches(2.0), Inches(1.6), Inches(0.4),
                 name, 14, True, color, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.4), Inches(1.6), Inches(0.4),
                 time, 11, False, RGBColor(0x6B, 0x72, 0x80), PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.8), Inches(1.6), Inches(0.5),
                 title, 12, True, DARK, PP_ALIGN.CENTER)
    
    # Below
    add_text_box(slide, x, Inches(4.2), Inches(1.6), Inches(0.8),
                 desc, 10, False, RGBColor(0x6B, 0x72, 0x80), PP_ALIGN.CENTER)

# Four phases
phases = [
    ("核心平台\n08-12月", "数据连接+ETL\n+OLAP+可视化"),
    ("AI 能力\n01-03月", "5大Agent\n+NL2SQL"),
    ("功能完善\n04-06月", "嵌入式+移动端\n+协作"),
    ("测试发布\n07-09月", "性能测试\n+安全测试+GA"),
]

for i, (phase, content) in enumerate(phases):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(5.5), Inches(2.9), Inches(1.5), LIGHT)
    add_text_box(slide, x + Inches(0.2), Inches(5.6), Inches(2.5), Inches(0.6),
                 phase, 12, True, PRIMARY, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.2), Inches(6.2), Inches(2.5), Inches(0.6),
                 content, 11, False, DARK, PP_ALIGN.CENTER)

# ========== Slide 13: 融资计划 ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)

add_text_box(slide, Inches(0.5), Inches(0.4), Inches(12), Inches(0.8),
             "10 融资计划", 32, True, PRIMARY)
shape = add_shape(slide, Inches(0.5), Inches(1.1), Inches(2.5), Inches(0.06), ACCENT)

# Funding details
box = add_shape(slide, Inches(0.5), Inches(1.5), Inches(6), Inches(3.0), LIGHT)
add_text_box(slide, Inches(0.7), Inches(1.6), Inches(5.6), Inches(0.5),
             "融资需求", 20, True, PRIMARY)

fund_items = [
    ("融资轮次", "Pre-A 轮"),
    ("融资金额", "2,000 万元"),
    ("出让股权", "10%"),
    ("估值", "2 亿元"),
]

for i, (label, value) in enumerate(fund_items):
    y = Inches(2.2 + i * 0.55)
    add_text_box(slide, Inches(0.9), y, Inches(2), Inches(0.45),
                 label, 14, False, RGBColor(0x6B, 0x72, 0x80))
    add_text_box(slide, Inches(3), y, Inches(3), Inches(0.45),
                 value, 16, True, DARK)

# Fund usage
box = add_shape(slide, Inches(6.8), Inches(1.5), Inches(6), Inches(3.0), LIGHT)
add_text_box(slide, Inches(7), Inches(1.6), Inches(5.6), Inches(0.5),
             "资金用途", 20, True, PRIMARY)

usage = [
    ("产品研发", "60%", "AI Agent 与核心引擎迭代"),
    ("市场与销售", "20%", "行业标杆客户拓展"),
    ("人才引进", "15%", "AI + BI 核心团队扩充"),
    ("运营储备", "5%", "持续服务与生态建设"),
]

for i, (name, pct, desc) in enumerate(usage):
    y = Inches(2.2 + i * 0.55)
    add_text_box(slide, Inches(7.2), y, Inches(2), Inches(0.45),
                 f"{name} ({pct})", 14, True, DARK)
    add_text_box(slide, Inches(9.5), y, Inches(3), Inches(0.45),
                 desc, 12, False, RGBColor(0x6B, 0x72, 0x80))

# ROI summary
roi_items = [
    ("首年收入目标", "4,800 万元"),
    ("3 年 NPV", "约 6,500 万元"),
    ("IRR", "约 85%"),
    ("5 年总成本", "低于所有商业采购方案"),
]

for i, (label, value) in enumerate(roi_items):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(4.8), Inches(2.9), Inches(1.2), PRIMARY)
    add_text_box(slide, x, Inches(4.9), Inches(2.9), Inches(0.4),
                 label, 12, False, RGBColor(0xBF, 0xDB, 0xFE), PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(5.3), Inches(2.9), Inches(0.5),
                 value, 18, True, WHITE, PP_ALIGN.CENTER)

# ========== Slide 14: Thank You ==========
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, PRIMARY)

shape = add_shape(slide, Inches(0), Inches(0), Inches(2), Inches(7.5), RGBColor(0x0A, 0x73, 0x5E))

add_text_box(slide, Inches(1), Inches(2), Inches(11), Inches(1.5),
             "Thank You", 60, True, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(3.8), Inches(11), Inches(1),
             "SBAI 超级商业智能平台", 32, False, RGBColor(0xBF, 0xDB, 0xFE), PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(5), Inches(11), Inches(0.8),
             "连接一切数据 · 洞察一切业务", 24, False, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(6), Inches(11), Inches(0.5),
             "AI Agent 驱动的下一代企业级 BI 平台", 16, False, RGBColor(0xBF, 0xDB, 0xFE), PP_ALIGN.CENTER)

# Save
output_path = "/Users/caosunliu/Documents/Super Business Artificial Intelligence/SBAI整体解决方案.pptx"
prs.save(output_path)
print(f"PPT saved to: {output_path}")
