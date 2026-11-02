# SBAI 商业计划书 PPT V2 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 用 python-pptx 生成深色霓虹科技风的 32 页《Super Business Artificial Intelligence商业计划书_V2.pptx》，内容覆盖视觉重设计、近期进展（信创/数据源/Form Management）、数字修正与占位符。

**Architecture:** 单一脚本 `scripts/gen_business_plan.py`，内含一组绘图辅助函数（背景/页眉/页脚/面板/渐变条/统计卡/表格/文本）+ 32 个 `build_slide_XX()` 函数 + `BUILDERS` 顺序列表。`main()` 依序调用并保存。任务按幻灯片区段逐块追加函数并注册到 `BUILDERS`，每块结束用 python-pptx 回读断言页数与关键文案。

**Tech Stack:** Python 3.14、python-pptx 1.0.2、lxml；无第三方 PPT 库依赖；微软雅黑字体（latin + ea 双 typeface）。

## Global Constraints

- **无 git 仓库**：所有 "commit" 步骤一律替换为快照步骤（`cp` 到 `.superpowers/sdd/sbai-ppt-v2/taskN/`），供评审对比。
- 输出固定为仓库根目录 `Super Business Artificial Intelligence商业计划书_V2.pptx`；**不得修改** 原 `Super Business Artificial Intelligence商业计划书.pptx`。
- 脚本固定为 `scripts/gen_business_plan.py`；仅用 python-pptx 1.0.2（Python 3.14 自带，无需安装）。
- 调色板常量（必须）：BG `0A0E1A`、PANEL `121828`、PANEL2 `0F1626`、CYAN `00E5FF`、VIOLET `7C3AED`、MAGENTA `FF2E9A`、WHITE `F1F5F9`、GRAY `94A3B8`、GRAY2 `C9D3E8`、BORDER `1E2A4A`、HEADER_FILL `182036`；字体 `微软雅黑`。
- 幻灯片尺寸 16:9 = 13.333 × 7.5 英寸；每页先 `add_bg` 再叠加其它元素（保证背景在最底层）。
- **数字修正（spec §5，必须落地）**：亿级查询 `≤5秒`（原 <3秒）；市场份额 `≥8%`；CMMI5 体系文档 `90份`（原 88）；管理文档 `94份`（原 93）；过程域 `17个`（原 18）；团队 `30人全职`（不出现 "50+ 跨职能"）；竞品数据源数不变。
- 里程碑口径：里程碑页按 13 个月（2026.08→2027.09 GA，8 里程碑）；人力/成本页保留 `30人 × 18个月`。两口径不混用。
- 占位符：融资 `Pre-A 轮 / 2,000 万元 / 10%`；结尾页联系人 `[姓名]/[电话]/[邮箱]/[官网 www.sbai.com]`。
- 进展页叙事标注 `PPT 定稿后 4 天内交付并验证`；**不宣传** 网格仪表盘编辑器（已回退）。
- 页数固定 32，页码与章节连续。

---

### Task 1: 脚本骨架 + 绘图辅助函数 + 封面（Slide 1）

**Files:**
- Create: `scripts/gen_business_plan.py`
- Create: `Super Business Artificial Intelligence商业计划书_V2.pptx`（脚本运行产物）

**Interfaces:**
- Produces: 脚本模块级常量（FONT/BG/PANEL/PANEL2/CYAN/VIOLET/MAGENTA/WHITE/GRAY/GRAY2/BORDER/HEADER_FILL/SLIDE_W/SLIDE_H/OUT）、辅助函数 `set_font(run,size,bold,color,name)`、`_set_run_gradient(run,c1,c2)`、`add_bg(slide,color)`、`add_text(slide,x,y,w,h,paras,align,anchor,wrap)`、`add_panel(slide,x,y,w,h,fill,border,radius,line_w)`、`add_gradient_bar(slide,x,y,w,h,c1,c2,angle)`、`add_stat_card(slide,x,y,w,h,value,label,vgrad)`、`add_header(slide,chapter,title)`、`add_footer(slide,chapter_name,page_no)`、`add_table(slide,x,y,w,h,data,col_w,font_size)`；`BUILDERS` 列表与 `main()`。后续任务追加 `build_slide_XX()` 并注册到 `BUILDERS`，均可直接调用上述辅助函数。

- [ ] **Step 1: 创建脚本，写入完整骨架 + 辅助函数 + 封面**

```python
#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Generate SBAI business plan PPT V2 (neon tech style, 32 slides)."""
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.oxml.ns import qn
from lxml import etree

OUT = 'Super Business Artificial Intelligence商业计划书_V2.pptx'
FONT = '微软雅黑'
BG = '0A0E1A'; PANEL = '121828'; PANEL2 = '0F1626'
CYAN = '00E5FF'; VIOLET = '7C3AED'; MAGENTA = 'FF2E9A'
WHITE = 'F1F5F9'; GRAY = '94A3B8'; GRAY2 = 'C9D3E8'
BORDER = '1E2A4A'; HEADER_FILL = '182036'
SLIDE_W = Inches(13.333); SLIDE_H = Inches(7.5)


def set_font(run, size=14, bold=False, color=WHITE, name=FONT):
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.color.rgb = RGBColor.from_string(color)
    run.font.name = name
    rPr = run.font._rPr
    latin = rPr.find(qn('a:latin'))
    ea = rPr.find(qn('a:ea'))
    if ea is None:
        ea = rPr.makeelement(qn('a:ea'), {'typeface': name})
        if latin is not None:
            latin.addnext(ea)
        else:
            rPr.append(ea)


def _set_run_gradient(run, c1, c2):
    rPr = run.font._rPr
    fill = rPr.find(qn('a:solidFill'))
    if fill is not None:
        rPr.remove(fill)
    grad = rPr.makeelement(qn('a:gradFill'), {})
    gsLst = etree.SubElement(grad, qn('a:gsLst'))
    for pos, hexc in ((0, c1), (100000, c2)):
        gs = etree.SubElement(gsLst, qn('a:gs'), {'pos': str(pos)})
        etree.SubElement(gs, qn('a:srgbClr'), {'val': hexc})
    etree.SubElement(grad, qn('a:lin'), {'ang': '5400000', 'scaled': '1'})
    rPr.insert(0, grad)


def add_bg(slide, color=BG):
    sh = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, 0, 0, SLIDE_W, SLIDE_H)
    sh.fill.solid(); sh.fill.fore_color.rgb = RGBColor.from_string(color)
    sh.line.fill.background(); sh.shadow.inherit = False
    return sh


def add_text(slide, x, y, w, h, paras, align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, wrap=True):
    tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = wrap
    tf.vertical_anchor = anchor
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    first = True
    for para in paras:
        p = tf.paragraphs[0] if first else tf.add_paragraph()
        first = False
        p.alignment = para.get('align', align)
        p.space_after = Pt(para.get('space_after', 0))
        p.line_spacing = para.get('line', 1.0)
        runs = para['runs'] if 'runs' in para else [para]
        for rs in runs:
            r = p.add_run()
            r.text = rs['text']
            set_font(r, rs.get('size', 14), rs.get('bold', False), rs.get('color', WHITE))
            if rs.get('grad'):
                _set_run_gradient(r, rs['grad'][0], rs['grad'][1])
    return tb


def add_panel(slide, x, y, w, h, fill=PANEL, border=BORDER, radius=0.06, line_w=0.75):
    sh = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(x), Inches(y), Inches(w), Inches(h))
    try:
        sh.adjustments[0] = radius
    except Exception:
        pass
    sh.fill.solid(); sh.fill.fore_color.rgb = RGBColor.from_string(fill)
    sh.line.color.rgb = RGBColor.from_string(border); sh.line.width = Pt(line_w)
    sh.shadow.inherit = False
    return sh


def add_gradient_bar(slide, x, y, w, h, c1=CYAN, c2=MAGENTA, angle=90):
    sh = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, Inches(x), Inches(y), Inches(w), Inches(h))
    sh.fill.gradient()
    stops = sh.fill.gradient_stops
    stops[0].color.rgb = RGBColor.from_string(c1)
    stops[1].color.rgb = RGBColor.from_string(c2)
    try:
        sh.fill.gradient_angle = angle
    except Exception:
        pass
    sh.line.fill.background(); sh.shadow.inherit = False
    return sh


def add_stat_card(slide, x, y, w, h, value, label, vgrad=('00E5FF', 'FF2E9A')):
    add_panel(slide, x, y, w, h)
    add_text(slide, x, y + 0.18, w, 0.55,
             [{'text': value, 'size': 26, 'bold': True, 'grad': vgrad, 'align': PP_ALIGN.CENTER}])
    add_text(slide, x, y + 0.78, w, 0.4,
             [{'text': label, 'size': 12, 'color': GRAY, 'align': PP_ALIGN.CENTER}], wrap=True)


def add_header(slide, chapter, title):
    add_text(slide, 0.5, 0.30, 9.0, 0.35, [{'text': chapter, 'size': 13, 'bold': True, 'color': CYAN}])
    add_text(slide, 0.5, 0.60, 12.0, 0.7, [{'text': title, 'size': 28, 'bold': True}])
    add_gradient_bar(slide, 0.5, 1.30, 2.2, 0.045)


def add_footer(slide, chapter_name, page_no):
    add_text(slide, 0.5, 7.06, 8.0, 0.3, [{'text': chapter_name, 'size': 10, 'color': GRAY}])
    add_text(slide, 12.3, 7.06, 0.6, 0.3,
             [{'text': str(page_no), 'size': 11, 'color': GRAY, 'align': PP_ALIGN.RIGHT}])


def add_table(slide, x, y, w, h, data, col_w=None, font_size=10):
    rows = len(data); cols = len(data[0])
    shape = slide.shapes.add_table(rows, cols, Inches(x), Inches(y), Inches(w), Inches(h))
    table = shape.table
    if col_w:
        for i, cw in enumerate(col_w):
            table.columns[i].width = Inches(cw)
    for r in range(rows):
        for c in range(cols):
            cell = table.cell(r, c)
            cell.text = str(data[r][c])
            cell.fill.solid()
            cell.fill.fore_color.rgb = RGBColor.from_string(
                HEADER_FILL if r == 0 else (PANEL if r % 2 else PANEL2))
            cell.margin_left = cell.margin_right = Inches(0.05)
            cell.margin_top = cell.margin_bottom = Inches(0.03)
            cell.vertical_anchor = MSO_ANCHOR.MIDDLE
            for p in cell.text_frame.paragraphs:
                p.alignment = PP_ALIGN.CENTER
                for run in p.runs:
                    set_font(run, font_size, r == 0, WHITE if r == 0 else GRAY2)
    return table


def build_slide_01_cover(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_text(slide, 0.7, 0.75, 5.0, 1.0, [
        {'runs': [{'text': 'SBAI ', 'size': 34, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')},
                  {'text': 'Super Business Artificial Intelligence', 'size': 16, 'color': GRAY}]}])
    add_gradient_bar(slide, 0.7, 1.75, 2.6, 0.05)
    add_text(slide, 0.7, 2.35, 11.0, 1.4, [
        {'text': 'SBAI 超级商业智能平台', 'size': 48, 'bold': True, 'line': 1.1},
        {'text': 'AI Agent 驱动的下一代企业级 BI 平台', 'size': 24, 'color': CYAN, 'line': 1.2}])
    add_text(slide, 0.7, 4.35, 6.0, 0.6, [
        {'text': '融资商业计划书', 'size': 20, 'color': GRAY2}])
    stats = [('100+', '数据源'), ('5 ×', 'AI Agent'), ('16 大', '功能模块'), ('CMMI5', '质量体系')]
    x = 0.7
    for val, lab in stats:
        add_stat_card(slide, x, 5.35, 2.6, 1.15, val, lab)
        x += 2.9
    add_text(slide, 0.7, 6.85, 10.0, 0.35,
             [{'text': 'SBAI 项目组    ·    2026 年 8 月', 'size': 13, 'color': GRAY}])


BUILDERS = [build_slide_01_cover]


def main():
    prs = Presentation()
    prs.slide_width = SLIDE_W
    prs.slide_height = SLIDE_H
    for builder in BUILDERS:
        builder(prs)
    prs.save(OUT)
    print('Saved %d slides -> %s' % (len(BUILDERS), OUT))


if __name__ == '__main__':
    main()
```

