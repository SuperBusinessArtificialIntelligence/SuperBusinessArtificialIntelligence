# 竞品分析细化（slides 17-19）实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 依据《十大数据分析BI工具功能对比分析.md》完善细化 V2 商业计划书的竞争分析章节：slide 17 竞品矩阵扩到 10 个维度且严格按文件标注，slide 18 差异化定位重写，slide 19 成本对比保留原数字。

**Architecture:** 仅修改 `scripts/gen_business_plan.py` 中 `build_slide_17_competition` / `build_slide_18_positioning` 两个函数的数据与文案（slide 19 无代码改动，仅验证），函数签名、`BUILDERS` 顺序、辅助函数均不变。每任务结束运行脚本重生成 32 页 PPTX，并用 python-pptx 回读断言新数据在位、旧值零命中。

**Tech Stack:** Python 3.14、python-pptx 1.0.2、lxml；微软雅黑字体；深色霓虹视觉风格不变。

## Global Constraints

- **无 git 仓库**：所有 "commit" 步骤一律替换为快照步骤（`cp` 到 `.superpowers/sdd/competitor-refine/taskN/`），供评审对比。
- 输出固定为仓库根目录 `Super Business Artificial Intelligence商业计划书_V2.pptx`；**不得修改** 原 `Super Business Artificial Intelligence商业计划书.pptx`。
- 脚本固定为 `scripts/gen_business_plan.py`；仅用 python-pptx 1.0.2（Python 3.14 自带，无需安装）。
- 视觉常量与辅助函数保持不变；表格底边不超 7.06" footer；字体 微软雅黑。
- **数据权威 = 对比文件**（2026-07）：竞品数据源数（Superset 50+ / DataEase 20+ / 永洪 多种 / 观远 40+ / QuickBI 44+ / Power BI 100+ / Tableau 80+ / Qlik 80+ / FineBI 多种 / SmartBI 多种）；✅/⚠️/❌ 严格按文件标注。
- **SBAI 口径**：SBAI 数据源列 = `100+`（与 slide 2 产品承诺一致）；slide 15 的「50+ 已适配」为现状口径，两者并存不矛盾。
- **叙事转换**：slide 17/18 不得再出现「SBAI 在全部六项关键能力上全面领先」「别人没有 AI」类文案；改为「SBAI 是唯一全维度同时达标」。
- **图表类型不进矩阵**：SBAI 22 种 vs 竞品 40-50+，显弱；以「数据血缘」替代该维度（不出现「图表类型数」行）。
- slide 19 数字**不得改动**（3,000 万 / 2,000 万 / 2,500 万 / 1 : 1.92 / 1,100+ 用户）。
- 页数固定 32，页码与章节连续；slides 1-16 与 20-32 内容零改动。

---

### Task 1: slide 17 竞品矩阵 10 维度重建

**Files:**
- Modify: `scripts/gen_business_plan.py:626-648`（`build_slide_17_competition` 函数整体替换）

**Interfaces:**
- Consumes: 辅助函数 `add_bg`、`add_header`、`add_text`、`add_table`、`add_footer`；常量 `CYAN/GRAY/GRAY2/WHITE`、`PP_ALIGN`（现有，无需改动）。
- Produces: 更新后的 `build_slide_17_competition(prs)`（11 行 × 12 列表格 + 图例 + 新结论文案）。

- [ ] **Step 1: 替换 `build_slide_17_competition` 函数体**

用以下代码整体替换第 626-648 行的函数（其余代码不动）：

