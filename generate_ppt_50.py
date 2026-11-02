#!/usr/bin/env python3
"""Generate SBAI 50-page Comprehensive Solution PPT"""

from pptx import Presentation
from pptx.util import Inches, Pt, Emu
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE
import os

# Colors
PRIMARY = RGBColor(0x1A, 0x56, 0xDB)
SECONDARY = RGBColor(0x0D, 0x92, 0x76)
DARK = RGBColor(0x1F, 0x29, 0x37)
LIGHT = RGBColor(0xF3, 0xF4, 0xF6)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
ACCENT = RGBColor(0xF5, 0x9E, 0x0B)
GREEN = RGBColor(0x10, 0xB9, 0x81)
RED = RGBColor(0xDC, 0x26, 0x26)
PURPLE = RGBColor(0x7C, 0x3A, 0xED)
ORANGE = RGBColor(0xEA, 0x58, 0x0C)
TEAL = RGBColor(0x0D, 0x92, 0x76)
GRAY = RGBColor(0x6B, 0x72, 0x80)
LIGHTBLUE = RGBColor(0xBF, 0xDB, 0xFE)
LIGHTGREEN = RGBColor(0xEC, 0xFD, 0xF5)
LIGHTPURPLE = RGBColor(0xF3, 0xE8, 0xFF)

prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)

def add_bg(slide, color):
    bg = slide.background
    fill = bg.fill
    fill.solid()
    fill.fore_color.rgb = color

def add_shape(slide, left, top, width, height, color):
    shape = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, left, top, width, height)
    shape.fill.solid()
    shape.fill.fore_color.rgb = color
    shape.line.fill.background()
    shape.shadow.inherit = False
    return shape

def add_rect(slide, left, top, width, height, color):
    shape = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, left, top, width, height)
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

def add_multiline_box(slide, left, top, width, height, lines, font_size=12, color=DARK, alignment=PP_ALIGN.LEFT, line_spacing=1.2):
    txBox = slide.shapes.add_textbox(left, top, width, height)
    tf = txBox.text_frame
    tf.word_wrap = True
    for i, line in enumerate(lines):
        if i == 0:
            p = tf.paragraphs[0]
        else:
            p = tf.add_paragraph()
        p.text = line
        p.font.size = Pt(font_size)
        p.font.color.rgb = color
        p.alignment = alignment
        p.space_after = Pt(font_size * (line_spacing - 1))
    return txBox

def add_table(slide, left, top, width, height, data, col_widths=None, font_size=9):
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
                paragraph.font.size = Pt(font_size)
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

def add_section_header(slide, number, title):
    add_bg(slide, PRIMARY)
    add_rect(slide, Inches(0), Inches(0), Inches(2), Inches(7.5), SECONDARY)
    add_text_box(slide, Inches(0.5), Inches(2), Inches(12), Inches(1),
                 f"PART {number}", 48, True, LIGHTBLUE, PP_ALIGN.CENTER)
    add_text_box(slide, Inches(0.5), Inches(3.5), Inches(12), Inches(1.5),
                 title, 36, True, WHITE, PP_ALIGN.CENTER)

def add_page_title(slide, title, subtitle=""):
    add_bg(slide, WHITE)
    add_text_box(slide, Inches(0.5), Inches(0.3), Inches(12), Inches(0.7),
                 title, 28, True, PRIMARY)
    add_rect(slide, Inches(0.5), Inches(0.95), Inches(2.5), Inches(0.05), ACCENT)
    if subtitle:
        add_text_box(slide, Inches(0.5), Inches(1.1), Inches(12), Inches(0.4),
                     subtitle, 14, False, GRAY)

def add_footer(slide, page_num, total=50):
    add_text_box(slide, Inches(11), Inches(7.1), Inches(2), Inches(0.3),
                 f"{page_num} / {total}", 9, False, GRAY, PP_ALIGN.RIGHT)
    add_text_box(slide, Inches(0.5), Inches(7.1), Inches(3), Inches(0.3),
                 "SBAI 超级商业智能平台", 9, False, GRAY)

page = 0

# ============================================================
# SLIDE 1: COVER
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, PRIMARY)
add_rect(slide, Inches(0), Inches(0), Inches(2.5), Inches(7.5), SECONDARY)
add_text_box(slide, Inches(1), Inches(1.2), Inches(11), Inches(1.2),
             "SBAI 超级商业智能平台", 52, True, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(2.8), Inches(11), Inches(1),
             "AI Agent 驱动的下一代企业级 BI 平台", 28, False, LIGHTBLUE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(4.2), Inches(11), Inches(0.8),
             "整体解决方案  ·  技术架构  ·  商业计划", 32, True, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(5.5), Inches(11), Inches(0.5),
             "基于全球 Top 20 + 中国 Top 5 BI 工具深度对标分析", 16, False, LIGHTBLUE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(6.5), Inches(11), Inches(0.4),
             "2026 年 8 月  |  V3.0", 14, False, LIGHTBLUE, PP_ALIGN.CENTER)

# ============================================================
# SLIDE 2: TABLE OF CONTENTS
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, WHITE)
add_page_title(slide, "目  录")

chapters = [
    ("01", "项目定位与价值主张", PRIMARY),
    ("02", "行业痛点与市场机会", SECONDARY),
    ("03", "解决方案总览", ACCENT),
    ("04", "技术架构详解", PURPLE),
    ("05", "16 大核心功能模块", GREEN),
    ("06", "5 大 AI Agent 架构", RED),
    ("07", "竞品对比分析", ORANGE),
    ("08", "商业模式与定价", PRIMARY),
    ("09", "财务预测与投资回报", SECONDARY),
    ("10", "实施计划与团队", ACCENT),
    ("11", "CMMI5 质量体系", PURPLE),
    ("12", "信创适配与合规", GREEN),
    ("13", "API 与集成能力", RED),
    ("14", "风险管控与融资", ORANGE),
]

for i, (num, title, color) in enumerate(chapters):
    row = i // 2
    col = i % 2
    x = Inches(0.8 + col * 6.2)
    y = Inches(1.5 + row * 1.3)
    badge = add_shape(slide, x, y, Inches(0.6), Inches(0.55), color)
    add_text_box(slide, x, y, Inches(0.6), Inches(0.55), num, 16, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.8), y + Inches(0.05), Inches(5), Inches(0.5),
                 title, 18, False, DARK)

add_footer(slide, page)

# ============================================================
# PART 1: 项目定位与价值主张
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "01", "项目定位与价值主张")
add_footer(slide, page)

# --- Slide: 一句话价值主张 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "一句话价值主张", "整合 25 款主流 BI 工具核心优势，打造全能型企业级 BI 平台")

box = add_shape(slide, Inches(0.5), Inches(1.8), Inches(12.3), Inches(1.2), PRIMARY)
add_text_box(slide, Inches(1), Inches(1.9), Inches(11.3), Inches(1),
             '"连接一切数据、洞察一切业务" —— AI Agent 驱动的下一代企业级 BI 平台',
             20, True, WHITE, PP_ALIGN.CENTER)

metrics = [
    ("100+", "数据源接入", "Power BI 150+ / Tableau 80+", PRIMARY),
    ("5 个", "专业 AI Agent", "Power BI 1个 / Tableau 1个", SECONDARY),
    ("16 个", "核心功能模块", "FineBI 15+ / Power BI 20+", ACCENT),
    ("CMMI5", "质量体系", "SCAMPI Class A 评估就绪", GREEN),
]

for i, (value, label, benchmark, color) in enumerate(metrics):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(3.3), Inches(2.9), Inches(3.5), LIGHT)
    badge = add_shape(slide, x + Inches(0.7), Inches(3.5), Inches(1.5), Inches(1.5), color)
    add_text_box(slide, x + Inches(0.7), Inches(3.6), Inches(1.5), Inches(1.3),
                 value, 28, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(5.2), Inches(2.9), Inches(0.5),
                 label, 16, True, DARK, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(5.8), Inches(2.9), Inches(0.8),
                 f"行业对标：{benchmark}", 11, False, GRAY, PP_ALIGN.CENTER)

add_footer(slide, page)

# --- Slide: 核心目标 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "核心目标", "四维目标体系，全面领先行业")

goals = [
    ("市场目标", "三年内进入国内 BI 市场 Top 5\n市场份额 ≥ 8%\n累计企业客户 500+", "FineBI 18.5%\nQuickBI 8.2%", PRIMARY),
    ("技术目标", "NL2SQL 准确率 ≥ 95%\n亿级数据查询响应 ≤ 5 秒\n系统可用性 ≥ 99.9%", "行业平均\n85%-92%", SECONDARY),
    ("商业目标", "首年收入 4,800 万元\n投资回收期约 7 个月\n内部收益率约 85%", "Tableau\n$75/月/用户", ACCENT),
    ("合规目标", "通过等保三级认证\n全面支持信创国产化\nSCAMPI A 评估就绪", "FineBI\n信创支持", GREEN),
]