- [ ] **Step 2: 运行脚本**

Run: `cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 scripts/gen_business_plan.py`
Expected: `Saved 1 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 3: 回读验证封面**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 1
texts = [sh.text_frame.text for sh in p.slides[0].shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['SBAI 超级商业智能平台', 'AI Agent 驱动的下一代企业级 BI 平台',
           '融资商业计划书', '100+', 'CMMI5', '2026 年 8 月']:
    assert kw in blob, kw
print('VERIFY OK: cover slide, %d shapes' % len(p.slides[0].shapes))
PY
```
Expected: `VERIFY OK: cover slide, ... shapes`

- [ ] **Step 4: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task1 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task1/`

---

### Task 2: 价值主张 + 三大痛点（Slides 2–5）

**Files:**
- Modify: `scripts/gen_business_plan.py`（追加 `build_slide_02_value_prop`、`build_slide_03_pain_fragmentation`、`build_slide_04_pain_ai_weak`、`build_slide_05_pain_monopoly`，并在 `BUILDERS` 注册）
- Modify: `Super Business Artificial Intelligence商业计划书_V2.pptx`（重新生成）

**Interfaces:**
- Consumes: Task 1 全部辅助函数。
- Produces: `BUILDERS` 含 5 个函数；后续任务在 `BUILDERS` 后继续追加。

- [ ] **Step 1: 追加四个幻灯片函数（插到 `BUILDERS = [...]` 之前）**

```python
def _pain_slide(prs, no, chapter, title, subtitle, items, keys, footer):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, chapter, title)
    add_text(slide, 0.5, 1.62, 12.3, 0.5,
             [{'text': subtitle, 'size': 18, 'color': CYAN}])
    y = 2.2
    for head, body in items:
        add_panel(slide, 0.5, y, 8.2, 1.0)
        add_text(slide, 0.8, y + 0.12, 7.6, 0.34, [{'text': head, 'size': 17, 'bold': True}])
        add_text(slide, 0.8, y + 0.52, 7.6, 0.42,
                 [{'text': body, 'size': 13, 'color': GRAY2, 'line': 1.15}], wrap=True)
        y += 1.1
    kx, ky = 9.0, 2.2
    for val, lab in keys:
        add_stat_card(slide, kx, ky, 3.7, 1.15, val, lab)
        ky += 1.42
    add_text(slide, 0.5, 6.66, 12.3, 0.32,
             [{'text': footer, 'size': 14, 'bold': True, 'grad': ('00E5FF', '7C3AED')}])
    add_footer(slide, '02 行业痛点', no)
    return slide


def build_slide_02_value_prop(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '01 价值主张', '一句话价值主张')
    add_text(slide, 0.5, 1.75, 12.3, 1.5, [
        {'runs': [{'text': '整合 10 款主流 BI 工具核心优势，以 ', 'size': 24, 'color': WHITE},
                  {'text': 'AI Agent 驱动', 'size': 24, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')},
                  {'text': '，打造“', 'size': 24, 'color': WHITE},
                  {'text': '连接一切数据、洞察一切业务', 'size': 24, 'bold': True, 'grad': ('7C3AED', '00E5FF')},
                  {'text': '”的全能型企业级 BI 平台。', 'size': 24, 'color': WHITE}],
                  'line': 1.25}])
    stats = [('100+', '数据源接入能力'), ('5 个', '专业 AI Agent'),
             ('16 个', '核心功能模块'), ('CMMI5', '国际质量体系')]
    x = 0.5
    for val, lab in stats:
        add_stat_card(slide, x, 3.35, 2.9, 1.25, val, lab)
        x += 3.1
    goals = [
        ('目标', '三年内进入国内 BI 市场 Top 5，市场份额 ≥ 8%，累计企业客户 500+'),
        ('技术', 'NL2SQL 准确率 ≥ 95%，亿级数据查询响应 ≤ 5 秒，系统可用性 ≥ 99.9%'),
        ('商业', '首年收入目标 4,800 万元，投资回收期约 7 个月，内部收益率约 85%'),
        ('合规', '通过等保三级认证，全面支持信创国产化环境'),
    ]
    y = 4.95
    for k, v in goals:
        add_text(slide, 0.7, y, 1.1, 0.4, [{'text': '▪ ' + k + '：', 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, 1.85, y, 10.8, 0.4, [{'text': v, 'size': 14, 'color': GRAY2}])
        y += 0.5
    add_footer(slide, '01 价值主张', 2)
    return slide


def build_slide_03_pain_fragmentation(prs):
    _pain_slide(
        prs, 3, '02 行业痛点', '工具碎片化：企业深陷数据孤岛',
        '多工具并存、数据割裂、决策滞后',
        [('工具碎片化', '企业平均使用 3-5 个数据分析工具，系统割裂、重复建设'),
         ('数据孤岛严重', '各系统数据无法打通，无法支撑全局经营决策'),
         ('分析效率低下', '业务人员依赖 IT 出报表，平均等待 3-7 天'),
         ('成本高企', '多工具采购与维护成本持续攀升，浪费严重')],
        [('3-5 个', '企业平均使用的分析工具'),
         ('3-7 天', '传统报表制作周期'),
         ('数据孤岛', '企业普遍现状')],
        '数据孤岛是 90% 企业的普遍现状——这正是 SBAI 的切入点。')


def build_slide_04_pain_ai_weak(prs):
    _pain_slide(
        prs, 4, '02 行业痛点', 'AI 能力薄弱：现有 BI 缺乏智能内核',
        'AI 停留在辅助层面，无法主动洞察',
        [('AI 停留在辅助层', '现有 BI 的 AI 仅是辅助功能，缺乏主动分析能力'),
         ('无法主动洞察', '不能自动发现数据异常、趋势与潜在机会'),
         ('中文支持不足', '国际工具中文 NLP 能力有限，国内工具 AI 深度不足'),
         ('分析门槛高', '业务人员依赖专业分析师，无法自助完成分析')],
        [('辅助级', '现有 BI 的 AI 能力深度'),
         ('无', '现有 BI 的主动洞察能力'),
         ('有限', '国际工具中文 NLP 支持')],
        'AI 停留在辅助层、无法主动洞察——SBAI 把 AI 作为产品内核。')


def build_slide_05_pain_monopoly(prs):
    _pain_slide(
        prs, 5, '02 行业痛点', '国际垄断与信创缺口：进口替代窗口开启',
        '高端市场被国际厂商占据，存在安全与成本双重压力',
        [('国际厂商垄断', 'Tableau / Power BI / Qlik 占据高端市场'),
         ('数据安全隐患', '境外产品存在数据出境与供应链安全风险'),
         ('成本高昂', '高端 BI 按用户授权，千人规模 5 年成本超 3,000 万元'),
         ('信创缺口', '缺乏全面支持信创环境的国产 BI 平台')],
        [('3,000 万+', '国际方案 5 年采购成本'),
         ('高端市场', '被国际厂商占据'),
         ('信创缺口', '国产替代需求爆发')],
        '国际垄断 + 信创缺口叠加——进口替代的黄金窗口已经打开。')
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 把 `BUILDERS = [build_slide_01_cover]` 替换为：

```python
BUILDERS = [build_slide_01_cover, build_slide_02_value_prop,
            build_slide_03_pain_fragmentation, build_slide_04_pain_ai_weak,
            build_slide_05_pain_monopoly]
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 5 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 5
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['一句话价值主张', '亿级数据查询响应 ≤ 5 秒', '市场份额 ≥ 8%',
           '工具碎片化：企业深陷数据孤岛', 'AI 能力薄弱：现有 BI 缺乏智能内核',
           '国际垄断与信创缺口：进口替代窗口开启']:
    assert kw in blob, kw
print('VERIFY OK: 5 slides, 数据修正(≤5秒/≥8%)在位')
PY
```
Expected: `VERIFY OK: 5 slides, 数据修正(≤5秒/≥8%)在位`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task2 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task2/`

---

### Task 3: 解决方案 + 用户场景 + 市场（Slides 6–9）

**Files:**
- Modify: `scripts/gen_business_plan.py`（追加 4 个构建函数）
- Modify: `Super Business Artificial Intelligence商业计划书_V2.pptx`

**Interfaces:**
- Consumes: Task 1 辅助函数。

- [ ] **Step 1: 追加四个幻灯片函数**

```python
def build_slide_06_solution(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '03 解决方案', '解决方案总览：一站式数据智能分析平台')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '数据接入 → 处理 → 智能分析 → 可视化决策 全链路闭环', 'size': 18, 'color': CYAN}])
    layers = [
        ('数据接入层', '100+ 数据源统一接入：MySQL / Oracle / ClickHouse / Kafka / API / Excel …', '00E5FF'),
        ('ETL 数据处理层', '可视化 ETL · 批流一体 · 数据质量与脱敏 · 增量同步 CDC', '7C3AED'),
        ('智能分析层', 'OLAP 多维分析 · AI Agent ×5 · NL2SQL 自然语言查询', 'FF2E9A'),
        ('可视化与决策层', '50+ 图表 · 仪表盘 · 数据大屏 · 移动端 · 嵌入式 BI', '00E5FF'),
    ]
    y = 2.35
    for name, desc, c1 in layers:
        add_panel(slide, 0.5, y, 12.3, 0.72)
        add_gradient_bar(slide, 0.5, y, 0.09, 0.72, c1, 'FF2E9A')
        add_text(slide, 0.85, y + 0.12, 3.4, 0.4, [{'text': name, 'size': 17, 'bold': True}])
        add_text(slide, 4.35, y + 0.16, 8.3, 0.5,
                 [{'text': desc, 'size': 14, 'color': GRAY2, 'line': 1.15}], wrap=True)
        y += 0.84
    points = [
        ('一站式', '告别多工具拼接，一套平台完成全部数据分析工作'),
        ('低门槛', '自然语言提问即可完成分析，业务人员无需写 SQL'),
        ('企业级', '私有化部署 / 信创适配 / 等保三级，数据安全自主可控'),
    ]
    y += 0.1
    for k, v in points:
        add_text(slide, 0.7, y, 1.0, 0.4, [{'text': '▪ ' + k + '：', 'size': 13, 'bold': True, 'color': CYAN}])
        add_text(slide, 1.75, y, 11.0, 0.4, [{'text': v, 'size': 13, 'color': GRAY2}])
        y += 0.4
    add_footer(slide, '03 解决方案', 6)
    return slide


