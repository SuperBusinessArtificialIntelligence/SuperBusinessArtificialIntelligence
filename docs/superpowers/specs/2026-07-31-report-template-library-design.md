# Report Template Library — Design

Date: 2026-07-31
Status: Approved (design), pending implementation plan

## Goal

Replace the hardcoded report template panel on `/reports/edit/new` with a
complete template library: templates persisted in the backend (system presets +
personal templates), category filter + search, real-content mini previews,
selection state, and one-click apply of the full page configuration.

## Current State (as-is)

- `src/views/reports/Editor.vue` left panel (`col-span-2`): 6 hardcoded
  templates (`id`, English `name`, `gradient`). Clicking only sets the title and
  a hardcoded HTML preset. No selection state, no i18n, no backend persistence.
- Layout grid is `2/7/3` (`lg:col-span-2/7/3`).
- `ReportDao.insert()` does not return the generated id (no `KeyHolder`) and
  stores `tenant_id` as NULL, so report save redirects to `/reports/edit/null`
  and reports never appear in the list (same latent bug class as Chart/Dashboard,
  already fixed there).

## Design

### 1. Backend data model and seed

New table `t_report_template` in `db/mysql/migration_003_report_templates.sql`,
following the existing idempotent `migration_002_connector_types.sql` pattern
(`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`):

| Column | Type | Notes |
|---|---|---|
| id | BIGINT AUTO_INCREMENT PK | |
| tenant_id | BIGINT DEFAULT 1 | personal templates isolated by tenant |
| category | VARCHAR(64) | finance/sales/marketing/hr/ops/general |
| name_key | VARCHAR(128) | locale key for system templates; NULL for personal |
| name | VARCHAR(128) | display name (user input for personal templates) |
| content_html | MEDIUMTEXT | semantic HTML, no inline styles (avoids `;` in the naive SchemaInitializer split) |
| style_template | VARCHAR(32) DEFAULT 'Professional' | |
| page_size | VARCHAR(16) DEFAULT 'A4' | |
| orientation | VARCHAR(16) DEFAULT 'Portrait' | |
| margin_top/bottom/left/right | INT | 25/25/20/20 defaults |
| header_text | VARCHAR(256) | |
| footer_text | VARCHAR(256) | |
| is_system | TINYINT | 1 = system preset, 0 = personal |
| created_by / created_at / updated_at / deleted | | standard audit columns |

Seed: 6 categories × 2–3 templates = 12–15 system templates. Content is
language-neutral placeholder HTML.

`SchemaInitializer` enhancement: after `schema.sql`, execute `db/mysql/migration_*.sql`
files in sorted order, all idempotent (CREATE IF NOT EXISTS / INSERT IGNORE), so
migrations apply automatically on startup.

`ReportTemplateDao.insert` uses `GeneratedKeyHolder` + `RETURN_GENERATED_KEYS`
and defaults `tenant_id` to 1 (never repeat the Chart/Dashboard bug class).

### 2. Backend API

`ReportTemplateController`, `@RequestMapping("/api/v1/report-templates")`:

- `GET /` — list system templates + current user's personal templates,
  filters: `category` (optional), `search` (optional, name LIKE). Ordered
  `is_system DESC, id DESC`.
- `POST /` — save current report as personal template (`is_system=0`,
  `tenant_id` default 1), returns entity with id.
- `DELETE /{id}` — personal templates only; `is_system=1` → `BusinessException`
  (400).

Files: `ReportTemplate` entity, `ReportTemplateDao` (query/insert/soft-delete),
`ReportTemplateService` (category/search filtering, system-protection),
`ReportTemplateController`. Copies the existing Report module conventions.

### 3. Frontend left-panel redesign (`Editor.vue`)

Grid `grid-cols-12` changes from `2/7/3` to `3/6/3`.

Left panel (`lg:col-span-3`):

1. Header row: panel title + 另存为模板 button.
2. Tab switch 系统模板 / 我的模板 via `SelectButton` (avoids the deprecated
   TabView component).
3. Category filter (6 chips, "all" included) + `InputText` search by name.
4. Template card grid (2 columns):
   - A4-ratio mini preview: `aspect-[210/297]` container, overflow hidden,
     inner div rendered at A4 width via `v-html`, `transform: scale` to fit,
     `pointer-events: none`.
   - Card footer: template name + category badge.
   - Selected state: primary border + check icon.
   - Personal templates: delete button on hover with confirm dialog.

Clicking a card applies the full config: `content_html` → editor content,
style/page/margins/header/footer → right settings panel, title → template name.
If the editor already has non-empty content differing from the template, confirm
before overwriting.

Data flow: fetch `GET /report-templates` once on mount; filter client-side by
tab/category/search. Refresh list after save-as-template / delete.

### 4. i18n (5 locales: en/ja/ko/zh-TW/zh)

New keys, alphabetically sorted, `ensure_ascii=False`:
- Template names: `reports.tplFinanceSummary` etc. (12–15 keys) + 6 category
  keys `reports.tplCategoryFinance` etc.
- UI: `templateLibrary`, `systemTemplates`, `myTemplates`, `searchTemplates`,
  `saveAsTemplate`, `templateName`, `selectCategory`, `templateSaved/Msg`,
  `templateDeleted/Msg`, `templateDeleteFailed/Msg`, `templateDeleteConfirm`,
  `applyTemplateConfirm`, `templateEmpty`, `templateLoadFailed/Msg`,
  `tplCategoryAll`.

Personal template names are stored as user input (not localized).

### 5. Related bug fix

`ReportDao.insert()` → `GeneratedKeyHolder` + `RETURN_GENERATED_KEYS`, default
`tenant_id` to 1. Fixes report save redirect (`/reports/edit/<real id>`) and
visibility in the report list.

## Verification Gates

- Backend: `mvn -q compile`, restart, API checks: GET returns 12–15 seeded
  templates across categories; POST returns id; DELETE works for personal,
  rejected (400) for system.
- Frontend: `npx vite build` (chunk-size warnings only); locale script checks
  5-language key alignment, alphabetical order, no nulls.
- Report save chain: POST `/reports` returns real id; GET list shows it.
- Manual browser checklist (panel, apply, save-as-template, delete) deferred to
  the user, per project convention.