for i, (title, content, benchmark, color) in enumerate(goals):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(5.3), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.7), color)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.6),
                 title, 18, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.4), Inches(2.5), Inches(2.5),
                      content.split("\n"), 13, DARK, PP_ALIGN.LEFT)
    add_shape(slide, x + Inches(0.2), Inches(4.8), Inches(2.5), Inches(1.8), WHITE)
    add_text_box(slide, x + Inches(0.2), Inches(4.85), Inches(2.5), Inches(0.3),
                 "行业对标", 11, True, GRAY, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(5.2), Inches(2.5), Inches(1.2),
                      benchmark.split("\n"), 11, GRAY, PP_ALIGN.CENTER)

add_footer(slide, page)

# ============================================================
# PART 2: 行业痛点与市场机会
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "02", "行业痛点与市场机会")
add_footer(slide, page)

# --- Slide: 痛点一 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "痛点一：工具碎片化 —— 企业深陷数据孤岛")

pain1_data = [
    ["痛点", "现状", "行业数据"],
    ["工具碎片化", "企业平均使用 3-5 个数据分析工具", "Gartner 2025 报告"],
    ["数据孤岛", "各系统数据无法打通，无法支撑全局经营决策", "90% 企业普遍现状"],
    ["分析效率低下", "业务人员依赖 IT 出报表，平均等待 3-7 天", "行业平均"],
    ["成本高企", "多工具采购与维护成本持续攀升", "Tableau $75/月 + Power BI $20/月"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(3), pain1_data, font_size=11)

box = add_shape(slide, Inches(0.5), Inches(5), Inches(12.3), Inches(2), LIGHTGREEN)
add_text_box(slide, Inches(1), Inches(5.1), Inches(5), Inches(0.5),
             "SBAI 解决方案", 18, True, SECONDARY)
add_multiline_box(slide, Inches(1), Inches(5.6), Inches(11), Inches(1.2),
                  ["• 100+ 数据源统一接入，打破数据孤岛",
                   "• 自助式分析，业务人员无需依赖 IT",
                   "• 一站式平台替代多工具采购，降低 60%+ 成本"], 13, DARK)

add_footer(slide, page)

# --- Slide: 痛点二 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "痛点二：AI 能力薄弱 —— 现有 BI 缺乏智能内核")

pain2_data = [
    ["痛点", "现状", "Top 20 对标"],
    ["AI 停留在辅助层", "现有 BI 的 AI 仅是辅助功能", "Power BI Copilot / Tableau Agent"],
    ["无法主动洞察", "不能自动发现数据异常、趋势与潜在机会", "ThoughtSpot Sage AI"],
    ["中文支持不足", "国际工具中文 NLP 能力有限", "FineChatBI / 智能小Q"],
    ["分析门槛高", "业务人员依赖专业分析师", "DataEase 零代码"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(3), pain2_data, font_size=11)

box = add_shape(slide, Inches(0.5), Inches(5), Inches(12.3), Inches(2), LIGHTGREEN)
add_text_box(slide, Inches(1), Inches(5.1), Inches(5), Inches(0.5),
             "SBAI 解决方案", 18, True, SECONDARY)
add_multiline_box(slide, Inches(1), Inches(5.6), Inches(11), Inches(1.2),
                  ["• 5 大 AI Agent 协同，主动发现洞察",
                   "• NL2SQL 自然语言查询，准确率 ≥ 95%",
                   "• 中文原生 NLP，5 语言 i18n 支持"], 13, DARK)

add_footer(slide, page)

# --- Slide: 痛点三 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "痛点三：国际垄断与信创缺口 —— 进口替代窗口开启")

pain3_data = [
    ["痛点", "现状", "市场机会"],
    ["国际厂商垄断", "Tableau / Power BI / Qlik 占据高端市场", "Gartner 领导者象限"],
    ["数据安全隐患", "境外产品存在数据出境与供应链安全风险", "数据安全法/个保法"],
    ["成本高昂", "高端 BI 按用户授权，千人规模 5 年成本超 3,000 万", "SBAI 5年 2,500 万"],
    ["信创缺口", "缺乏全面支持信创环境的国产 BI 平台", "FineBI 信创支持"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(3), pain3_data, font_size=11)

box = add_shape(slide, Inches(0.5), Inches(5), Inches(12.3), Inches(2), LIGHTGREEN)
add_text_box(slide, Inches(1), Inches(5.1), Inches(5), Inches(0.5),
             "SBAI 解决方案", 18, True, SECONDARY)
add_multiline_box(slide, Inches(1), Inches(5.6), Inches(11), Inches(1.2),
                  ["• Apache 2.0 开源，无许可证风险",
                   "• 100% 国产化技术栈，信创原生",
                   "• 5 年总成本 2,500 万，低于所有商业采购方案"], 13, DARK)

add_footer(slide, page)

# --- Slide: 市场机会 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "市场机会：高速增长的千亿级 BI 赛道")

market_data = [
    ["指标", "数值", "来源"],
    ["2026 年全球 BI 市场规模", "333 亿美元", "Gartner 2025"],
    ["中国 BI 市场年复合增长率", "> 20%", "IDC 2025"],
    ["目标市场位次", "Top 5", "3 年内"],
    ["目标市场份额", "≥ 8%", "FineBI 18.5% / QuickBI 8.2%"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(6), Inches(2.5), market_data, font_size=11)

drivers = [
    ("信创政策驱动", "信创替代政策推动国产 BI 需求爆发"),
    ("AI 技术成熟", "大模型技术进入可工程化阶段"),
    ("转型深水区", "企业数据孤岛严重、分析效率低下"),
    ("竞争倒逼", "头部厂商加速 AI 化布局，窗口期有限"),
]
for i, (title, desc) in enumerate(drivers):
    y = Inches(1.5 + i * 1.3)
    box = add_shape(slide, Inches(7), y, Inches(5.8), Inches(1.1), LIGHT)
    badge = add_shape(slide, Inches(7), y, Inches(0.08), Inches(1.1), ACCENT)
    add_text_box(slide, Inches(7.3), y + Inches(0.1), Inches(5.2), Inches(0.4),
                 title, 14, True, DARK)
    add_text_box(slide, Inches(7.3), y + Inches(0.5), Inches(5.2), Inches(0.5),
                 desc, 12, False, GRAY)

add_footer(slide, page)

# ============================================================
# PART 3: 解决方案总览
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "03", "解决方案总览")
add_footer(slide, page)

# --- Slide: 解决方案架构 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "一站式数据智能分析平台", "数据接入 → 处理 → 智能分析 → 可视化决策 全链路闭环")

layers = [
    ("数据接入层", "100+ 数据源统一接入\nMySQL / Oracle / ClickHouse / Kafka / API / Excel …", PRIMARY),
    ("ETL 数据处理层", "可视化 ETL · 批流一体\n数据质量与脱敏 · 增量同步 CDC", SECONDARY),
    ("智能分析层", "OLAP 多维分析 · AI Agent ×5\nNL2SQL 自然语言查询", ACCENT),
    ("可视化与决策层", "50+ 图表 · 仪表盘 · 数据大屏\n移动端 · 嵌入式 BI", GREEN),
]

for i, (name, tech, color) in enumerate(layers):
    y = Inches(1.5 + i * 1.4)
    box = add_shape(slide, Inches(0.5), y, Inches(2.5), Inches(1.2), color)
    add_text_box(slide, Inches(0.5), y + Inches(0.1), Inches(2.5), Inches(1),
                 name, 16, True, WHITE, PP_ALIGN.CENTER)
    box = add_shape(slide, Inches(3.2), y, Inches(9.5), Inches(1.2), LIGHT)
    add_multiline_box(slide, Inches(3.5), y + Inches(0.1), Inches(9), Inches(1),
                      tech.split("\n"), 13, DARK)

add_footer(slide, page)

# --- Slide: 三类核心用户 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "典型使用场景：三类核心用户")

users = [
    ("业务分析师", "用自然语言向平台提问，\n自动生成报表与洞察", "过去依赖 IT 出报表，\n等待 3-7 天", "分钟级自助分析，\n效率提升 10 倍", PRIMARY),
    ("企业管理层", "手机随时查看经营大盘、\n预警订阅与推送", "决策滞后于\n业务变化", "实时掌控\n经营动态", SECONDARY),
    ("数据工程师", "可视化 ETL 编排、\n数据治理与数据质量监控", "多源数据清洗\n耗时耗力", "运维工作量\n下降 60%", ACCENT),
]

for i, (role, scene, pain, value, color) in enumerate(users):
    x = Inches(0.5 + i * 4.2)
    box = add_shape(slide, x, Inches(1.5), Inches(3.9), Inches(5.3), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(3.9), Inches(0.7), color)
    add_text_box(slide, x, Inches(1.55), Inches(3.9), Inches(0.6),
                 role, 20, True, WHITE, PP_ALIGN.CENTER)
    
    add_text_box(slide, x + Inches(0.2), Inches(2.4), Inches(3.5), Inches(0.3),
                 "使用场景", 12, True, color)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.7), Inches(3.5), Inches(1.2),
                      scene.split("\n"), 12, DARK)
    
    add_text_box(slide, x + Inches(0.2), Inches(4.0), Inches(3.5), Inches(0.3),
                 "痛点", 12, True, RED)
    add_multiline_box(slide, x + Inches(0.2), Inches(4.3), Inches(3.5), Inches(1),
                      pain.split("\n"), 12, DARK)
    
    add_text_box(slide, x + Inches(0.2), Inches(5.4), Inches(3.5), Inches(0.3),
                 "价值", 12, True, GREEN)
    add_multiline_box(slide, x + Inches(0.2), Inches(5.7), Inches(3.5), Inches(1),
                      value.split("\n"), 12, DARK)

add_footer(slide, page)

# ============================================================
# PART 4: 技术架构详解
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "04", "技术架构详解")
add_footer(slide, page)