def build_slide_07_scenarios(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '03 解决方案', '典型使用场景：三类核心用户')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '让每个人都能自助获取数据洞察', 'size': 18, 'color': CYAN}])
    cards = [
        ('业务分析师', '业务分析师 500+', [
            ('场景', '用自然语言向平台提问，自动生成报表与洞察'),
            ('痛点', '过去依赖 IT 出报表，等待 3-7 天'),
            ('价值', '分钟级自助分析，报表制作效率提升 10 倍')]),
        ('企业管理层', '管理层 300+', [
            ('场景', '手机随时查看经营大盘、预警订阅与推送'),
            ('痛点', '决策滞后于业务变化，缺乏实时视角'),
            ('价值', '实时掌控经营动态，决策响应从周级到分钟级')]),
        ('数据工程师', '数据工程师 200+', [
            ('场景', '可视化 ETL 编排、数据治理与数据质量监控'),
            ('痛点', '多源数据清洗与同步耗时耗力'),
            ('价值', '批流一体处理，运维工作量下降 60%')]),
    ]
    x = 0.5
    for name, head, rows in cards:
        add_panel(slide, x, 2.25, 3.95, 4.15)
        add_gradient_bar(slide, x, 2.25, 3.95, 0.06)
        add_text(slide, x + 0.25, 2.5, 3.5, 0.5, [{'text': name, 'size': 20, 'bold': True, 'align': PP_ALIGN.CENTER}])
        add_text(slide, x + 0.25, 3.05, 3.5, 0.4,
                 [{'text': head, 'size': 13, 'color': CYAN, 'align': PP_ALIGN.CENTER}])
        yy = 3.6
        for k, v in rows:
            add_text(slide, x + 0.25, yy, 3.5, 0.35, [{'text': '▪ ' + k + '：', 'size': 12, 'bold': True, 'color': GRAY}])
            add_text(slide, x + 0.25, yy + 0.3, 3.5, 0.75,
                     [{'text': v, 'size': 12, 'color': GRAY2, 'line': 1.12}], wrap=True)
            yy += 1.05
        x += 4.18
    add_text(slide, 0.5, 6.55, 12.3, 0.4,
             [{'text': '预计覆盖用户 1,100+ 人，先部门试点 → 逐步推广 → 全公司覆盖',
               'size': 14, 'bold': True, 'grad': ('00E5FF', '7C3AED')}])
    add_footer(slide, '03 解决方案', 7)
    return slide


def build_slide_08_market(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '04 市场机会', '市场空间：高速增长的千亿级 BI 赛道')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': 'AI + BI 融合趋势确定，国产化替代窗口开启', 'size': 18, 'color': CYAN}])
    stats = [('333 亿美元', '2026 年全球 BI 市场规模'), ('> 20%', '中国 BI 市场年复合增长率'),
             ('Top 5', '3 年内进入国内 BI 市场目标位次'), ('≥ 8%', '目标市场份额')]
    x = 0.5
    for val, lab in stats:
        add_stat_card(slide, x, 2.3, 2.9, 1.25, val, lab)
        x += 3.1
    add_text(slide, 0.5, 3.95, 12.3, 1.0, [
        {'runs': [{'text': '中国 BI 市场', 'size': 15, 'bold': True, 'color': CYAN},
                  {'text': '规模持续高速增长，与此同时企业数字化转型进入深水区，数据分析需求呈爆发式增长。', 'size': 15, 'color': GRAY2}], 'line': 1.3},
        {'runs': [{'text': 'BI 正在从', 'size': 15, 'color': GRAY2},
                  {'text': '“报表工具”', 'size': 15, 'bold': True, 'color': WHITE},
                  {'text': '演进为', 'size': 15, 'color': GRAY2},
                  {'text': '“企业数据决策大脑”', 'size': 15, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')},
                  {'text': '，市场天花板被 AI 能力显著打开。', 'size': 15, 'color': GRAY2}], 'line': 1.3}])
    pts = [('增长确定性', 'AI + BI 融合是行业确定性趋势，先发布局者可获先发优势'),
           ('替代窗口', '信创政策推动国产化替代，市场存在巨大需求缺口')]
    y = 5.15
    for k, v in pts:
        add_panel(slide, 0.5, y, 12.3, 0.8)
        add_text(slide, 0.85, y + 0.08, 2.2, 0.4, [{'text': '▪ ' + k, 'size': 15, 'bold': True, 'color': CYAN}])
        add_text(slide, 3.15, y + 0.08, 9.5, 0.6, [{'text': v, 'size': 14, 'color': GRAY2, 'line': 1.15}], wrap=True)
        y += 0.94
    add_footer(slide, '04 市场机会', 8)
    return slide


def build_slide_09_drivers(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '04 市场机会', '增长驱动：四重因素叠加')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '政策 × 技术 × 需求 × 竞争格局 共同推动市场爆发', 'size': 18, 'color': CYAN}])
    cards = [
        ('信创政策驱动', '信创替代政策推动国产 BI 需求爆发，国产数据库 / OS / CPU 成熟度显著提升'),
        ('AI 技术成熟', '大模型技术进入可工程化阶段，AI Agent 能力为 BI 带来质变'),
        ('转型深水区', '企业数据孤岛严重、分析效率低下，一站式平台需求迫切'),
        ('竞争倒逼', '帆软、永洪、观远等头部厂商加速 AI 化布局，窗口期有限'),
    ]
    x = 0.5
    for name, desc in cards:
        add_panel(slide, x, 2.3, 5.95, 3.2)
        add_gradient_bar(slide, x, 2.3, 0.07, 3.2, '00E5FF', 'FF2E9A')
        add_text(slide, x + 0.35, 2.6, 5.3, 0.5, [{'text': name, 'size': 20, 'bold': True}])
        add_text(slide, x + 0.35, 3.25, 5.3, 1.9,
                 [{'text': desc, 'size': 14, 'color': GRAY2, 'line': 1.3}], wrap=True)
        x += 6.18
    add_text(slide, 0.5, 5.85, 12.3, 0.6, [
        {'runs': [{'text': '国内厂商尚未形成 AI 时代的技术护城河', 'size': 18, 'bold': True},
                  {'text': ' —— 这是 SBAI 的最佳切入窗口。', 'size': 18, 'color': GRAY2}], 'line': 1.3}])
    add_footer(slide, '04 市场机会', 9)
    return slide
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 在 `BUILDERS` 列表末尾（Task 2 的 5 个函数之后）追加：

```python
            build_slide_06_solution, build_slide_07_scenarios,
            build_slide_08_market, build_slide_09_drivers,
```

即 `BUILDERS` 变为：

```python
BUILDERS = [build_slide_01_cover, build_slide_02_value_prop,
            build_slide_03_pain_fragmentation, build_slide_04_pain_ai_weak,
            build_slide_05_pain_monopoly,
            build_slide_06_solution, build_slide_07_scenarios,
            build_slide_08_market, build_slide_09_drivers]
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 9 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 9
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['解决方案总览：一站式数据智能分析平台', '典型使用场景：三类核心用户',
           '市场空间：高速增长的千亿级 BI 赛道', '333 亿美元',
           '增长驱动：四重因素叠加', '信创政策驱动']:
    assert kw in blob, kw
print('VERIFY OK: 9 slides')
PY
```
Expected: `VERIFY OK: 9 slides`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task3 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task3/`

---

### Task 4: 产品体系 + 架构 + AI + 技术优势（Slides 10–14）

**Files:**
- Modify: `scripts/gen_business_plan.py`

**Interfaces:**
- Consumes: Task 1 辅助函数。

- [ ] **Step 1: 追加五个幻灯片函数**

```python
def build_slide_10_product(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '05 产品体系', '产品体系：16 大核心功能模块')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '覆盖数据接入、分析、治理到开放的全栈能力', 'size': 18, 'color': CYAN}])
    mods = [
        ('01', '数据连接器', '100+ 数据源统一接入'), ('02', 'ETL 处理引擎', '可视化 · 批流一体'),
        ('03', 'OLAP 分析引擎', '多维 · 即席 · 实时'), ('04', 'AI Agent 引擎', '5 大智能体协同'),
        ('05', 'NLP / NL2SQL', '自然语言查询'), ('06', '可视化引擎', '50+ 图表 · 大屏'),
        ('07', '指标中心', '统一指标 · 血缘'), ('08', '数据治理', '质量 · 元数据 · 目录'),
        ('09', '数据安全', '权限 · 脱敏 · 审计'), ('10', '嵌入式 BI', 'iframe/SDK · 白标'),
        ('11', '移动端', 'iOS/Android/小程序'), ('12', '协作与分享', '评论 · 预警 · 推送'),
        ('13', 'Excel 融合', '在线编辑 · 导入导出'), ('14', '多租户管理', '隔离 · 配额 · 计费'),
        ('15', '开放 API 平台', 'RESTful · Webhook · SDK'), ('16', '运维监控', '监控 · 日志 · 性能'),
    ]
    x0, y0, cw, ch = 0.5, 2.3, 2.95, 1.02
    for i, (no, name, desc) in enumerate(mods):
        x = x0 + (i % 4) * (cw + 0.14)
        y = y0 + (i // 4) * (ch + 0.12)
        add_panel(slide, x, y, cw, ch)
        add_text(slide, x + 0.2, y + 0.12, 0.8, 0.35, [{'text': no, 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, x + 0.85, y + 0.1, 2.0, 0.35, [{'text': name, 'size': 14, 'bold': True}])
        add_text(slide, x + 0.2, y + 0.5, 2.6, 0.45,
                 [{'text': desc, 'size': 11, 'color': GRAY2}], wrap=True)
    add_footer(slide, '05 产品体系', 10)
    return slide


def build_slide_11_architecture(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '05 产品体系', '核心技术架构')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '分层解耦 · 云原生 · 国产化适配 · 安全合规底座', 'size': 18, 'color': CYAN}])
    layers = [
        ('应用层', 'Vue 3 Web · 可视化引擎 · 移动端 · 嵌入式 BI', '00E5FF'),
        ('智能层', 'AI Agent ×5 · NL2SQL · RAG · 指标中心 · 数据血缘', '7C3AED'),
        ('计算层', 'Flink 流计算 · Spark 批计算 · ClickHouse OLAP', 'FF2E9A'),
        ('存储层', 'MySQL · Redis · Elasticsearch · Kafka · 对象存储', '00E5FF'),
        ('基础层', 'Kubernetes 云原生 · 信创 OS/CPU · 等保三级 · 多租户', '7C3AED'),
    ]
    y = 2.35
    for name, desc, c1 in layers:
        add_panel(slide, 0.7, y, 11.9, 0.78)
        add_gradient_bar(slide, 0.7, y, 1.7, 0.78, c1, 'FF2E9A')
        add_text(slide, 0.95, y + 0.18, 1.4, 0.4, [{'text': name, 'size': 16, 'bold': True}])
        add_text(slide, 2.6, y + 0.22, 9.9, 0.4, [{'text': desc, 'size': 14, 'color': GRAY2}])
        y += 0.88
    add_text(slide, 0.7, y + 0.12, 11.9, 0.5, [
        {'runs': [{'text': '技术栈：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': 'Spring Boot 3 · Vue 3 · Python · Flink · ClickHouse · Redis · ES · K8s · MySQL · Kafka',
                   'size': 14, 'color': GRAY2}]}])
    add_footer(slide, '05 产品体系', 11)
    return slide