```python
def build_slide_17_competition(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '08 竞争分析', '竞品对比矩阵：10 大 BI 工具 vs SBAI')
    add_text(slide, 0.5, 1.55, 12.3, 0.45,
             [{'text': '10 大核心能力维度全面对标', 'size': 18, 'color': CYAN}])
    data = [
        ['能力维度', 'Superset', 'DataEase', '永洪BI', '观远BI', 'QuickBI', 'PowerBI', 'Tableau', 'Qlik', 'FineBI', 'SmartBI', 'SBAI'],
        ['数据源数', '50+', '20+', '多种', '40+', '44+', '100+', '80+', '80+', '多种', '多种', '100+'],
        ['私有化部署', '✅', '✅', '✅', '✅', '❌', '✅', '✅', '✅', '✅', '✅', '✅'],
        ['ETL 引擎', '❌', '⚠️', '✅', '✅', '✅', '✅', '✅', '✅', '✅', '✅', '✅'],
        ['大屏支持', '❌', '✅', '✅', '✅', '✅', '⚠️', '⚠️', '⚠️', '✅', '✅', '✅'],
        ['数据血缘', '❌', '✅', '⚠️', '✅', '⚠️', '⚠️', '⚠️', '⚠️', '✅', '✅', '✅'],
        ['NL2SQL', '❌', '✅', '✅', '✅', '✅', '✅', '✅', '✅', '✅', '✅', '✅'],
        ['AI Agent', '❌', '❌', '⚠️', '✅', '✅', '✅', '✅', '⚠️', '⚠️', '✅', '✅'],
        ['预测分析', '❌', '❌', '⚠️', '⚠️', '⚠️', '✅', '✅', '⚠️', '⚠️', '✅', '✅'],
        ['指标中心', '❌', '❌', '⚠️', '✅', '⚠️', '⚠️', '⚠️', '⚠️', '✅', '✅', '✅'],
        ['信创支持', '⚠️', '✅', '✅', '✅', '✅', '❌', '❌', '⚠️', '✅', '✅', '✅'],
    ]
    add_table(slide, 0.4, 2.1, 12.5, 4.0, data,
              col_w=[1.25, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 0.95, 1.25],
              font_size=10)
    add_text(slide, 0.5, 6.15, 12.3, 0.32,
             [{'text': '✅ 完全支持    ⚠️ 部分支持    ❌ 不支持', 'size': 13, 'color': GRAY}])
    add_text(slide, 0.5, 6.5, 12.3, 0.5, [
        {'runs': [{'text': 'SBAI 是唯一同时具备 100+ 数据源、全栈 AI（NL2SQL + Agent + 预测分析）、指标中心与信创合规的「全能型」平台',
                   'size': 14, 'bold': True, 'grad': ('00E5FF', 'FF2E9A')}]}])
    add_footer(slide, '08 竞争分析', 17)
    return slide
```

- [ ] **Step 2: 运行脚本重新生成**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 32 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 3: 回读验证 slide 17**

```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 32
tbl = [sh for sh in p.slides[16].shapes if sh.has_table][0].table
assert len(tbl.rows) == 11 and len(tbl.columns) == 12
rows = [[c.text for c in r.cells] for r in tbl.rows]
labels = [r[0] for r in rows]
assert labels == ['能力维度', '数据源数', '私有化部署', 'ETL 引擎', '大屏支持', '数据血缘',
                  'NL2SQL', 'AI Agent', '预测分析', '指标中心', '信创支持'], labels
ds = rows[1]
assert ds == ['数据源数', '50+', '20+', '多种', '40+', '44+', '100+', '80+', '80+', '多种', '多种', '100+'], ds
texts = [sh.text_frame.text for sh in p.slides[16].shapes if sh.has_text_frame]
blob = '\n'.join(texts)
assert 'SBAI 是唯一同时具备' in blob
for old in ['六项', '30+', '六个关键能力']:
    assert old not in blob, old
print('VERIFY OK: 17 10维度矩阵, 11x12, 数据源数按文件, 旧值零命中')
PY
```

Expected: `VERIFY OK: 17 10维度矩阵, 11x12, 数据源数按文件, 旧值零命中`

- [ ] **Step 4: 快照**

```bash
mkdir -p .superpowers/sdd/competitor-refine/task1
cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/competitor-refine/task1/
echo snapshot done
```