# --- Slide: 总体架构 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "总体技术架构", "五层架构，全栈自研")

arch_layers = [
    ("应用层", "Vue 3 Web  |  可视化引擎  |  移动端  |  嵌入式 BI  |  数据大屏", PRIMARY),
    ("智能层", "AI Agent ×5  |  NL2SQL  |  RAG  |  指标中心  |  数据血缘  |  知识库", SECONDARY),
    ("计算层", "Flink 流计算  |  Spark 批计算  |  ClickHouse OLAP  |  Quartz 调度", ACCENT),
    ("存储层", "MySQL  |  Redis  |  Elasticsearch  |  Kafka  |  Neo4j  |  对象存储", PURPLE),
    ("基础层", "Kubernetes 云原生  |  信创 OS/CPU  |  等保三级  |  多租户  |  Docker", RED),
]

for i, (name, tech, color) in enumerate(arch_layers):
    y = Inches(1.3 + i * 1.15)
    box = add_shape(slide, Inches(0.5), y, Inches(2.2), Inches(0.95), color)
    add_text_box(slide, Inches(0.5), y + Inches(0.15), Inches(2.2), Inches(0.65),
                 name, 16, True, WHITE, PP_ALIGN.CENTER)
    box = add_shape(slide, Inches(2.9), y, Inches(9.9), Inches(0.95), LIGHT)
    add_text_box(slide, Inches(3.1), y + Inches(0.15), Inches(9.5), Inches(0.65),
                 tech, 13, False, DARK)

add_footer(slide, page)

# --- Slide: 前端架构 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "前端技术架构", "Vue 3 + PrimeVue + ECharts + Tailwind CSS")

fe_data = [
    ["组件", "技术选型", "版本", "用途"],
    ["框架", "Vue 3", "3.4.29", "响应式 UI 框架"],
    ["构建工具", "Vite", "5.3.1", "极速构建与热重载"],
    ["UI 组件库", "PrimeVue", "4.3.1", "企业级 UI 组件"],
    ["CSS 框架", "Tailwind CSS", "3.4.7", "原子化 CSS"],
    ["图表引擎", "ECharts", "6.1.0", "50+ 图表类型"],
    ["GIS 地图", "Leaflet", "1.9.4", "空间数据可视化"],
    ["状态管理", "Pinia", "2.1.0", "全局状态管理"],
    ["路由", "Vue Router", "4.3.3", "SPA 路由管理"],
    ["富文本", "Quill", "1.3.7", "报告编辑器"],
    ["HTTP", "Axios", "1.7.0", "API 请求"],
    ["代码保护", "JS Obfuscator", "5.5.0", "前端代码混淆"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(5.5), fe_data, font_size=10)

add_footer(slide, page)

# --- Slide: 后端架构 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "后端技术架构", "Spring Boot 3.3.5 + Java 21 + 21 个模块")

be_data = [
    ["组件", "技术选型", "版本", "用途"],
    ["核心框架", "Spring Boot", "3.3.5", "微服务框架"],
    ["语言", "Java", "21 LTS", "长期支持版本"],
    ["安全", "Spring Security + JWT", "0.12.6", "认证授权"],
    ["连接池", "Alibaba Druid", "1.2.23", "数据库连接池"],
    ["缓存", "Redis (Jedis)", "-", "高性能缓存"],
    ["搜索", "Elasticsearch", "8.15.0", "全文搜索 + 向量"],
    ["消息队列", "Kafka / RabbitMQ / RocketMQ", "-", "异步消息"],
    ["OLAP", "ClickHouse JDBC", "0.7.2", "实时 OLAP"],
    ["图数据库", "Neo4j JDBC", "6.3.1", "数据血缘"],
    ["调度", "Quartz", "-", "定时任务"],
    ["Excel", "Apache POI", "5.2.5", "Excel 读写"],
    ["大数据", "Hadoop / Parquet / Hive", "3.3.6", "大数据处理"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(5.5), be_data, font_size=10)

add_footer(slide, page)

# --- Slide: 数据库支持 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "100+ 数据源支持", "覆盖关系型、NoSQL、OLAP、消息队列、云服务")

db_categories = [
    ("关系型数据库", ["MySQL", "PostgreSQL", "Oracle", "SQL Server", "MariaDB", "SQLite", "达梦", "OceanBase", "openGauss"], PRIMARY),
    ("OLAP 数据库", ["ClickHouse", "Apache Doris", "Trino", "StarRocks", "Vertica", "TDengine"], SECONDARY),
    ("NoSQL 数据库", ["MongoDB", "Redis", "Cassandra", "Neo4j", "Elasticsearch"], ACCENT),
    ("大数据平台", ["Apache Hive", "Apache Spark", "Google BigQuery", "Snowflake", "Amazon Redshift"], GREEN),
    ("消息队列", ["Apache Kafka", "RabbitMQ", "Apache RocketMQ", "Apache Pulsar"], PURPLE),
    ("国产数据库", ["达梦 DM8", "OceanBase", "openGauss", "TiDB", "TDengine"], RED),
]

for i, (category, dbs, color) in enumerate(db_categories):
    row = i // 3
    col = i % 3
    x = Inches(0.5 + col * 4.2)
    y = Inches(1.5 + row * 2.8)
    box = add_shape(slide, x, y, Inches(3.9), Inches(2.5), LIGHT)
    badge = add_shape(slide, x, y, Inches(3.9), Inches(0.5), color)
    add_text_box(slide, x, y + Inches(0.05), Inches(3.9), Inches(0.4),
                 category, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), y + Inches(0.6), Inches(3.5), Inches(1.8),
                      [f"• {db}" for db in dbs], 11, DARK)

add_footer(slide, page)

# --- Slide: 部署架构 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "部署架构", "Docker + Kubernetes 云原生部署")

deploy_services = [
    ("sbai-frontend", "Nginx + Vue 3", "80", "静态资源 + 反向代理"),
    ("sbai-ai-startup", "Spring Boot JAR", "8080", "REST API + WebSocket"),
    ("sbai-formdata", "Form Service", "8083", "表单数据服务"),
    ("MySQL 8.0", "Primary DB", "3306", "主数据库"),
    ("Redis", "Cache", "6379", "缓存 + 会话"),
    ("Elasticsearch", "Search Engine", "9200", "全文搜索 + 向量"),
    ("Kafka", "Message Queue", "9092", "异步消息"),
]

deploy_data = [["服务", "技术", "端口", "说明"]] + deploy_services
add_table(slide, Inches(0.5), Inches(1.5), Inches(7), Inches(4.5), deploy_data, font_size=10)

features = [
    "Docker Compose 一键部署",
    "Kubernetes HPA 自动扩缩容",
    "Nginx 反向代理 + SSL",
    "环境变量配置管理",
    "健康检查 + 自动重启",
    "日志收集 + 监控告警",
]
for i, feat in enumerate(features):
    y = Inches(1.5 + i * 0.6)
    add_text_box(slide, Inches(8), y, Inches(5), Inches(0.5),
                 f"✓  {feat}", 13, False, DARK)

add_footer(slide, page)

# ============================================================
# PART 5: 16大核心功能模块
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "05", "16 大核心功能模块")
add_footer(slide, page)

# --- Slide: 模块总览 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "16 大核心功能模块总览")

modules = [
    ("01", "数据连接器", "100+ 数据源", PRIMARY),
    ("02", "ETL 处理引擎", "批流一体", SECONDARY),
    ("03", "OLAP 分析引擎", "多维·即席·实时", ACCENT),
    ("04", "AI Agent 引擎", "5 大智能体", GREEN),
    ("05", "NLP / NL2SQL", "自然语言查询", PURPLE),
    ("06", "可视化引擎", "50+ 图表·大屏", RED),
    ("07", "指标中心", "统一指标·血缘", ORANGE),
    ("08", "数据治理", "质量·元数据·目录", PRIMARY),
    ("09", "数据安全", "权限·脱敏·审计", SECONDARY),
    ("10", "嵌入式 BI", "iframe/SDK·白标", ACCENT),
    ("11", "移动端", "iOS/Android/小程序", GREEN),
    ("12", "协作与分享", "评论·预警·推送", PURPLE),
    ("13", "Excel 融合", "在线编辑·导入导出", RED),
    ("14", "多租户管理", "隔离·配额·计费", ORANGE),
    ("15", "开放 API 平台", "RESTful·Webhook·SDK", PRIMARY),
    ("16", "运维监控", "监控·日志·性能", SECONDARY),
]