def build_slide_12_agents(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '06 AI 能力', 'AI 能力核心：5 大专业 Agent')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '自然语言驱动数据洞察，降低分析门槛', 'size': 18, 'color': CYAN}])
    agents = [
        ('数据探索 Agent', '自动发现数据特征与关联', '统计分析 + 元数据挖掘'),
        ('NL2SQL Agent', '自然语言转 SQL 查询', 'LLM + Schema 感知 + Few-shot'),
        ('可视化推荐 Agent', '智能推荐最佳图表类型', '规则引擎 + ML 模型'),
        ('洞察分析 Agent', '自动发现数据洞察与异常', '异常检测 + 趋势分析'),
        ('数据质量 Agent', '质量监控与智能修复', '规则引擎 + ML'),
    ]
    pos = [(0.5, 2.3), (4.55, 2.3), (8.6, 2.3), (0.5, 4.15), (4.55, 4.15)]
    for (name, desc, tech), (x, y) in zip(agents, pos):
        add_panel(slide, x, y, 4.23, 1.7)
        add_gradient_bar(slide, x, y, 0.07, 1.7, '00E5FF', 'FF2E9A')
        add_text(slide, x + 0.3, y + 0.18, 3.8, 0.4, [{'text': name, 'size': 17, 'bold': True}])
        add_text(slide, x + 0.3, y + 0.62, 3.8, 0.4, [{'text': desc, 'size': 13, 'color': GRAY2}])
        add_text(slide, x + 0.3, y + 1.02, 3.8, 0.5, [
            {'runs': [{'text': '技术：', 'size': 11, 'bold': True, 'color': CYAN},
                      {'text': tech, 'size': 11, 'color': GRAY}]}], wrap=True)
    add_text(slide, 8.6, 4.15, 4.23, 1.7,
             [{'runs': [{'text': '五大 Agent 协同工作，实现“提出问题 → 自动分析 → 生成洞察”的完整闭环',
                         'size': 14, 'bold': True, 'grad': ('00E5FF', '7C3AED')}], 'line': 1.3}], wrap=True)
    add_footer(slide, '06 AI 能力', 12)
    return slide