---

### Task 2: slide 18 差异化定位重写

**Files:**
- Modify: `scripts/gen_business_plan.py:651-690`（`build_slide_18_positioning` 函数整体替换）

**Interfaces:**
- Consumes: 辅助函数 `add_bg`、`add_header`、`add_text`、`add_panel`、`add_gradient_bar`、`add_footer`；常量 `CYAN/GRAY/GRAY2/WHITE`、`PP_ALIGN`（现有）。
- Produces: 更新后的 `build_slide_18_positioning(prs)`（三阵营内容按对比文件「综合评价」重写，底部金句改为「分析体验 + 本土化合规 + 全栈智能」）。

- [ ] **Step 1: 替换 `build_slide_18_positioning` 函数体**

用以下代码整体替换第 651-690 行的函数（其余代码不动）：

```python
def build_slide_18_positioning(prs):
    slide = prs.slides.add_slide(prs.slide_layouts[6])
    add_bg(slide)
    add_header(slide, '08 竞争分析', '差异化定位：SBAI 的护城河')
    add_text(slide, 0.5, 1.6, 12.3, 0.5,
             [{'text': '对标三大阵营，SBAI 以「深度 + 合规 + 性价比」取胜', 'size': 18, 'color': CYAN}])
    groups = [
        ('国际厂商', 'Tableau / Power BI',
         [('优势', '可视化顶尖、交互体验最好 / Copilot、微软生态'),
          ('短板', '价格昂贵、中国式报表弱、信创不支持、中文 NLP 弱'),
          ('SBAI 对策', '同等分析能力 + 中文语义 NL2SQL + 信创合规')], '00E5FF'),
        ('国内头部', 'FineBI / 永洪 / 观远',
         [('优势', '本土化好、信创支持、指标中心'),
          ('短板', 'AI 深度不足、数据源覆盖有限'),
          ('SBAI 对策', '全栈 AI 内核（NL2SQL + Agent + 预测）形成代际差异')], '7C3AED'),
        ('开源工具', 'Superset / DataEase',
         [('优势', '免费、部署灵活'),
          ('短板', '无 ETL/AI、企业级能力缺失、需自建运维'),
          ('SBAI 对策', '企业级 + AI 完整覆盖，2,500 万自建')], 'FF2E9A'),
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
                  {'text': '国际厂商的分析体验', 'size': 18, 'bold': True, 'grad': ('00E5FF', '7C3AED')},
                  {'text': ' + ', 'size': 18, 'bold': True},
                  {'text': '国内厂商的本土化合规', 'size': 18, 'bold': True, 'grad': ('7C3AED', 'FF2E9A')},
                  {'text': ' + ', 'size': 18, 'bold': True},
                  {'text': 'AI 时代的全栈智能', 'size': 18, 'bold': True, 'grad': ('FF2E9A', '00E5FF')}], 'line': 1.3}])
    add_footer(slide, '08 竞争分析', 18)
    return slide
```

- [ ] **Step 2: 运行脚本重新生成**

Run: `python3 scripts/gen_business_plan.py`
Expected: `Saved 32 slides -> Super Business Artificial Intelligence商业计划书_V2.pptx`

- [ ] **Step 3: 回读验证 slide 18**

```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 32
texts = [sh.text_frame.text for sh in p.slides[17].shapes if sh.has_text_frame]
blob = '\n'.join(texts)
for kw in ['可视化顶尖', '中国式报表弱', '中文 NLP 弱', 'AI 深度不足', '代际差异',
           '无 ETL/AI', '国际厂商的分析体验', '国内厂商的本土化合规', 'AI 时代的全栈智能']:
    assert kw in blob, kw
for old in ['国际厂商的分析能力', '主动洞察', '产品成熟', '数据安全隐患']:
    assert old not in blob, old
print('VERIFY OK: 18 三阵营按文件重写, 金句新文案在位, 旧文案零命中')
PY
```