for i, (num, name, desc, color) in enumerate(modules):
    row = i // 4
    col = i % 4
    x = Inches(0.5 + col * 3.2)
    y = Inches(1.3 + row * 1.5)
    box = add_shape(slide, x, y, Inches(2.9), Inches(1.3), LIGHT)
    badge = add_shape(slide, x + Inches(0.1), y + Inches(0.1), Inches(0.5), Inches(0.4), color)
    add_text_box(slide, x + Inches(0.1), y + Inches(0.1), Inches(0.5), Inches(0.4),
                 num, 11, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.7), y + Inches(0.1), Inches(2.1), Inches(0.4),
                 name, 12, True, DARK)
    add_text_box(slide, x + Inches(0.7), y + Inches(0.55), Inches(2.1), Inches(0.6),
                 desc, 10, False, GRAY)

add_footer(slide, page)

# --- Slide: 数据连接器 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 01：数据连接器", "100+ 数据源统一接入，SPI 适配器架构")

ds_data = [
    ["适配器", "支持数据源", "连接方式"],
    ["GenericJdbcAdapter", "MySQL/PG/Oracle/SQL Server/ClickHouse/Hive/Trino 等", "JDBC"],
    ["MongoDbAdapter", "MongoDB", "MongoDB Driver"],
    ["RedisAdapter", "Redis", "Jedis"],
    ["ElasticsearchAdapter", "Elasticsearch 8.x", "REST Client"],
    ["CassandraAdapter", "Apache Cassandra", "DataStax Driver"],
    ["BigQueryAdapter", "Google BigQuery", "Cloud Client"],
    ["SnowflakeAdapter", "Snowflake", "JDBC"],
    ["KafkaAdapter", "Apache Kafka", "Kafka Client"],
    ["RabbitMqAdapter", "RabbitMQ", "AMQP Client"],
    ["RocketMqAdapter", "Apache RocketMQ", "RocketMQ Client"],
    ["FileAdapter", "CSV/Excel/JSON/Parquet", "文件系统"],
    ["ApiAdapter", "RESTful API", "HTTP Client"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(5.5), ds_data, font_size=9)

add_footer(slide, page)

# --- Slide: ETL引擎 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 02：ETL 处理引擎", "可视化 ETL 编辑器，DAG 执行引擎")

etl_features = [
    ("可视化编辑器", "拖拽式节点/边 DAG 编辑器，\n支持多种 ETL 节点类型"),
    ("批流一体", "同时支持批量和实时\n数据处理模式"),
    ("运行历史", "完整的任务执行历史记录，\n支持重试和日志查看"),
    ("数据质量", "内置数据质量检查规则，\n异常数据自动告警"),
]

for i, (title, desc) in enumerate(etl_features):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(2.5), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), SECONDARY)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(1.5),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

etl_api = [
    ["API 端点", "方法", "说明"],
    ["/etl/pipelines", "POST", "创建流水线"],
    ["/etl/pipelines", "GET", "列出流水线"],
    ["/etl/pipelines/{id}", "GET", "获取流水线"],
    ["/etl/pipelines/{id}", "PUT", "更新流水线"],
    ["/etl/pipelines/{id}", "DELETE", "删除流水线"],
    ["/etl/pipelines/{id}/run", "POST", "执行流水线"],
    ["/etl/pipelines/{id}/runs", "GET", "获取运行历史"],
]
add_table(slide, Inches(0.5), Inches(4.3), Inches(12.3), Inches(3), etl_api, font_size=9)

add_footer(slide, page)

# --- Slide: OLAP引擎 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 03：OLAP 分析引擎", "多维分析 · 即席查询 · 实时 OLAP")

olap_features = [
    ("多维 Cube", "支持创建多维数据立方体，\n预计算聚合提升查询性能"),
    ("即席查询", "SQL Lab 多标签查询编辑器，\n支持数据源级联和 CSV 导出"),
    ("多引擎", "ClickHouse / Doris / Trino\n多引擎切换，按需选择"),
    ("实时分析", "亿级数据查询响应 ≤ 5 秒，\n支持实时数据流分析"),
]

for i, (title, desc) in enumerate(olap_features):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(2.5), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), ACCENT)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(1.5),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

add_text_box(slide, Inches(0.5), Inches(4.2), Inches(12), Inches(0.5),
             "性能指标", 16, True, PRIMARY)
perf_data = [
    ["指标", "SBAI", "行业平均", "优势"],
    ["亿级数据查询", "≤ 5 秒", "5-10 秒", "快 50%+"],
    ["并发查询支持", "1000+", "200-500", "高 5 倍+"],
    ["OLAP 引擎数", "3 个", "1-2 个", "多引擎切换"],
]
add_table(slide, Inches(0.5), Inches(4.7), Inches(12.3), Inches(2.3), perf_data, font_size=10)

add_footer(slide, page)

# --- Slide: 可视化引擎 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 06：可视化引擎", "50+ 图表 · 拖拽设计 · 数据大屏 · GIS 地图")

viz_types = [
    ("基础图表", "折线图、柱状图、饼图、散点图、面积图、雷达图"),
    ("高级图表", "热力图、桑基图、漏斗图、箱线图、旭日图、树图"),
    ("统计图表", "直方图、密度图、 violin 图、QQ 图、控制图"),
    ("地理图表", "Leaflet GIS 地图、热力地图、轨迹图、行政地图"),
    ("大屏图表", "数据大屏、指挥中心、实时监控大屏"),
    ("交互能力", "钻取联动、数据筛选、动态参数、实时刷新"),
]

for i, (category, charts) in enumerate(viz_types):
    row = i // 3
    col = i % 3
    x = Inches(0.5 + col * 4.2)
    y = Inches(1.5 + row * 1.8)
    box = add_shape(slide, x, y, Inches(3.9), Inches(1.5), LIGHT)
    add_text_box(slide, x + Inches(0.2), y + Inches(0.1), Inches(3.5), Inches(0.4),
                 category, 13, True, PRIMARY)
    add_text_box(slide, x + Inches(0.2), y + Inches(0.5), Inches(3.5), Inches(0.9),
                 charts, 11, False, DARK)

add_footer(slide, page)

# --- Slide: 指标中心 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 07：指标中心", "统一指标定义 · 指标血缘 · 指标计算引擎")

metric_features = [
    ("统一指标定义", "集中管理所有业务指标，\n统一口径，消除歧义"),
    ("指标血缘", "可视化追踪指标来源，\n自动发现血缘关系"),
    ("计算引擎", "支持日/周/月聚合，\n自动生成指标值"),
    ("指标市场", "指标分类浏览，\n自助订阅和使用"),
]

for i, (title, desc) in enumerate(metric_features):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(2.5), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), PRIMARY)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(1.5),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

metric_api = [
    ["API 端点", "方法", "说明"],
    ["/metrics", "GET/POST", "列出/创建指标"],
    ["/metrics/{id}", "GET/PUT/DELETE", "获取/更新/删除指标"],
    ["/metrics/{id}/calculate", "POST", "计算指标值"],
    ["/metrics/{id}/values", "GET", "获取指标历史值"],
]
add_table(slide, Inches(0.5), Inches(4.3), Inches(12.3), Inches(2.5), metric_api, font_size=10)

add_footer(slide, page)

# --- Slide: 数据治理 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 08：数据治理", "元数据 · 数据质量 · 数据血缘 · 数据脱敏")

gov_modules = [
    ("元数据管理", "自动采集元数据，\n构建数据资产目录，\n支持全文搜索", PRIMARY),
    ("数据质量", "质量规则定义，\n自动执行检查，\n质量评分与告警", SECONDARY),
    ("数据血缘", "可视化血缘图，\n上下游追踪，\n影响分析", ACCENT),
    ("数据脱敏", "动态脱敏规则，\n按角色脱敏，\n等保三级合规", GREEN),
]

for i, (title, desc, color) in enumerate(gov_modules):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(3.0), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), color)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(2),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

add_text_box(slide, Inches(0.5), Inches(4.8), Inches(12), Inches(0.5),
             "数据治理 API：16 个端点（元数据 4 + 质量 9 + 脱敏 4 + 血缘 3）", 13, True, PRIMARY)

add_footer(slide, page)

# --- Slide: 数据安全 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 09：数据安全", "RBAC + ABAC · 等保三级 · 审计日志")

security_features = [
    ("认证授权", "JWT Token 认证\nRBAC + ABAC 权限\nSSO 单点登录", PRIMARY),
    ("数据脱敏", "动态脱敏规则\n按角色脱敏\n等保三级合规", SECONDARY),
    ("审计日志", "操作审计追踪\n登录日志\n数据访问日志", ACCENT),
    ("备份恢复", "自动备份策略\n增量备份\n一键恢复", GREEN),
]

for i, (title, desc, color) in enumerate(security_features):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(3.0), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), color)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(2),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