def build_slide_13_nl2sql(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '06 AI 能力', 'NL2SQL：攻克行业技术难题')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '以 RAG + 结果校验对抗 AI 幻觉，守护分析准确性', 'size': 18, 'color': CYAN}])
    add_panel(slide, 0.5, 2.4, 7.0, 2.9)
    add_text(slide, 0.8, 2.6, 6.4, 0.4, [{'text': 'NL2SQL 准确率对标', 'size': 14, 'color': GRAY}])
    add_text(slide, 0.8, 3.0, 6.4, 0.9, [
        {'runs': [{'text': '行业当前水平', 'size': 13, 'color': GRAY2},
                  {'text': '   85% - 92%', 'size': 30, 'bold': True}], 'line': 1.4},
        {'runs': [{'text': 'SBAI 目标水平', 'size': 13, 'color': GRAY2},
                  {'text': '   ≥ 95%', 'size': 34, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')}], 'line': 1.4}])
    pts = [
        ('准确率目标', 'NL2SQL 准确率 ≥ 95%（行业当前 85%-92%）'),
        ('防幻觉', 'RAG 检索增强生成 + 结果校验机制 + 人工确认'),
        ('多轮对话', '高效 Session 管理 + 上下文压缩策略'),
        ('持续优化', 'RLHF + 人工标注反馈闭环，渐进式提升'),
        ('Schema 感知', '元数据注入，提升查询意图理解'),
    ]
    y = 2.4
    for k, v in pts:
        add_text(slide, 7.9, y, 1.3, 0.4, [{'text': '▪ ' + k, 'size': 13, 'bold': True, 'color': CYAN}])
        add_text(slide, 9.2, y, 3.6, 0.55, [{'text': v, 'size': 12, 'color': GRAY2, 'line': 1.12}], wrap=True)
        y += 0.62
    add_text(slide, 0.5, 5.5, 12.3, 1.1, [
        {'runs': [{'text': '行业痛点：', 'size': 14, 'bold': True, 'color': WHITE},
                  {'text': '现有 BI 的 AI 停留在辅助层面，无法主动发现洞察。SBAI 将 AI 能力作为产品内核，这是核心差异化壁垒。',
                   'size': 14, 'color': GRAY2}], 'line': 1.4}], wrap=True)
    add_footer(slide, '06 AI 能力', 13)
    return slide


def build_slide_14_advantage(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '07 技术优势', '技术壁垒：全面领先的性能与生态')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '成熟技术栈 × 量化管理 × 自主可控', 'size': 18, 'color': CYAN}])
    stats = [('100+', '数据源接入能力，行业领先'), ('≤ 5 秒', '亿级数据查询响应时间'),
             ('批流一体', 'Flink CDC 实时 ETL 处理'), ('100%', '国产化技术栈 · 信创适配')]
    x = 0.5
    for val, lab in stats:
        add_stat_card(slide, x, 2.3, 2.9, 1.25, val, lab)
        x += 3.1
    bullets = [
        ('性能', 'OLAP 亿级数据 ≤ 5 秒响应，即席查询十亿级 < 10 秒，流式 OLAP 秒级延迟'),
        ('处理', '批量 ETL + 实时 ETL 一体化，可视化拖拽式 ETL 画布，增量同步 CDC'),
        ('智能', '基于 Transformer 大模型（Qwen / GLM / ChatGLM），中文语义理解天然优势'),
        ('生态', '100+ 数据源成熟驱动，开源组件 Apache 2.0 / MIT 合规审查'),
        ('底座', '数据脱敏、权限控制、审计日志，满足数据安全法 / 个保法 / 等保三级'),
    ]
    y = 3.85
    for k, v in bullets:
        add_text(slide, 0.7, y, 1.0, 0.4, [{'text': '▪ ' + k + '：', 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, 1.75, y, 11.0, 0.5, [{'text': v, 'size': 14, 'color': GRAY2, 'line': 1.15}], wrap=True)
        y += 0.6
    add_footer(slide, '07 技术优势', 14)
    return slide
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 在 `BUILDERS` 列表末尾追加：

```python
            build_slide_10_product, build_slide_11_architecture,
            build_slide_12_agents, build_slide_13_nl2sql, build_slide_14_advantage,
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 14 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 14
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['产品体系：16 大核心功能模块', '核心技术架构', 'AI 能力核心：5 大专业 Agent',
           'NL2SQL：攻克行业技术难题', '≥ 95%', '技术壁垒：全面领先的性能与生态',
           '≤ 5 秒', '亿级数据查询响应时间']:
    assert kw in blob, kw
print('VERIFY OK: 14 slides, 技术优势页含 ≤5秒 修正')
PY
```
Expected: `VERIFY OK: 14 slides, 技术优势页含 ≤5秒 修正`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task4 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task4/`

---

### Task 5: 新增进展页（Slides 15–16）

**Files:**
- Modify: `scripts/gen_business_plan.py`

**Interfaces:**
- Consumes: Task 1 辅助函数。

- [ ] **Step 1: 追加两个进展页函数**

```python
def build_slide_15_product_status(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '07 技术优势', '产品现状与验证：4 天交付的完整闭环')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': 'PPT 定稿后 4 天内交付并验证，工程执行速度即团队能力', 'size': 18, 'color': CYAN}])
    cards = [
        ('50+', '数据源类型', '含 7 类国产数据库适配'),
        ('22 种', '图表类型', '含 10 种高级图表构建器'),
        ('5 语', 'i18n 全覆盖', '中 / 英 / 日 / 韩 / 繁中'),
        ('无代码', '表单引擎', 'Form Management 集成'),
    ]
    x = 0.5
    for val, lab, sub in cards:
        add_panel(slide, x, 2.3, 2.9, 1.85)
        add_text(slide, x, 2.5, 2.9, 0.6, [{'text': val, 'size': 30, 'bold': True, 'grad': ('00E5FF', 'FF2E9A'), 'align': PP_ALIGN.CENTER}])
        add_text(slide, x, 3.15, 2.9, 0.4, [{'text': lab, 'size': 15, 'bold': True, 'align': PP_ALIGN.CENTER}])
        add_text(slide, x, 3.6, 2.9, 0.5, [{'text': sub, 'size': 11, 'color': GRAY, 'align': PP_ALIGN.CENTER}], wrap=True)
        x += 3.1
    bullets = [
        ('SQL Lab 工作台', '多标签 / 数据源级联 / CSV 导出，技术用户自助取数'),
        ('报表模板库', '14 个系统模板，分类 / 搜索 / 预览 / 一键套用'),
        ('演示数据', '33 表 · 4,839 条 · 3 个演示账号，5 分钟开箱可演示'),
        ('仪表盘运行时', '全局过滤 · 图表联动 · 多级下钻 · URL 状态分享'),
    ]
    y = 4.3
    for k, v in bullets:
        add_panel(slide, 0.5, y, 12.3, 0.58)
        add_text(slide, 0.85, y + 0.1, 3.0, 0.4, [{'text': k, 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, 4.0, y + 0.1, 8.7, 0.4, [{'text': v, 'size': 13, 'color': GRAY2}])
        y += 0.58
    add_text(slide, 0.5, y + 0.05, 12.3, 0.3,
             [{'text': '以上能力全部通过自动化验证门（G1-G7 全 PASS / 构建零错误）',
               'size': 14, 'bold': True, 'grad': ('7C3AED', '00E5FF')}])
    add_footer(slide, '07 技术优势', 15)
    return slide


def build_slide_16_xinchuang(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '07 技术优势', '信创与合规：从适配到认证的完整路线')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '国产化替代政企采购刚需，适配规格即招投标应答底座', 'size': 18, 'color': CYAN}])
    cards = [
        ('60 格', '适配覆盖矩阵', '4 芯片 × 3 OS × 5 国产库'),
        ('51 项', '分层测试项', 'L1 底座 → L6 合规 六层'),
        ('33 条', '信创测试用例', '兼容 24 · 性能 1 · 安全 3 · 合规 5'),
        ('67 条', '认证任务', '生态互认 / 测评 / 名录 / 安全 4 路径'),
    ]
    x = 0.5
    for val, lab, sub in cards:
        add_panel(slide, x, 2.3, 2.9, 1.85)
        add_text(slide, x, 2.5, 2.9, 0.6, [{'text': val, 'size': 30, 'bold': True, 'grad': ('00E5FF', 'FF2E9A'), 'align': PP_ALIGN.CENTER}])
        add_text(slide, x, 3.15, 2.9, 0.4, [{'text': lab, 'size': 15, 'bold': True, 'align': PP_ALIGN.CENTER}])
        add_text(slide, x, 3.6, 2.9, 0.5, [{'text': sub, 'size': 11, 'color': GRAY, 'align': PP_ALIGN.CENTER}], wrap=True)
        x += 3.1
    bullets = [
        ('交付包 xinchuang/', '部署物 + 51 个证据取证目录 + 三份权威源，验证门 26/26 全过'),
        ('三源同构', 'MD / XLSX / JSON 同一规格，一致性校验通过'),
        ('国产栈映射', '达梦 5236 · 金仓 54321 · GBase 5258 · OceanBase 2883 · TiDB 4000'),
        ('诚实披露', 'HTTPS / SM2·SM3·SM4 / CSP 等缺口如实标注“待建设”'),
    ]
    y = 4.3
    for k, v in bullets:
        add_panel(slide, 0.5, y, 12.3, 0.58)
        add_text(slide, 0.85, y + 0.1, 3.0, 0.4, [{'text': k, 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, 4.0, y + 0.1, 8.7, 0.4, [{'text': v, 'size': 13, 'color': GRAY2}])
        y += 0.58
    add_text(slide, 0.5, y + 0.05, 12.3, 0.3,
             [{'text': '三套文档体系（软件工程 / 项目管理 / CMMI5）已同步信创成果，合规背书闭环',
               'size': 14, 'bold': True, 'grad': ('7C3AED', '00E5FF')}])
    add_footer(slide, '07 技术优势', 16)
    return slide
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 在 `BUILDERS` 列表末尾追加：

```python
            build_slide_15_product_status, build_slide_16_xinchuang,
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 16 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 16
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['产品现状与验证：4 天交付的完整闭环', '50+', '22 种', 'Form Management 集成',
           '信创与合规：从适配到认证的完整路线', '60 格', '51 项', '67 条', '26/26 全过']:
    assert kw in blob, kw
assert '网格' not in blob
print('VERIFY OK: 16 slides, 进展页在位且不含网格编辑器')
PY
```
Expected: `VERIFY OK: 16 slides, 进展页在位且不含网格编辑器`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task5 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task5/`

---

### Task 6: 竞品对比 + 差异化 + 成本（Slides 17–19）

**Files:**
- Modify: `scripts/gen_business_plan.py`

**Interfaces:**
- Consumes: Task 1 辅助函数。

- [ ] **Step 1: 追加三个幻灯片函数**

```python
def build_slide_17_competition(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '08 竞争分析', '竞品对比矩阵：10 大 BI 工具 vs SBAI')
    add_text(slide, 0.5, 1.55, 12.3, 0.45,
             [{'text': '六个关键能力维度全面领先', 'size': 18, 'color': CYAN}])
    data = [
        ['能力维度', 'Superset', 'DataEase', '永洪BI', '观远BI', 'QuickBI', 'PowerBI', 'Tableau', 'Qlik', 'FineBI', 'SmartBI', 'SBAI'],
        ['数据源', '50+', '30+', '40+', '30+', '30+', '80+', '80+', '40+', '50+', '40+', '100+'],
        ['AI Agent', '❌', '❌', '⚠️', '⚠️', '⚠️', '⚠️', '⚠️', '❌', '⚠️', '❌', '✅'],
        ['NL2SQL', '❌', '❌', '❌', '⚠️', '⚠️', '⚠️', '⚠️', '❌', '❌', '❌', '✅'],
        ['ETL 引擎', '❌', '⚠️', '⚠️', '✅', '❌', '❌', '❌', '❌', '✅', '⚠️', '✅'],
        ['指标中心', '❌', '❌', '⚠️', '✅', '⚠️', '❌', '❌', '❌', '✅', '⚠️', '✅'],
        ['信创支持', '⚠️', '✅', '✅', '⚠️', '⚠️', '❌', '❌', '❌', '✅', '✅', '✅'],
    ]
    add_table(slide, 0.4, 2.1, 12.5, 4.0, data,
              col_w=[1.1, 1.02, 1.02, 1.02, 1.02, 1.02, 1.02, 1.02, 1.02, 1.02, 1.02, 1.3],
              font_size=10)
    add_text(slide, 0.5, 6.35, 12.3, 0.5, [
        {'runs': [{'text': '✅ 完全支持   ⚠️ 部分支持   ❌ 不支持        ', 'size': 13, 'color': GRAY},
                  {'text': 'SBAI 在全部六项关键能力上全面领先', 'size': 15, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')}]}])
    add_footer(slide, '08 竞争分析', 17)
    return slide


def build_slide_18_positioning(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '08 竞争分析', '差异化定位：SBAI 的护城河')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '整合 10 款主流 BI 工具核心优势，打造“全能型”平台', 'size': 18, 'color': CYAN}])
    groups = [
        ('国际厂商', 'Tableau / Power BI',
         [('优势', '产品成熟、分析体验好'), ('短板', '中文 NLP 弱、信创缺失、数据安全隐患'),
          ('SBAI 对策', '同等分析能力 + 本土化 + 信创合规')], '00E5FF'),
        ('国内头部', '帆软 / 永洪 / 观远',
         [('优势', '本土化好、信创支持'), ('短板', 'AI 深度不足、数据源有限、缺乏主动分析'),
          ('SBAI 对策', 'AI Agent 内核形成代际差异')], '7C3AED'),
        ('开源工具', 'Superset / DataEase',
         [('优势', '免费、部署灵活'), ('短板', '无 ETL、无 AI、企业级能力缺失'),
          ('SBAI 对策', '企业级 + AI 能力完整覆盖')], 'FF2E9A'),
    ]
    x = 0.5
    for name, subs, rows, c1 in groups:
        add_panel(slide, x, 2.3, 3.95, 3.55)
        add_gradient_bar(slide, x, 2.3, 3.95, 0.06)
        add_text(slide, x + 0.25, 2.5, 3.5, 0.4, [{'text': name, 'size': 19, 'bold': True, 'align': PP_ALIGN.CENTER}])
        add_text(slide, x + 0.25, 2.95, 3.5, 0.35,
                 [{'text': subs, 'size': 12, 'color': CYAN, 'align': PP_ALIGN.CENTER}])
        yy = 3.45
        for k, v in rows:
            add_text(slide, x + 0.25, yy, 3.5, 0.32, [{'text': '▪ ' + k + '：', 'size': 12, 'bold': True, 'color': GRAY}])
            add_text(slide, x + 0.25, yy + 0.26, 3.5, 0.6,
                     [{'text': v, 'size': 12, 'color': GRAY2, 'line': 1.12}], wrap=True)
            yy += 0.82
        x += 4.18
    add_text(slide, 0.5, 6.1, 12.3, 0.6, [
        {'runs': [{'text': 'SBAI = ', 'size': 18, 'bold': True},
                  {'text': '国际厂商的分析能力', 'size': 18, 'bold': True, 'grad': ('00E5FF', '7C3AED')},
                  {'text': ' + ', 'size': 18, 'bold': True},
                  {'text': '国内厂商的本土化', 'size': 18, 'bold': True, 'grad': ('7C3AED', 'FF2E9A')},
                  {'text': ' + ', 'size': 18, 'bold': True},
                  {'text': 'AI 时代的主动洞察', 'size': 18, 'bold': True, 'grad': ('FF2E9A', '00E5FF')}], 'line': 1.3}])
    add_footer(slide, '08 竞争分析', 18)
    return slide


def build_slide_19_cost(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '08 竞争分析', '成本优势：5 年总体拥有成本对比')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '自建 SBAI 平台 3 年即具备成本优势', 'size': 18, 'color': CYAN}])
    rows = [
        ('采购 Tableau + Power BI', '按 1000 用户计算', '3,000 万元', '00E5FF'),
        ('采购 帆软 FineBI', '按 1000 用户计算', '2,000 万元', '7C3AED'),
        ('自建 SBAI 平台', '含首年建设 + 4 年运维', '2,500 万元', 'FF2E9A'),
    ]
    y = 2.35
    for name, sub, val, c1 in rows:
        add_panel(slide, 0.5, y, 12.3, 0.95)
        add_gradient_bar(slide, 0.5, y, 0.09, 0.95, c1, 'FF2E9A')
        add_text(slide, 0.9, y + 0.14, 5.2, 0.4, [{'text': name, 'size': 17, 'bold': True}])
        add_text(slide, 0.9, y + 0.52, 5.2, 0.35, [{'text': sub, 'size': 12, 'color': GRAY}])
        add_text(slide, 6.5, y + 0.22, 5.8, 0.5,
                 [{'text': val, 'size': 26, 'bold': True, 'grad': (c1, 'FF2E9A'), 'align': PP_ALIGN.RIGHT}])
        y += 1.08
    add_text(slide, 0.5, 5.7, 12.3, 1.1, [
        {'runs': [{'text': '结论：', 'size': 15, 'bold': True, 'color': CYAN},
                  {'text': '自建 SBAI 平台虽前期投入 2,500 万元，但 3 年即可追平商业采购成本，5 年总成本全面低于采购方案，且拥有自主知识产权。',
                   'size': 15, 'color': GRAY2}], 'line': 1.4},
        {'runs': [{'text': '同时：', 'size': 15, 'bold': True, 'color': CYAN},
                  {'text': 'SBAI 可支撑 1,100+ 用户规模，投入产出比（首年）达 1 : 1.92。', 'size': 15, 'color': GRAY2}], 'line': 1.4}], wrap=True)
    add_footer(slide, '08 竞争分析', 19)
    return slide
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 在 `BUILDERS` 列表末尾追加：

```python
            build_slide_17_competition, build_slide_18_positioning, build_slide_19_cost,
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 19 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 19
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['竞品对比矩阵：10 大 BI 工具 vs SBAI', '差异化定位：SBAI 的护城河',
           '成本优势：5 年总体拥有成本对比', '3,000 万元', '2,500 万元',
           'SBAI 在全部六项关键能力上全面领先']:
    assert kw in blob, kw
print('VERIFY OK: 19 slides')
PY
```
Expected: `VERIFY OK: 19 slides`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task6 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task6/`

---

### Task 7: 商业模式 + 定价 + 投资 + 财务回报（Slides 20–23）

**Files:**
- Modify: `scripts/gen_business_plan.py`

**Interfaces:**
- Consumes: Task 1 辅助函数。

- [ ] **Step 1: 追加四个幻灯片函数**

```python
def build_slide_20_business_model(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '09 商业模式', '商业模式：四线收入，多元变现')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '许可 + SaaS + 定制 + 服务，构建稳定收入结构', 'size': 18, 'color': CYAN}])
    cards = [
        ('许可证收入', '企业版年度订阅', '500 客户 × 4万/年', '2,000 万元'),
        ('SaaS 收入', '云端订阅服务', '2,000 客户 × 7,500/年', '1,500 万元'),
        ('定制开发', '大客户定制化服务', '行业解决方案', '800 万元'),
        ('技术服务', '培训 + 咨询 + 运维', '增值服务', '500 万元'),
    ]
    x = 0.5
    for name, desc, calc, val in cards:
        add_panel(slide, x, 2.3, 2.9, 2.1)
        add_gradient_bar(slide, x, 2.3, 2.9, 0.06)
        add_text(slide, x + 0.2, 2.55, 2.5, 0.4, [{'text': name, 'size': 17, 'bold': True}])
        add_text(slide, x + 0.2, 3.0, 2.5, 0.35, [{'text': desc, 'size': 12, 'color': GRAY}])
        add_text(slide, x + 0.2, 3.4, 2.5, 0.35, [{'text': calc, 'size': 11, 'color': GRAY2}], wrap=True)
        add_text(slide, x + 0.2, 3.85, 2.5, 0.45, [{'text': val, 'size': 22, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')}])
        x += 3.1
    add_text(slide, 0.5, 4.7, 12.3, 1.2, [
        {'runs': [{'text': '年收入合计  ', 'size': 20, 'bold': True},
                  {'text': '4,800 万元', 'size': 34, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')},
                  {'text': '    ·    首年即可实现盈利    ·    年费客户留存率目标 ≥ 90%',
                   'size': 14, 'color': GRAY2}], 'line': 1.5}])
    add_text(slide, 0.5, 5.95, 12.3, 0.5,
             [{'text': '客户成功战略：先部门试点 → 行业标杆 → 规模化复制',
               'size': 15, 'bold': True, 'grad': ('7C3AED', '00E5FF')}])
    add_footer(slide, '09 商业模式', 20)
    return slide


def build_slide_21_pricing(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '09 商业模式', '定价与客户增长路径')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '分层定价覆盖大客户与中小企业', 'size': 18, 'color': CYAN}])
    data = [
        ['产品形态', '目标客户', '定价', '预期规模', '年收入（万元）'],
        ['企业版（私有化）', '中大型企业', '4 万 / 年', '500 客户', '2,000'],
        ['SaaS 云版', '中小企业', '7,500 / 年', '2,000 客户', '1,500'],
        ['行业定制版', '大型集团客户', '项目制', '—', '800'],
        ['技术服务', '全部客户', '服务订阅', '—', '500'],
    ]
    add_table(slide, 1.0, 2.3, 11.3, 3.0, data,
              col_w=[2.8, 2.2, 1.9, 2.0, 2.4], font_size=13)
    goals = [
        ('进入国内 BI 市场 Top 5，市场份额 ≥ 8%', '累计企业客户 500+，年费客户留存率 ≥ 90%',
         '建立合作伙伴生态与开发者社区，形成增长飞轮'),
    ]
    add_text(slide, 0.5, 5.5, 12.3, 0.4,
             [{'text': '商业目标（3 年）', 'size': 16, 'bold': True, 'color': CYAN}])
    y = 5.85
    for g in goals:
        for item in g:
            add_text(slide, 0.7, y, 11.9, 0.35, [{'text': '▪ ' + item, 'size': 14, 'color': GRAY2}])
            y += 0.38
    add_footer(slide, '09 商业模式', 21)
    return slide


def build_slide_22_investment(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '10 财务预测', '投资构成：2,500 万元总预算')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '人力投入为核心，风险预留充足', 'size': 18, 'color': CYAN}])
    rows = [
        ('人力成本', '1,200 万', '48.0%', '30 人 × 18 个月'),
        ('硬件设备', '200 万', '8.0%', '开发服务器、测试设备'),
        ('云资源', '300 万', '12.0%', '阿里云 / 华为云环境'),
        ('软件授权', '200 万', '8.0%', 'AI 模型 API、商业组件'),
        ('开源工具', '100 万', '4.0%', '开源组件维护升级'),
        ('培训推广', '200 万', '8.0%', '团队培训、产品推广'),
        ('风险预留', '300 万', '12.0%', '不可预见费用'),
    ]
    y = 2.35
    for name, val, pct, desc in rows:
        add_text(slide, 0.7, y, 2.0, 0.4, [{'text': name, 'size': 14, 'bold': True}])
        add_text(slide, 2.7, y, 1.3, 0.4, [{'text': val, 'size': 14, 'color': WHITE}])
        add_text(slide, 4.0, y, 1.0, 0.4, [{'text': pct, 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, 5.1, y, 6.5, 0.4, [{'text': desc, 'size': 12, 'color': GRAY2}])
        y += 0.52
    add_text(slide, 0.7, y + 0.15, 12.0, 0.8, [
        {'runs': [{'text': '投资占比：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': '人力 48.0% · 硬件 8.0% · 云 12.0% · 软件授权 8.0% · 开源 4.0% · 培训推广 8.0% · 风险 12.0%',
                   'size': 13, 'color': GRAY2}], 'line': 1.4},
        {'runs': [{'text': '资金来源：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': '公司自有资金 2,000 万元（80%）+ 银行贷款 500 万元（20%）', 'size': 14, 'color': GRAY2}], 'line': 1.4}])
    add_footer(slide, '10 财务预测', 22)
    return slide


def build_slide_23_financial_return(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '10 财务预测', '财务回报：高投入产出比')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '快速回收 · 高 IRR · 强现金流', 'size': 18, 'color': CYAN}])
    stats = [('约 7 个月', '投资回收期（上线后）'), ('约 85%', '内部收益率 IRR'),
             ('约 6,500 万', '3 年净现值 NPV'), ('1 : 1.92', '首年投入产出比')]
    x = 0.5
    for val, lab in stats:
        add_stat_card(slide, x, 2.3, 2.9, 1.25, val, lab)
        x += 3.1
    model = [
        ('收入端', '许可证 2,000 万 + SaaS 1,500 万 + 定制 800 万 + 服务 500 万 = 4,800 万元/年'),
        ('成本端', '首年一次性投入 2,500 万元，运维成本随规模摊薄'),
        ('回报', '投资回收期约 7 个月；3 年 NPV 约 6,500 万元；IRR 约 85%'),
        ('对比', '5 年总成本低于采购 Tableau + Power BI 与 FineBI 方案'),
    ]
    y = 3.9
    for k, v in model:
        add_panel(slide, 0.5, y, 12.3, 0.62)
        add_text(slide, 0.85, y + 0.1, 1.3, 0.4, [{'text': '▪ ' + k + '：', 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, 2.25, y + 0.1, 10.4, 0.45, [{'text': v, 'size': 13, 'color': GRAY2}])
        y += 0.74
    add_footer(slide, '10 财务预测', 23)
    return slide
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 在 `BUILDERS` 列表末尾追加：

```python
            build_slide_20_business_model, build_slide_21_pricing,
            build_slide_22_investment, build_slide_23_financial_return,
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 23 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 23
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['商业模式：四线收入，多元变现', '4,800 万元', '定价与客户增长路径',
           '投资构成：2,500 万元总预算', '30 人 × 18 个月', '财务回报：高投入产出比',
           '约 85%', '公司自有资金 2,000 万元（80%）']:
    assert kw in blob, kw
print('VERIFY OK: 23 slides, 投资页保留 18 个月口径')
PY
```
Expected: `VERIFY OK: 23 slides, 投资页保留 18 个月口径`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task7 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task7/`

---

### Task 8: CMMI5 + 工程管理 + 团队 + 外部资源（Slides 24–28）

**Files:**
- Modify: `scripts/gen_business_plan.py`

**Interfaces:**
- Consumes: Task 1 辅助函数。

- [ ] **Step 1: 追加五个幻灯片函数**

```python
def build_slide_24_cmmi5(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '11 质量体系', 'CMMI5 质量体系：工程化能力的证明')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '基于 CMMI-DEV v2.0，L2-L5 全部过程域覆盖', 'size': 18, 'color': CYAN}])
    stats = [('90 份', '体系文档，规范完备'), ('17 个', '过程域全覆盖'),
             ('L2-L5', '已管理 → 优化全级别'), ('SCAMPI A', 'Class A 评估就绪')]
    x = 0.5
    for val, lab in stats:
        add_stat_card(slide, x, 2.3, 2.9, 1.25, val, lab)
        x += 3.1
    levels = [
        ('L2 已管理', '项目计划与监控 · 需求管理 · 质量保证 · 配置管理 · 度量分析 · 风险管理 · 供应商管理'),
        ('L3 已定义', '组织过程 · 验证与确认 · 培训 · 过程资产 · 需求开发 · 技术解决方案 · 产品集成'),
        ('L4 量化管理', '组织绩效管理 · 量化项目管理 · 过程性能基线 · 因果分析'),
        ('L5 优化', '组织绩效管理(OPM) · 因果分析(CAR) · 持续过程改进'),
    ]
    y = 3.85
    for k, v in levels:
        add_text(slide, 0.7, y, 2.2, 0.4, [{'text': '▪ ' + k, 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, 3.0, y, 9.7, 0.5, [{'text': v, 'size': 12.5, 'color': GRAY2, 'line': 1.12}], wrap=True)
        y += 0.52
    add_text(slide, 0.5, y + 0.15, 12.3, 0.5, [
        {'runs': [{'text': '已建立 CMMI5 完整文档体系、差距分析报告与 SCAMPI Class A 评估就绪检查清单',
                   'size': 14, 'bold': True, 'grad': ('00E5FF', '7C3AED')}]}])
    add_footer(slide, '11 质量体系', 24)
    return slide


def build_slide_25_cmmi5_value(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '11 质量体系', 'CMMI5 的商业价值：为什么投资人应该相信我们')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '把“能交付”变成可验证、可度量、可持续', 'size': 18, 'color': CYAN}])
    cards = [
        ('量化管理', '基于过程性能基线与度量模型，进度、成本、质量全部可预测可控制'),
        ('缺陷预防', '因果分析机制驱动缺陷根因治理，交付质量持续提升'),
        ('过程改进', '组织绩效管理与持续改进闭环，让组织越跑越快'),
        ('风险可控', '制度化风险管理与决策分析，重大风险可预判、可应对'),
    ]
    x = 0.5
    for name, desc in cards:
        add_panel(slide, x, 2.3, 5.95, 2.3)
        add_gradient_bar(slide, x, 2.3, 0.07, 2.3, '00E5FF', 'FF2E9A')
        add_text(slide, x + 0.35, 2.55, 5.3, 0.45, [{'text': name, 'size': 20, 'bold': True}])
        add_text(slide, x + 0.35, 3.1, 5.3, 1.3,
                 [{'text': desc, 'size': 13.5, 'color': GRAY2, 'line': 1.25}], wrap=True)
        x += 6.18
    title = '对投资人的意义'
    add_text(slide, 0.5, 4.95, 12.3, 0.4, [{'text': title, 'size': 16, 'bold': True, 'color': CYAN}])
    points = [
        ('工程化交付', '90 份体系文档 + 94 份管理文档 + 17 类检查单，交付过程完全受控'),
        ('低风险执行', '度量驱动 + 风险登记册 + 质量审计，避免“项目失控”的常见陷阱'),
        ('团队可复制', '过程资产库与培训体系保障核心能力不依赖个人'),
    ]
    y = 5.4
    for k, v in points:
        add_text(slide, 0.7, y, 1.6, 0.4, [{'text': '▪ ' + k + '：', 'size': 14, 'bold': True, 'color': GRAY}])
        add_text(slide, 2.35, y, 10.3, 0.45, [{'text': v, 'size': 14, 'color': GRAY2, 'line': 1.1}], wrap=True)
        y += 0.5
    add_footer(slide, '11 质量体系', 25)
    return slide