Expected: `VERIFY OK: 18 三阵营按文件重写, 金句新文案在位, 旧文案零命中`

- [ ] **Step 4: 快照**

```bash
mkdir -p .superpowers/sdd/competitor-refine/task2
cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/competitor-refine/task2/
echo snapshot done
```

---

### Task 3: slide 19 保持 + 全量终验

**Files:**
- Modify: 无代码改动（slide 19 数字已符合 spec，验证即可）
- Verify: `Super Business Artificial Intelligence商业计划书_V2.pptx`

**Interfaces:**
- Consumes: Task 1、Task 2 产出（slides 17/18 已更新）；slides 1-16、19-32 原样。
- Produces: 终验通过的 32 页 `Super Business Artificial Intelligence商业计划书_V2.pptx`。

- [ ] **Step 1: 全量终验脚本**

```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
assert len(p.slides) == 32
def slide_text(i):
    parts = []
    for sh in p.slides[i].shapes:
        if sh.has_text_frame:
            parts.append(sh.text_frame.text)
        if sh.has_table:
            for r in sh.table.rows:
                parts.extend(c.text for c in r.cells)
    return '\n'.join(parts)
s17, s18, s19 = slide_text(16), slide_text(17), slide_text(18)
# slide 17：新维度与数据源数按文件，SBAI=100+
for kw in ['数据血缘', '私有化部署', '预测分析', '100+', '44+', '20+']:
    assert kw in s17, kw
# slide 18：新叙事
for kw in ['全栈 AI', '信创合规', 'FineBI / 永洪 / 观远']:
    assert kw in s18, kw
# slide 19：数字零改动
for kw in ['3,000 万元', '2,000 万元', '2,500 万元', '1 : 1.92', '1,100+']:
    assert kw in s19, kw
# 全局禁词：旧叙事不再出现
allblob = '\n'.join(slide_text(i) for i in range(32))
for old in ['六个关键能力', '六项', 'SBAI 在全部六项']:
    assert old not in allblob, old
# 其余页面抽样无回归（数字与标签为独立文本框，分开断言）
s15 = slide_text(14)
assert '50+' in s15 and '数据源类型' in s15         # slide 15 现状口径保留
assert '100+ 数据源' in slide_text(1)              # slide 2 承诺口径保留
assert '30 人 × 18 个月' in slide_text(21)         # slide 22 投资页保留
assert '13 个月正式商用' in slide_text(28)         # slide 29 里程碑保留
print('VERIFY ALL PASS: 32 slides, slides17-19 按文件细化, 其余页面零回归, 禁词零命中')
PY
```

Expected: `VERIFY ALL PASS: 32 slides, slides17-19 按文件细化, 其余页面零回归, 禁词零命中`

- [ ] **Step 2: 几何抽查（表格不超 footer）**

```bash
python3 - <<'PY'
from pptx import Presentation
p = Presentation('Super Business Artificial Intelligence商业计划书_V2.pptx')
for i in (16, 17, 18):
    # 排除全页背景 Rectangle（shape_type==1 且铺满画布）与 footer 文本框（top==7.06）
    mx = 0
    for sh in p.slides[i].shapes:
        top = sh.top / 914400
        if sh.shape_type == 1 and top == 0:      # 全页背景
            continue
        if top >= 7.06:                          # footer
            continue
        mx = max(mx, (sh.top + sh.height) / 914400)
    print('slide %d content max bottom = %.2f in' % (i + 1, mx))
    assert mx < 7.06, 'over footer'
PY
```

Expected: slide 17/18/19 最大元素底边均 < 7.06"（footer 所在 y）。

- [ ] **Step 3: 快照**

```bash
mkdir -p .superpowers/sdd/competitor-refine/task3
cp scripts/gen_business_plan.py "Super Business Artificial Intelligence商业计划书_V2.pptx" .superpowers/sdd/competitor-refine/task3/
echo snapshot done
```