admin_data = [
    ["管理功能", "说明"],
    ["用户管理", "用户 CRUD、批量导入、角色分配"],
    ["角色管理", "角色 CRUD、权限配置"],
    ["系统配置", "分组配置管理"],
    ["审计日志", "操作日志查询、统计、导出"],
    ["集群管理", "集群节点状态监控"],
    ["SSO 配置", "单点登录集成"],
    ["计费管理", "租户用量统计"],
]
add_table(slide, Inches(0.5), Inches(4.8), Inches(12.3), Inches(2.5), admin_data, font_size=10)

add_footer(slide, page)

# --- Slide: 嵌入式BI ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "模块 10：嵌入式 BI", "iframe / SDK / 白标 · 无缝嵌入业务系统")

embed_features = [
    ("Token 认证", "安全的嵌入式 Token 生成\n与验证机制"),
    ("应用管理", "创建和管理嵌入式应用，\n配置访问权限"),
    ("iframe 嵌入", "通过 iframe 快速嵌入\n任意 Web 页面"),
    ("SDK 集成", "提供 JavaScript SDK，\n深度定制集成"),
]

for i, (title, desc) in enumerate(embed_features):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(2.2), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), PURPLE)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(1.2),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

embed_api = [
    ["API 端点", "方法", "说明"],
    ["/embed/token", "POST", "生成嵌入式 Token"],
    ["/embed/validate", "POST", "验证 Token"],
    ["/embed/apps", "GET/POST", "列出/创建应用"],
    ["/embed/apps/{id}", "PUT/DELETE", "更新/删除应用"],
]
add_table(slide, Inches(0.5), Inches(4.0), Inches(12.3), Inches(2.5), embed_api, font_size=10)

add_footer(slide, page)

# --- Slide: 其他模块 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "其他核心模块", "移动端 · 协作 · Excel · 多租户 · API · 监控")

other_modules = [
    ("移动端", "响应式设计\niOS/Android/小程序\n数据大屏全屏展示", PRIMARY),
    ("协作与分享", "WebSocket 实时推送\n钉钉/飞书/企微集成\n预警订阅通知", SECONDARY),
    ("Excel 融合", "Excel 导入/导出\n三向融合查询\n在线编辑", ACCENT),
    ("多租户管理", "租户隔离\n配额管理\n使用量统计", GREEN),
    ("开放 API", "120+ RESTful API\nWebhook 回调\nSDK 支持", PURPLE),
    ("运维监控", "系统健康检查\n集群节点状态\n审计日志统计", RED),
]

for i, (title, desc, color) in enumerate(other_modules):
    row = i // 3
    col = i % 3
    x = Inches(0.5 + col * 4.2)
    y = Inches(1.3 + row * 3.0)
    box = add_shape(slide, x, y, Inches(3.9), Inches(2.7), LIGHT)
    badge = add_shape(slide, x, y, Inches(3.9), Inches(0.6), color)
    add_text_box(slide, x, y + Inches(0.05), Inches(3.9), Inches(0.5),
                 title, 16, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), y + Inches(0.7), Inches(3.5), Inches(1.8),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

add_footer(slide, page)

# ============================================================
# PART 6: 5大AI Agent架构
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "06", "5 大 AI Agent 架构")
add_footer(slide, page)

# --- Slide: AI Agent总览 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "5 大 AI Agent 协同引擎", "全栈 AI 分析能力，行业最完整")

agents = [
    ("数据探索 Agent", "自动发现数据特征与关联", "统计分析 + 元数据挖掘", "Qlik Insight Advisor", PRIMARY),
    ("NL2SQL Agent", "自然语言转 SQL 查询", "LLM + Schema 感知 + Few-shot", "ThoughtSpot Sage", SECONDARY),
    ("可视化推荐 Agent", "智能推荐最佳图表类型", "规则引擎 + ML 模型", "Power BI Copilot", ACCENT),
    ("洞察分析 Agent", "自动发现数据洞察与异常", "异常检测 + 趋势分析", "Tableau Explain Data", GREEN),
    ("数据质量 Agent", "质量监控与智能修复", "规则引擎 + ML", "Qlik Data Quality", PURPLE),
]

for i, (name, ability, tech, benchmark, color) in enumerate(agents):
    row = i // 3
    col = i % 3
    x = Inches(0.5 + col * 4.2)
    y = Inches(1.5 + row * 2.8)
    box = add_shape(slide, x, y, Inches(3.9), Inches(2.5), LIGHT)
    badge = add_shape(slide, x, y, Inches(3.9), Inches(0.6), color)
    add_text_box(slide, x, y + Inches(0.05), Inches(3.9), Inches(0.5),
                 name, 15, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.2), y + Inches(0.7), Inches(3.5), Inches(0.4),
                 f"能力：{ability}", 11, False, DARK)
    add_text_box(slide, x + Inches(0.2), y + Inches(1.1), Inches(3.5), Inches(0.4),
                 f"技术：{tech}", 11, False, GRAY)
    add_text_box(slide, x + Inches(0.2), y + Inches(1.6), Inches(3.5), Inches(0.4),
                 f"对标：{benchmark}", 11, False, GRAY)

add_footer(slide, page)

# --- Slide: LLM Gateway ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "LLM Gateway：自研 AI 网关", "三种模式灵活切换，无需依赖外部 AI 服务")

llm_modes = [
    ("Mock 模式", "开发测试用\n模拟 AI 响应\n无需外部依赖", "开发环境", GREEN),
    ("API 模式", "接入通义千问 / GLM\nOpenAI / Claude 等\n云端大模型", "生产环境", PRIMARY),
    ("Ollama 模式", "私有化部署\n本地运行 LLM\n数据不出境", "信创环境", SECONDARY),
]

for i, (title, desc, env, color) in enumerate(llm_modes):
    x = Inches(0.5 + i * 4.2)
    box = add_shape(slide, x, Inches(1.5), Inches(3.9), Inches(3.0), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(3.9), Inches(0.6), color)
    add_text_box(slide, x, Inches(1.55), Inches(3.9), Inches(0.5),
                 title, 16, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(3.5), Inches(1.5),
                      desc.split("\n"), 13, DARK, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(4.0), Inches(3.9), Inches(0.4),
                 f"适用：{env}", 12, True, color, PP_ALIGN.CENTER)

nl2sql_data = [
    ["指标", "行业当前水平", "SBAI 目标", "对标产品"],
    ["NL2SQL 准确率", "85% - 92%", "≥ 95%", "ThoughtSpot Sage"],
    ["防幻觉机制", "有限", "RAG + 结果校验 + 人工确认", "-"],
    ["多轮对话", "基础", "高效 Session + 上下文压缩", "-"],
    ["持续优化", "有限", "RLHF + 人工标注反馈闭环", "-"],
    ["Schema 感知", "有限", "元数据注入，提升意图理解", "-"],
]
add_table(slide, Inches(0.5), Inches(4.8), Inches(12.3), Inches(2.5), nl2sql_data, font_size=10)

add_footer(slide, page)

# --- Slide: RAG 知识库 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "RAG 检索增强生成 + 知识库", "文档上传 · 向量索引 · 智能检索")

rag_features = [
    ("文档上传", "支持 PDF/Word/TXT/Markdown\n文档上传与解析"),
    ("向量索引", "Elasticsearch 向量存储\n自动分块与嵌入"),
    ("智能检索", "语义搜索 + 关键词混合\nTop-K 相关文档召回"),
    ("RAG 生成", "结合检索结果与 LLM\n生成准确回答"),
]

for i, (title, desc) in enumerate(rag_features):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(2.2), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), ACCENT)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(1.2),
                      desc.split("\n"), 12, DARK, PP_ALIGN.CENTER)

knowledge_api = [
    ["API 端点", "方法", "说明"],
    ["/knowledge/upload", "POST", "上传文档"],
    ["/knowledge/documents", "GET", "列出文档"],
    ["/knowledge/documents/{id}", "DELETE", "删除文档"],
    ["/knowledge/documents/{id}/reindex", "POST", "重建索引"],
    ["/knowledge/search", "GET", "知识库搜索"],
    ["/knowledge/settings", "GET/PUT", "获取/更新设置"],
]
add_table(slide, Inches(0.5), Inches(4.0), Inches(12.3), Inches(3), knowledge_api, font_size=10)

add_footer(slide, page)

# ============================================================
# PART 7: 竞品对比分析
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "07", "竞品对比分析")
add_footer(slide, page)

# --- Slide: 25大BI对比 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "25 大 BI 工具 vs SBAI 竞品对比矩阵")