def build_slide_26_engineering(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '12 交付能力', '工程管理能力：大项目执行保障')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '30 人核心团队 · 18 个月 · 12 个 Sprint 全流程管控', 'size': 18, 'color': CYAN}])
    stats = [('30 人', '跨职能核心团队'), ('12 个', 'Sprint 迭代'),
             ('94 份', '项目管理文档'), ('20+ 项', '度量指标体系')]
    x = 0.5
    for val, lab in stats:
        add_stat_card(slide, x, 2.3, 2.9, 1.25, val, lab)
        x += 3.1
    bullets = [
        ('敏捷实践', 'Scrum 框架 + 用户故事 + 每日站会 + 迭代评审，需求快速响应'),
        ('全生命周期文档', '立项 → 需求 → 设计 → 开发 → 测试 → 交付，22 类目录 94 份文档'),
        ('质量三重保障', '测试计划 / 质量审计 / 过程改进建议，P1 缺陷修复率 100%'),
        ('配置与变更', '配置基线 + 变更管理流程 + 审批权限，版本全程可追溯'),
    ]
    y = 3.85
    for k, v in bullets:
        add_panel(slide, 0.5, y, 12.3, 0.7)
        add_text(slide, 0.85, y + 0.13, 2.3, 0.4, [{'text': '▪ ' + k, 'size': 15, 'bold': True, 'color': CYAN}])
        add_text(slide, 3.25, y + 0.13, 9.4, 0.5, [{'text': v, 'size': 13.5, 'color': GRAY2, 'line': 1.12}], wrap=True)
        y += 0.82
    add_footer(slide, '12 交付能力', 26)
    return slide