comp_data = [
    ["维度", "Power BI", "Tableau", "Qlik", "FineBI", "SBAI"],
    ["数据源数", "150+", "80+", "80+", "50+", "100+"],
    ["图表类型", "50+", "50+", "40+", "50+", "50+"],
    ["AI Agent", "1个", "1个", "有限", "有限", "5大"],
    ["NL2SQL", "Copilot", "Agent", "Advisor", "FineChatBI", "Agent"],
    ["指标中心", "有限", "有限", "✅", "✅", "✅"],
    ["数据血缘", "✅", "✅", "✅", "✅", "✅"],
    ["嵌入式", "Premium", "✅", "✅", "✅", "✅"],
    ["移动端", "✅", "✅(顶尖)", "✅", "✅", "✅"],
    ["信创", "❌", "❌", "有限", "✅", "✅"],
    ["等保三级", "✅", "✅", "✅", "✅", "✅"],
    ["钉钉/飞书/企微", "Teams", "Slack", "❌", "✅", "✅"],
    ["Excel融合", "✅(原生)", "有限", "有限", "有限", "✅"],
]
add_table(slide, Inches(0.5), Inches(1.3), Inches(12.3), Inches(5.8), comp_data, font_size=9)

add_footer(slide, page)

# --- Slide: 差异化定位 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "差异化定位：SBAI 的护城河")

positioning = [
    ("国际厂商", "Tableau / Power BI", "可视化顶尖 / Copilot", "价格昂贵、信创不支持", "同等分析能力 + 中文语义 + 信创合规", PRIMARY),
    ("国内头部", "FineBI / 永洪 / 观远", "本土化好、信创支持", "AI 深度不足", "全栈 AI 内核形成代际差异", SECONDARY),
    ("开源工具", "Superset / DataEase", "免费、部署灵活", "无 ETL/AI、企业级缺失", "企业级 + AI 完整覆盖", ACCENT),
]

position_data = [["阵营", "代表产品", "优势", "短板", "SBAI 对策"]]
for row in positioning:
    position_data.append(list(row[:5]))

add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(2.5), position_data, font_size=10)

cost_data = [
    ["方案", "1000用户5年成本", "说明"],
    ["采购 Tableau + Power BI", "3,000 万元", "按用户授权"],
    ["采购 帆软 FineBI", "2,000 万元", "按用户/服务器"],
    ["自建 SBAI 平台", "2,500 万元", "含首年建设 + 4 年运维"],
]
add_table(slide, Inches(0.5), Inches(4.3), Inches(12.3), Inches(2.2), cost_data, font_size=11)

box = add_shape(slide, Inches(0.5), Inches(6.7), Inches(12.3), Inches(0.6), LIGHTGREEN)
add_text_box(slide, Inches(0.5), Inches(6.7), Inches(12.3), Inches(0.6),
             "结论：自建 SBAI 平台 3 年即可追平商业采购成本，5 年总成本全面低于采购方案，且拥有自主知识产权。",
             12, True, SECONDARY, PP_ALIGN.CENTER)

add_footer(slide, page)

# ============================================================
# PART 8: 商业模式与定价
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "08", "商业模式与定价")
add_footer(slide, page)

# --- Slide: 四线收入 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "四线收入，多元变现")

revenue = [
    ("许可证收入", "2,000万", "500客户×4万/年", "企业版年度订阅", PRIMARY),
    ("SaaS 收入", "1,500万", "2,000客户×7,500/年", "云端订阅服务", SECONDARY),
    ("定制开发", "800万", "大行业解决方案", "大客户定制化服务", ACCENT),
    ("技术服务", "500万", "培训+咨询+运维", "增值服务", GREEN),
]

for i, (name, amount, desc, detail, color) in enumerate(revenue):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(3.0), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), color)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 name, 16, True, WHITE, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.3), Inches(2.9), Inches(0.6),
                 amount, 28, True, DARK, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(3.0), Inches(2.9), Inches(0.4),
                 desc, 12, False, GRAY, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(3.5), Inches(2.9), Inches(0.4),
                 detail, 11, False, GRAY, PP_ALIGN.CENTER)

box = add_shape(slide, Inches(0.5), Inches(4.8), Inches(12.3), Inches(0.7), PRIMARY)
add_text_box(slide, Inches(0.5), Inches(4.8), Inches(12.3), Inches(0.7),
             "首年收入合计：4,800 万元", 24, True, WHITE, PP_ALIGN.CENTER)

pricing_data = [
    ["产品", "月费(USD)", "年费(CNY)", "SBAI 对标"],
    ["Power BI Pro", "$10/月", "¥864/年", "SBAI 基础版 ¥1,200/年"],
    ["Power BI Premium", "$20/月", "¥1,728/年", "SBAI 专业版 ¥3,600/年"],
    ["Tableau Creator", "$75/月", "¥6,480/年", "SBAI 企业版 ¥40,000/年"],
    ["Qlik Sense", "$30-70/月", "¥2,592-6,048/年", "SBAI 企业版 ¥40,000/年"],
]
add_table(slide, Inches(0.5), Inches(5.7), Inches(12.3), Inches(1.5), pricing_data, font_size=10)

add_footer(slide, page)

# ============================================================
# PART 9: 财务预测与投资回报
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "09", "财务预测与投资回报")
add_footer(slide, page)

# --- Slide: 投资构成 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "投资构成：2,500 万元总预算")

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
add_table(slide, Inches(0.5), Inches(1.5), Inches(6), Inches(4.5), inv_data, font_size=10)

roi = [
    ("投资回收期", "约 7 个月", PRIMARY),
    ("内部收益率 IRR", "约 85%", SECONDARY),
    ("3 年净现值 NPV", "约 6,500 万", ACCENT),
    ("首年投入产出比", "1 : 1.92", GREEN),
]

for i, (label, value, color) in enumerate(roi):
    y = Inches(1.5 + i * 1.35)
    box = add_shape(slide, Inches(7), y, Inches(5.8), Inches(1.15), LIGHT)
    badge = add_shape(slide, Inches(7), y, Inches(0.08), Inches(1.15), color)
    add_text_box(slide, Inches(7.3), y + Inches(0.1), Inches(5.2), Inches(0.4),
                 label, 14, False, GRAY)
    add_text_box(slide, Inches(7.3), y + Inches(0.5), Inches(5.2), Inches(0.5),
                 value, 26, True, color)

add_footer(slide, page)

# --- Slide: 与Top20厂商对标 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "与 Top 20 厂商财务对标")

bench_data = [
    ["指标", "SBAI", "Tableau", "Power BI", "FineBI"],
    ["首年收入", "4,800万", "~$7B", "~$5B", "~¥10亿"],
    ["客户数", "500+", "100万+", "500万+", "10万+"],
    ["ARPU", "¥9.6万/年", "$7,000/年", "$1,000/年", "¥1万/年"],
    ["毛利率", "70%+", "80%+", "85%+", "60%+"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(2.5), bench_data, font_size=11)

box = add_shape(slide, Inches(0.5), Inches(4.3), Inches(12.3), Inches(2.8), LIGHT)
add_text_box(slide, Inches(0.7), Inches(4.4), Inches(11.9), Inches(0.5),
             "财务预测关键假设", 18, True, PRIMARY)
assumptions = [
    "• 企业版年费 ¥40,000/年，首年目标 500 客户",
    "• SaaS 版年费 ¥7,500/年，首年目标 2,000 客户",
    "• 定制开发项目平均 ¥160,000/项目，首年 50 个项目",
    "• 技术服务按人天计费，首年 1,000 人天",
    "• 毛利率 70%+（软件为主，边际成本低）",
    "• 第二年收入增长 100%，第三年增长 80%",
]
add_multiline_box(slide, Inches(0.7), Inches(5.0), Inches(11.9), Inches(2),
                  assumptions, 12, DARK)

add_footer(slide, page)

# ============================================================
# PART 10: 实施计划与团队
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "10", "实施计划与团队")
add_footer(slide, page)

# --- Slide: 里程碑 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "里程碑计划：13 个月正式商用")

milestones = [
    ("M1", "2026-08", "项目启动", "团队组建、环境就绪", PRIMARY),
    ("M2", "2026-09", "需求冻结", "需求规格签署", SECONDARY),
    ("M3", "2026-10", "架构评审", "架构设计通过", ACCENT),
    ("M4", "2026-12", "Alpha 版", "核心引擎可用", GREEN),
    ("M5", "2027-03", "Beta 版", "5 个 Agent 上线", PURPLE),
    ("M6", "2027-06", "RC 版", "16 模块完整", RED),
    ("M7", "2027-07", "测试优化", "性能/安全测试", ORANGE),
    ("M8", "2027-09", "GA 发布", "正式商用", PRIMARY),
]

shape = add_shape(slide, Inches(1), Inches(3.7), Inches(11.3), Inches(0.08), LIGHT)

for i, (name, time, title, desc, color) in enumerate(milestones):
    x = Inches(0.5 + i * 1.55)
    circle = slide.shapes.add_shape(MSO_SHAPE.OVAL, x + Inches(0.55), Inches(3.5), Inches(0.5), Inches(0.5))
    circle.fill.solid()
    circle.fill.fore_color.rgb = color
    circle.line.fill.background()
    add_text_box(slide, x, Inches(2.0), Inches(1.6), Inches(0.4), name, 14, True, color, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.4), Inches(1.6), Inches(0.4), time, 11, False, GRAY, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.8), Inches(1.6), Inches(0.5), title, 12, True, DARK, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(4.2), Inches(1.6), Inches(0.8), desc, 10, False, GRAY, PP_ALIGN.CENTER)

phases = [
    ("核心平台\n08-12月", "数据连接+ETL\n+OLAP+可视化"),
    ("AI 能力\n01-03月", "5大Agent\n+NL2SQL"),
    ("功能完善\n04-06月", "嵌入式+移动端\n+协作"),
    ("测试发布\n07-09月", "性能测试\n+安全测试+GA"),
]
for i, (phase, content) in enumerate(phases):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(5.2), Inches(2.9), Inches(1.8), LIGHT)
    add_text_box(slide, x + Inches(0.2), Inches(5.3), Inches(2.5), Inches(0.6),
                 phase, 12, True, PRIMARY, PP_ALIGN.CENTER)
    add_text_box(slide, x + Inches(0.2), Inches(5.9), Inches(2.5), Inches(0.8),
                 content, 11, False, DARK, PP_ALIGN.CENTER)

add_footer(slide, page)

# --- Slide: 团队结构 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "核心团队：30 人全职 + 外部顾问")

team_data = [
    ["角色", "人数", "职责"],
    ["项目经理", "1", "全程管理"],
    ["技术总监", "1", "技术决策"],
    ["架构师", "2", "系统架构"],
    ["高级开发", "12", "核心开发"],
    ["AI 工程师", "3", "AI Agent"],
    ["数据工程师", "4", "ETL/OLAP"],
    ["前端开发", "8", "可视化"],
    ["测试工程师", "6", "质量保障"],
    ["运维工程师", "2", "部署运维"],
    ["UI 设计师", "2", "界面设计"],
    ["产品经理", "2", "需求管理"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(5), Inches(5.5), team_data, font_size=10)

external = [
    ("AI 模型 API", "通义千问 / GLM 等", "50 万/年"),
    ("云服务", "阿里云/华为云", "300 万/年"),
    ("技术顾问", "架构评审与指导", "50 万/年"),
]
ext_data = [["资源", "用途", "年预算"]] + external
add_table(slide, Inches(6), Inches(1.5), Inches(6.8), Inches(2), ext_data, font_size=10)

sprint_data = [
    ["指标", "数值", "说明"],
    ["Sprint 迭代", "12 个", "每 Sprint 45 天"],
    ["项目管理文档", "94 份", "全生命周期"],
    ["度量指标体系", "20+ 项", "CMMI5 标准"],
    ["核心团队", "30 人", "跨职能"],
    ["外部资源", "3 项", "AI/云/顾问"],
]
add_table(slide, Inches(6), Inches(3.8), Inches(6.8), Inches(3), sprint_data, font_size=10)

add_footer(slide, page)

# ============================================================
# PART 11: CMMI5 质量体系
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "11", "CMMI5 质量体系")
add_footer(slide, page)

# --- Slide: CMMI5概览 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "CMMI5 质量体系：工程化能力的证明")

cmmi_overview = [
    ("体系文档", "90 份", "规范完备"),
    ("过程域覆盖", "17 个", "L2-L5 全覆盖"),
    ("质量级别", "L2-L5", "已管理 → 优化"),
    ("评估就绪", "SCAMPI A", "Class A 评估就绪"),
]

for i, (label, value, desc) in enumerate(cmmi_overview):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(1.8), LIGHT)
    add_text_box(slide, x, Inches(1.6), Inches(2.9), Inches(0.5),
                 label, 14, False, GRAY, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.1), Inches(2.9), Inches(0.6),
                 value, 24, True, PRIMARY, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(2.7), Inches(2.9), Inches(0.4),
                 desc, 11, False, GRAY, PP_ALIGN.CENTER)

cmmi_value = [
    ("量化管理", "基于过程性能基线与度量模型\n进度、成本、质量全部可预测可控制"),
    ("缺陷预防", "因果分析机制驱动缺陷根因治理\n交付质量持续提升"),
    ("过程改进", "组织绩效管理与持续改进闭环\n让组织越跑越快"),
    ("风险可控", "制度化风险管理与决策分析\n重大风险可预判、可应对"),
]

for i, (title, desc) in enumerate(cmmi_value):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(3.6), Inches(2.9), Inches(3.2), LIGHT)
    badge = add_shape(slide, x, Inches(3.6), Inches(2.9), Inches(0.6), PURPLE)
    add_text_box(slide, x, Inches(3.65), Inches(2.9), Inches(0.5),
                 title, 14, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(4.4), Inches(2.5), Inches(2),
                      desc.split("\n"), 11, DARK, PP_ALIGN.CENTER)

add_footer(slide, page)

# --- Slide: CMMI5 过程域 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "CMMI5 过程域覆盖", "17 个过程域，L2-L5 全级别覆盖")

levels = [
    ("L2 已管理", "REQM 需求管理\nPP 项目计划\nPMC 项目监控\nSAM 供应商管理\nMA 度量分析\nPPQA 过程产品质量保证\nCM 配置管理", PRIMARY),
    ("L3 已定义", "RD 需求开发\nTS 技术方案\nPI 集成产品\nVER 验证\nVAL 确认\nOPD 组织过程定义\nOPF 组织过程聚焦\nOT 组织培训", SECONDARY),
    ("L4 量化管理", "OPP 组织过程性能\nQM 量化项目管理", ACCENT),
    ("L5 优化", "OPP 组织过程改进\nCAR 因果分析与解决", GREEN),
]

for i, (level, pas, color) in enumerate(levels):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(5.3), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(2.9), Inches(0.6), color)
    add_text_box(slide, x, Inches(1.55), Inches(2.9), Inches(0.5),
                 level, 16, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(2.5), Inches(4.2),
                      pas.split("\n"), 12, DARK)

add_footer(slide, page)

# ============================================================
# PART 12: 信创适配与合规
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "12", "信创适配与合规")
add_footer(slide, page)

# --- Slide: 信创适配矩阵 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "信创适配矩阵", "4 芯片 × 3 OS × 5 国产库 = 60 格适配覆盖")

xinchuang_data = [
    ["维度", "数量", "说明"],
    ["适配覆盖矩阵", "60 格", "4 芯片 × 3 OS × 5 国产库"],
    ["分层测试项", "51 项", "L1 底座 → L6 合规 六层"],
    ["信创测试用例", "33 条", "兼容 24 · 性能 1 · 安全 3 · 合规 5"],
    ["认证任务", "67 条", "生态互认 / 测评 / 名录 / 安全 4 路径"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(6), Inches(2.5), xinchuang_data, font_size=10)

chips = ["鲲鹏 (ARM)", "飞腾 (ARM)", "龙芯 (MIPS)", "海光 (x86)"]
oss = ["麒麟 OS", "统信 UOS", "欧拉 OS"]
dbs = ["达梦 DM8", "OceanBase", "openGauss", "TiDB", "TDengine"]

add_text_box(slide, Inches(7), Inches(1.5), Inches(6), Inches(0.5),
             "适配覆盖范围", 16, True, PRIMARY)

add_text_box(slide, Inches(7), Inches(2.1), Inches(2), Inches(0.4),
             "芯片架构", 13, True, SECONDARY)
add_multiline_box(slide, Inches(7), Inches(2.5), Inches(2), Inches(1.5),
                  [f"• {c}" for c in chips], 11, DARK)

add_text_box(slide, Inches(9), Inches(2.1), Inches(2), Inches(0.4),
             "操作系统", 13, True, SECONDARY)
add_multiline_box(slide, Inches(9), Inches(2.5), Inches(2), Inches(1.5),
                  [f"• {o}" for o in oss], 11, DARK)

add_text_box(slide, Inches(11), Inches(2.1), Inches(2), Inches(0.4),
             "国产数据库", 13, True, SECONDARY)
add_multiline_box(slide, Inches(11), Inches(2.5), Inches(2), Inches(1.5),
                  [f"• {d}" for d in dbs], 11, DARK)

layers_test = [
    ("L1 底座层", "芯片 + OS 基础兼容"),
    ("L2 运行层", "JVM + 依赖库兼容"),
    ("L3 功能层", "核心功能验证"),
    ("L4 性能层", "性能基准对比"),
    ("L5 安全层", "安全漏洞扫描"),
    ("L6 合规层", "等保三级合规"),
]
for i, (layer, desc) in enumerate(layers_test):
    y = Inches(4.0 + i * 0.55)
    add_text_box(slide, Inches(0.5), y, Inches(2), Inches(0.45),
                 layer, 12, True, PRIMARY)
    add_text_box(slide, Inches(2.8), y, Inches(10), Inches(0.45),
                 desc, 12, False, DARK)

add_footer(slide, page)

# --- Slide: Docker 部署 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "Docker 一键部署", "sbai-ai-startup + sbai-vue-startup + sbai-formdata")

docker_services = [
    ("sbai-ai-startup", "Spring Boot JAR", "8080", "REST API + WebSocket"),
    ("sbai-frontend", "Nginx + Vue 3", "80", "静态资源 + 反向代理"),
    ("sbai-formdata", "Form Service", "8083", "表单数据服务"),
    ("MySQL 8.0", "Primary DB", "3306", "主数据库"),
    ("Redis", "Cache", "6379", "缓存 + 会话"),
    ("Elasticsearch", "Search", "9200", "全文搜索 + 向量"),
]

docker_data = [["服务", "技术", "端口", "说明"]] + docker_services
add_table(slide, Inches(0.5), Inches(1.5), Inches(7), Inches(4), docker_data, font_size=10)

deploy_items = [
    "✓  Docker Compose 一键启动",
    "✓  Nginx 反向代理 + SSL",
    "✓  环境变量配置管理",
    "✓  健康检查 + 自动重启",
    "✓  日志收集 + 监控告警",
    "✓  K8s 部署清单就绪",
    "✓  HPA 自动扩缩容",
    "✓  资源配额管理",
]
for i, item in enumerate(deploy_items):
    y = Inches(1.5 + i * 0.6)
    add_text_box(slide, Inches(8), y, Inches(5), Inches(0.5),
                 item, 13, False, DARK)

add_footer(slide, page)

# ============================================================
# PART 13: API 与集成能力
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "13", "API 与集成能力")
add_footer(slide, page)