def build_slide_27_team(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '13 团队', '核心团队：30 人全职 + 外部顾问')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '覆盖管理、架构、研发、AI、数据、测试全栈能力', 'size': 18, 'color': CYAN}])
    data = [
        ['角色', '人数', '职责', '角色', '人数', '职责'],
        ['项目经理', '1 人', '整体管理与进度控制', '数据工程师', '3 人', 'ETL / OLAP / 治理'],
        ['技术架构师', '2 人', '架构设计、技术选型', '测试工程师', '3 人', '功能 / 性能 / 安全'],
        ['后端开发', '8 人', '核心服务开发', 'DevOps', '1 人', 'CI/CD、环境运维'],
        ['前端开发', '6 人', 'Web / 移动端', 'UI / UX', '1 人', '交互与视觉设计'],
        ['AI / 算法', '4 人', 'Agent / NLP / 算法', '产品经理', '1 人', '需求与产品管理'],
    ]
    add_table(slide, 0.5, 2.3, 12.3, 3.3, data, col_w=[1.7, 1.0, 3.2, 1.7, 1.0, 3.7], font_size=12)
    add_text(slide, 0.5, 5.85, 12.3, 0.7, [
        {'runs': [{'text': '组织保障：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': '项目管理委员会决策 + 项目经理日常管理 + 技术攻关组专项支持', 'size': 14, 'color': GRAY2}], 'line': 1.4},
        {'runs': [{'text': '团队能力模型：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': 'AI + BI 复合型人才 · 大数据/大模型工程经验 · CMMI5 过程体系训练 · 关键人才知识库沉淀', 'size': 14, 'color': GRAY2}], 'line': 1.4}], wrap=True)
    add_footer(slide, '13 团队', 27)
    return slide


def build_slide_28_external(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '13 团队', '外部资源：生态协同加速')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '成熟第三方资源补齐能力拼图', 'size': 18, 'color': CYAN}])
    cards = [
        ('AI 模型 API', '通义千问 / GLM 等大模型 API', '50 万 / 年', '大模型能力即取即用，聚焦业务层创新'),
        ('云服务', '阿里云 / 华为云基础设施', '300 万 / 年', '弹性扩容，支持大规模私有化交付'),
        ('技术顾问', '架构评审与技术指导', '50 万 / 年', '外部专家视角，降低技术决策风险'),
    ]
    x = 0.5
    for name, sub, val, desc in cards:
        add_panel(slide, x, 2.35, 3.95, 3.3)
        add_gradient_bar(slide, x, 2.35, 3.95, 0.06)
        add_text(slide, x + 0.25, 2.6, 3.5, 0.4, [{'text': name, 'size': 19, 'bold': True, 'align': PP_ALIGN.CENTER}])
        add_text(slide, x + 0.25, 3.05, 3.5, 0.35, [{'text': sub, 'size': 12, 'color': CYAN, 'align': PP_ALIGN.CENTER}])
        add_text(slide, x + 0.25, 3.5, 3.5, 0.6, [{'text': val, 'size': 26, 'bold': True, 'grad': ('00E5FF', 'FF2E9A'), 'align': PP_ALIGN.CENTER}])
        add_text(slide, x + 0.25, 4.25, 3.5, 1.1, [{'text': desc, 'size': 12.5, 'color': GRAY2, 'line': 1.25, 'align': PP_ALIGN.CENTER}], wrap=True)
        x += 4.18
    add_text(slide, 0.5, 6.0, 12.3, 0.5, [
        {'runs': [{'text': '外部资源年预算合计 400 万元，占总预算 16%，杠杆效应显著。',
                   'size': 16, 'bold': True, 'grad': ('7C3AED', '00E5FF')}]}])
    add_footer(slide, '13 团队', 28)
    return slide
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 在 `BUILDERS` 列表末尾追加：

```python
            build_slide_24_cmmi5, build_slide_25_cmmi5_value,
            build_slide_26_engineering, build_slide_27_team, build_slide_28_external,
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 28 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 28
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['CMMI5 质量体系：工程化能力的证明', '90 份', '17 个', '94 份',
           'CMMI5 的商业价值', '工程管理能力：大项目执行保障', '30 人', '12 个',
           '核心团队：30 人全职 + 外部顾问', '外部资源：生态协同加速', '400 万元']:
    assert kw in blob, kw
assert '88 份' not in blob and '93 份' not in blob and '18 个过程域' not in blob
print('VERIFY OK: 28 slides, CMMI5数字修正(90/17/94)到位且无旧值')
PY
```
Expected: `VERIFY OK: 28 slides, CMMI5数字修正(90/17/94)到位且无旧值`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task8 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task8/`

---

### Task 9: 里程碑 + 风险 + 融资 + 结尾（Slides 29–32）

**Files:**
- Modify: `scripts/gen_business_plan.py`

**Interfaces:**
- Consumes: Task 1 辅助函数。

- [ ] **Step 1: 追加四个幻灯片函数**

```python
def build_slide_29_milestones(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '14 实施计划', '里程碑计划：13 个月正式商用')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '2026.08 启动 → 2027.09 GA 发布（按项目章程 8 里程碑）', 'size': 18, 'color': CYAN}])
    milestones = [
        ('M1 项目启动', '2026-08', '团队组建、环境就绪'),
        ('M2 需求冻结', '2026-09', '需求规格签署'),
        ('M3 架构评审', '2026-10', '架构设计通过'),
        ('M4 Alpha 版', '2026-12', '核心引擎可用'),
        ('M5 Beta 版', '2027-03', '5 个 Agent 上线'),
        ('M6 RC 版', '2027-06', '16 模块完整'),
        ('M7 测试优化', '2027-07', '性能/安全测试'),
        ('M8 GA 发布', '2027-09', '正式商用'),
    ]
    x0, y0 = 0.5, 2.35
    for i, (name, tm, desc) in enumerate(milestones):
        x = x0 + (i % 4) * 3.1
        y = y0 + (i // 4) * 1.75
        add_panel(slide, x, y, 2.95, 1.6)
        add_gradient_bar(slide, x, y, 2.95, 0.05)
        add_text(slide, x + 0.2, y + 0.18, 2.6, 0.4, [{'text': name, 'size': 15, 'bold': True}])
        add_text(slide, x + 0.2, y + 0.6, 2.6, 0.4, [{'text': tm, 'size': 14, 'bold': True, 'color': CYAN}])
        add_text(slide, x + 0.2, y + 1.0, 2.6, 0.5, [{'text': desc, 'size': 11.5, 'color': GRAY2, 'line': 1.1}], wrap=True)
    add_text(slide, 0.5, 5.95, 12.3, 0.8, [
        {'runs': [{'text': '四期建设：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': '核心平台（08-12月）→ AI 能力（01-03月）→ 功能完善（04-06月）→ 测试发布（07-09月）',
                   'size': 13, 'color': GRAY2}], 'line': 1.4},
        {'runs': [{'text': '质量目标：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': '核心功能缺陷率 < 0.1%，P1 缺陷修复率 100%，系统可用性 ≥ 99.9%', 'size': 13, 'color': GRAY2}], 'line': 1.4}])
    add_footer(slide, '14 实施计划', 29)
    return slide


def build_slide_30_risks(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '15 风险管控', '风险识别与应对：重大风险可预判')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': 'CMMI5 制度化风险管理，重大风险专项跟踪', 'size': 18, 'color': CYAN}])
    data = [
        ['风险', '等级', '应对策略'],
        ['NL2SQL 准确率不达预期', '高', 'RLHF + 人工标注反馈闭环，渐进式优化'],
        ['AI 幻觉导致分析错误', '高', 'RAG 检索增强 + 结果校验 + 人工确认'],
        ['市场竞争加剧', '中', '差异化定位 AI Agent，快速迭代保持先发'],
        ['项目进度延期', '中', '预留缓冲 + 关键路径管理 + 月度里程碑评审'],
        ['核心人才流失', '中', '知识管理 + 人才梯队 + 激励机制'],
    ]
    add_table(slide, 0.5, 2.3, 12.3, 3.0, data, col_w=[3.4, 1.0, 7.9], font_size=13)
    add_text(slide, 0.5, 5.55, 12.3, 0.5, [
        {'runs': [{'text': '风险管控机制：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': '月度风险评审会议 · 风险登记册全程跟踪 · 高风险项专项升级机制 · 决策分析与供应商评估制度化',
                   'size': 13, 'color': GRAY2}], 'line': 1.4}])
    add_text(slide, 0.5, 6.2, 12.3, 0.5, [
        {'runs': [{'text': '风险矩阵：', 'size': 14, 'bold': True, 'color': CYAN},
                  {'text': '高风险 2 项 · 中风险 3 项 —— 全部具有明确、可执行的应对措施。',
                   'size': 14, 'color': GRAY2}], 'line': 1.4}])
    add_footer(slide, '15 风险管控', 30)
    return slide


def build_slide_31_funding(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '16 融资计划', '融资需求')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '携手投资人，共建 AI BI 未来', 'size': 18, 'color': CYAN}])
    cards = [('融资轮次', 'Pre-A 轮'), ('融资金额', '2,000 万元'), ('出让股权', '10%')]
    x = 0.5
    for lab, val in cards:
        add_panel(slide, x, 2.3, 3.9, 1.55)
        add_text(slide, x, 2.5, 3.9, 0.4, [{'text': lab, 'size': 14, 'color': GRAY, 'align': PP_ALIGN.CENTER}])
        add_text(slide, x, 2.9, 3.9, 0.6, [{'text': val, 'size': 28, 'bold': True, 'grad': ('00E5FF', 'FF2E9A'), 'align': PP_ALIGN.CENTER}])
        x += 4.12
    uses = [
        ('产品研发', 'AI Agent 与核心引擎迭代（60%）'),
        ('市场与销售', '行业标杆客户拓展（20%）'),
        ('人才引进', 'AI + BI 核心团队扩充（15%）'),
        ('运营储备', '持续服务与生态建设（5%）'),
    ]
    add_text(slide, 0.5, 4.15, 12.3, 0.4, [{'text': '资金用途', 'size': 16, 'bold': True, 'color': CYAN}])
    y = 4.6
    for k, v in uses:
        add_panel(slide, 0.5, y, 6.0, 0.42)
        add_text(slide, 0.8, y + 0.05, 1.8, 0.3, [{'text': k, 'size': 12.5, 'bold': True}])
        add_text(slide, 2.6, y + 0.05, 3.9, 0.3, [{'text': v, 'size': 11.5, 'color': GRAY2}])
        y += 0.5
    ret = [
        '首年收入目标 4,800 万元，实现盈利',
        '3 年 NPV 约 6,500 万元，IRR 约 85%',
        '5 年总成本低于所有商业采购方案',
        'CMMI5 体系保障交付确定性，风险可控',
    ]
    add_text(slide, 6.8, 4.15, 6.0, 0.4, [{'text': '投资人回报', 'size': 16, 'bold': True, 'color': CYAN}])
    yy = 4.6
    for item in ret:
        add_text(slide, 6.9, yy, 5.9, 0.35, [{'text': '▪ ' + item, 'size': 12.5, 'color': GRAY2}])
        yy += 0.5
    add_footer(slide, '16 融资计划', 31)
    return slide


def build_slide_32_closing(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_gradient_bar(slide, 0, 0, 13.333, 0.08)
    add_text(slide, 0.8, 1.9, 11.7, 1.0,
             [{'text': '用 AI 让每个企业都拥有数据洞察力', 'size': 40, 'bold': True, 'align': PP_ALIGN.CENTER}])
    add_text(slide, 0.8, 3.0, 11.7, 0.6,
             [{'text': 'SBAI 超级商业智能平台  |  期待与您共建 AI BI 时代', 'size': 20, 'color': CYAN, 'align': PP_ALIGN.CENTER}])
    add_panel(slide, 3.4, 4.0, 6.5, 2.0)
    add_text(slide, 3.7, 4.25, 5.9, 0.4, [{'text': '联系方式', 'size': 16, 'bold': True, 'color': CYAN, 'align': PP_ALIGN.CENTER}])
    add_text(slide, 3.7, 4.8, 5.9, 1.0, [
        {'text': '联系人：[ 姓名 ]   ·  电话：[ 电话 ]', 'size': 14, 'color': GRAY2, 'align': PP_ALIGN.CENTER, 'line': 1.4},
        {'text': '邮箱：[ email ]   ·  官网：[ www.sbai.com ]', 'size': 14, 'color': GRAY2, 'align': PP_ALIGN.CENTER, 'line': 1.4}])
    add_text(slide, 0.8, 6.5, 11.7, 0.4,
             [{'text': '感谢聆听  ·  SBAI 项目组  ·  2026 年 8 月', 'size': 15, 'color': GRAY, 'align': PP_ALIGN.CENTER}])
    add_footer(slide, '16 融资计划', 32)
    return slide
```

- [ ] **Step 2: 注册到 BUILDERS**

Modify: 在 `BUILDERS` 列表末尾追加：

```python
            build_slide_29_milestones, build_slide_30_risks,
            build_slide_31_funding, build_slide_32_closing,
```

- [ ] **Step 3: 运行脚本**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 32 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 4: 回读验证**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 32
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['里程碑计划：13 个月正式商用', 'M8 GA 发布', '2027-09',
           '风险识别与应对：重大风险可预判', '融资需求', 'Pre-A 轮', '2,000 万元', '10%',
           '用 AI 让每个企业都拥有数据洞察力', 'www.sbai.com']:
    assert kw in blob, kw
assert '18 个月正式商用' not in blob
print('VERIFY OK: 32 slides, 里程碑13个月口径与融资占位符在位')
PY
```
Expected: `VERIFY OK: 32 slides, 里程碑13个月口径与融资占位符在位`

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task9 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task9/`

---

### Task 10: 全量终验

**Files:**
- 终验 `scripts/gen_business_plan.py` 与 `Super Business Artificial Intelligence商业计划书_V2.pptx`
- Update: `.superpowers/sdd/sbai-ppt-v2/verify.txt`

**Interfaces:**
- Consumes: 全部 32 页构建函数。

- [ ] **Step 1: 全量文本断言 + 数字修正全覆盖**

Run:
```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 32, len(p.slides)
texts = [sh.text_frame.text for s in p.slides for sh in s.shapes if sh.has_text_frame]
blob = '\n'.join(texts)
must = ['SBAI 超级商业智能平台', 'AI Agent', '亿级数据查询响应 ≤ 5 秒',
        '市场份额 ≥ 8%', '90 份', '17 个', '94 份', '30 人', '4,800 万元',
        '2,500 万元', '约 85%', '约 6,500 万', '1 : 1.92', '60 格', '51 项',
        '33 条', '67 条', '26/26 全过', 'Pre-A 轮', 'www.sbai.com',
        '13 个月正式商用', 'PPT 定稿后 4 天内交付并验证']
for kw in must:
    assert kw in blob, 'MISSING: ' + kw
old = ['88 份', '93 份', '18 个过程域', '亿级数据查询响应 < 3 秒', '50+ 跨职能', '50+ 人', '网格']
for kw in old:
    assert kw not in blob, 'OLD VALUE PRESENT: ' + kw
# 每页非空且含页脚页码
for i, s in enumerate(p.slides, 1):
    st = [sh.text_frame.text for sh in s.shapes if sh.has_text_frame]
    assert any(str(i) in t for t in st), 'page footer missing on slide %d' % i
    assert any(t.strip() for t in st), 'empty slide %d' % i
print('VERIFY ALL PASS: 32 slides, 全部数字修正/进展/占位符/页脚在位')
PY
```
Expected: `VERIFY ALL PASS: 32 slides, 全部数字修正/进展/占位符/页脚在位`

- [ ] **Step 2: 脚本语法与产物结构检查**

Run:
```bash
python3 -m py_compile scripts/gen_business_plan.py && \
python3 - <<'PY'
import zipfile
z = zipfile.ZipFile('Super Business Artificial Intelligence商业计划书_V2.pptx')
names = z.namelist()
assert any(n.startswith('ppt/slides/slide') and n.endswith('.xml') for n in names)
slides = [n for n in names if n.startswith('ppt/slides/slide') and n.endswith('.xml')]
assert len(slides) == 32, len(slides)
print('STRUCTURE OK: 32 slide XML parts')
PY
```
Expected: `STRUCTURE OK: 32 slide XML parts`

- [ ] **Step 3: 视觉抽查（人工）**

提示用户：用 PowerPoint / Keynote / 预览打开 `Super Business Artificial Intelligence商业计划书_V2.pptx`，抽查第 1、10、15、17、24、31 页：霓虹渐变、文字无溢出、表格排版。将发现的问题反馈后修正。

- [ ] **Step 4: 写入终验记录**

Run:
```bash
cat > .superpowers/sdd/sbai-ppt-v2/verify.txt <<'EOF'
SBAI 商业计划书 PPT V2 终验记录 (2026-08-04)
- 32 页全量文本断言通过
- 数字修正：≤5秒/≥8%/90份/17过程域/94份/30人 在位，旧值(88/93/18过程域/<3秒/50+人/网格)无残留
- 里程碑 13 个月口径与融资/联系方式占位符在位
- 脚本 py_compile 通过；pptx 含 32 个 slide XML part
- 人工视觉抽查：待用户执行
EOF
```

- [ ] **Step 5: 快照**

Run: `mkdir -p .superpowers/sdd/sbai-ppt-v2/task10 && cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/sbai-ppt-v2/task10/`

---

## Self-Review

**1. Spec coverage（对照 `docs/superpowers/specs/2026-08-04-sbai-business-plan-ppt-v2-design.md`）：**
- §2 生成方式（脚本+_V2 输出）→ Task 1/10。
- §3 视觉风格（深色霓虹、渐变统计卡、页眉页脚）→ Task 1 辅助函数 + 各 Task 调用。
- §4 32 页结构 → Task 1 封面、Task 2 2-5、Task 3 6-9、Task 4 10-14、Task 5 15-16（新进展页）、Task 6 17-19、Task 7 20-23、Task 8 24-28、Task 9 29-32，页码连续。
- §5 数字修正 → Task 2（≤5秒/≥8%）、Task 4（≤5秒）、Task 5（新数字）、Task 8（90/17/94/30人）、Task 9（13个月）；Task 10 断言旧值无残留。
- §6 口径决策 → Task 7 投资页 18 个月（保留）、Task 9 里程碑 13 个月（分开）、Task 9 融资占位符、Task 5 进展叙事 + 不宣传网格。
- §7 验证 → Task 10。
- §8 涉及文件 → 仅新增脚本 + 产物，未动原文件。

**2. Placeholder scan：** 全部步骤含完整代码与断言，无 "TBD/TODO"；融资占位符为 spec 明确要求的设计内容，非计划占位符。

**3. Type consistency：** 所有任务共用 Task 1 定义的辅助函数签名（`add_text`/`add_panel`/`add_stat_card`/`add_table`/`add_header`/`add_footer`/`add_gradient_bar`/`add_bg`），`BUILDERS` 注册顺序与页码一致；Task 10 断言引用的字符串与各 Task 构建函数内文本一致。