# --- Slide: REST API 总览 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "120+ RESTful API 端点", "覆盖全部业务模块，支持二次开发")

api_groups = [
    ["模块", "端点数", "主要功能"],
    ["认证授权", "4", "登录/注册/刷新/登出"],
    ["用户管理", "10", "用户/角色/权限 CRUD"],
    ["AI 智能", "14", "会话/NL2SQL/RAG/Copilot"],
    ["数据源", "11", "连接器 CRUD/测试/查询"],
    ["仪表盘", "7", "仪表盘 CRUD/发布/克隆"],
    ["图表", "7", "图表 CRUD/数据查询"],
    ["指标", "7", "指标 CRUD/计算/历史"],
    ["报告", "7", "报告 CRUD/生成/导出"],
    ["数据治理", "16", "元数据/质量/脱敏/血缘"],
    ["ETL", "7", "流水线 CRUD/执行/历史"],
    ["OLAP", "4", "Cube CRUD/查询"],
    ["知识库", "7", "文档上传/搜索/设置"],
    ["Excel", "5", "导入/导出/融合"],
    ["数据录入", "6", "表单 CRUD/记录"],
    ["通知", "5", "通知列表/已读/删除"],
    ["系统", "10+", "租户/配置/监控/审计"],
    ["嵌入式", "6", "Token/应用管理"],
    ["数据地图", "6", "概览/流向 CRUD"],
    ["合计", "120+", "全覆盖"],
]
add_table(slide, Inches(0.5), Inches(1.3), Inches(12.3), Inches(5.8), api_groups, font_size=9)

add_footer(slide, page)

# --- Slide: 第三方集成 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "第三方集成能力", "钉钉 / 飞书 / 企微 原生集成")

integrations = [
    ("钉钉", "Webhook 推送\n消息通知\n单点登录", PRIMARY),
    ("飞书", "Webhook 推送\n消息通知\n单点登录", SECONDARY),
    ("企业微信", "Webhook 推送\n消息通知\n单点登录", ACCENT),
]

for i, (name, desc, color) in enumerate(integrations):
    x = Inches(0.5 + i * 4.2)
    box = add_shape(slide, x, Inches(1.5), Inches(3.9), Inches(2.5), LIGHT)
    badge = add_shape(slide, x, Inches(1.5), Inches(3.9), Inches(0.6), color)
    add_text_box(slide, x, Inches(1.55), Inches(3.9), Inches(0.5),
                 name, 18, True, WHITE, PP_ALIGN.CENTER)
    add_multiline_box(slide, x + Inches(0.2), Inches(2.3), Inches(3.5), Inches(1.5),
                      desc.split("\n"), 14, DARK, PP_ALIGN.CENTER)

embed_flow = [
    ("1. 创建嵌入式应用", "在 SBAI 管理后台创建应用"),
    ("2. 生成 Token", "调用 /embed/token 生成安全 Token"),
    ("3. 嵌入页面", "在业务系统中 iframe 或 SDK 嵌入"),
    ("4. 验证访问", "Token 验证 + 权限控制"),
]
for i, (step, desc) in enumerate(embed_flow):
    y = Inches(4.5 + i * 0.7)
    add_text_box(slide, Inches(0.5), y, Inches(4), Inches(0.5),
                 step, 13, True, PRIMARY)
    add_text_box(slide, Inches(5), y, Inches(8), Inches(0.5),
                 desc, 13, False, DARK)

add_footer(slide, page)

# ============================================================
# PART 14: 风险管控与融资
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_section_header(slide, "14", "风险管控与融资")
add_footer(slide, page)

# --- Slide: 风险管控 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "风险识别与应对")

risk_data = [
    ["风险", "级别", "应对措施"],
    ["AI 模型准确率不达标", "高", "多模型对比测试 + 持续优化 + 人工确认机制"],
    ["信创环境兼容性问题", "高", "提前适配测试 + 建立信创测试环境"],
    ["核心人才流失", "中", "知识共享 + 文档完善 + AB角机制"],
    ["需求变更频繁", "中", "需求冻结机制 + 变更评审流程"],
    ["竞品功能更新快", "中", "MVP快速交付 + 功能优先级矩阵"],
    ["数据安全风险", "高", "等保三级 + 数据脱敏 + 审计日志"],
    ["开源社区维护", "低", "Apache 2.0 协议 + 社区运营"],
]
add_table(slide, Inches(0.5), Inches(1.5), Inches(12.3), Inches(4), risk_data, font_size=11)

add_footer(slide, page)

# --- Slide: 融资计划 ---
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_page_title(slide, "融资计划", "Pre-A 轮，估值 2 亿元")

fund_data = [
    ("融资轮次", "Pre-A 轮"),
    ("融资金额", "2,000 万元"),
    ("出让股权", "10%"),
    ("估值", "2 亿元"),
]
for i, (label, value) in enumerate(fund_data):
    y = Inches(1.5 + i * 0.6)
    add_text_box(slide, Inches(0.7), y, Inches(2.5), Inches(0.5),
                 label, 14, False, GRAY)
    add_text_box(slide, Inches(3.2), y, Inches(3), Inches(0.5),
                 value, 18, True, DARK)

usage = [
    ("产品研发", "60%", "AI Agent 与核心引擎迭代"),
    ("市场与销售", "20%", "行业标杆客户拓展"),
    ("人才引进", "15%", "AI + BI 核心团队扩充"),
    ("运营储备", "5%", "持续服务与生态建设"),
]
for i, (name, pct, desc) in enumerate(usage):
    y = Inches(1.5 + i * 0.6)
    add_text_box(slide, Inches(7), y, Inches(2.5), Inches(0.5),
                 f"{name} ({pct})", 14, True, DARK)
    add_text_box(slide, Inches(9.8), y, Inches(3), Inches(0.5),
                 desc, 12, False, GRAY)

roi_items = [
    ("首年收入目标", "4,800 万元"),
    ("3 年 NPV", "约 6,500 万元"),
    ("IRR", "约 85%"),
    ("5 年总成本", "低于所有商业采购方案"),
]
for i, (label, value) in enumerate(roi_items):
    x = Inches(0.5 + i * 3.2)
    box = add_shape(slide, x, Inches(4.5), Inches(2.9), Inches(2.5), PRIMARY)
    add_text_box(slide, x, Inches(4.6), Inches(2.9), Inches(0.4),
                 label, 13, False, LIGHTBLUE, PP_ALIGN.CENTER)
    add_text_box(slide, x, Inches(5.2), Inches(2.9), Inches(0.6),
                 value, 20, True, WHITE, PP_ALIGN.CENTER)

add_footer(slide, page)

# ============================================================
# SLIDE: THANK YOU
# ============================================================
page += 1
slide = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(slide, PRIMARY)
add_rect(slide, Inches(0), Inches(0), Inches(2.5), Inches(7.5), SECONDARY)

add_text_box(slide, Inches(1), Inches(1.5), Inches(11), Inches(1.5),
             "Thank You", 60, True, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(3.5), Inches(11), Inches(1),
             "SBAI 超级商业智能平台", 36, False, LIGHTBLUE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(4.8), Inches(11), Inches(0.8),
             "连接一切数据 · 洞察一切业务", 28, True, WHITE, PP_ALIGN.CENTER)
add_text_box(slide, Inches(1), Inches(6), Inches(11), Inches(0.5),
             "AI Agent 驱动的下一代企业级 BI 平台  |  Apache 2.0 开源  |  信创原生  |  中文原生",
             14, False, LIGHTBLUE, PP_ALIGN.CENTER)

# ============================================================
# UPDATE FOOTERS
# ============================================================
# Save
output_path = "/Users/caosunliu/Documents/Super Business Artificial Intelligence/SBAI整体解决方案_50页.pptx"
prs.save(output_path)
print(f"PPT saved to: {output_path}")
print(f"Total slides: {len(prs.slides)}")
