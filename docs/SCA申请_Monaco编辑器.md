# SCA 申请：Monaco Editor（SQL 编辑器）

| 项 | 内容 |
|----|------|
| 申请事项 | 新增前端依赖 `monaco-editor`（SQL Lab 编辑器升级） |
| 申请人 | SBAI 前端组 |
| 日期 | 2026-12-12 |
| 状态 | 待 SCA 评审（未通过前按 P4-C 口径不引入，代码走适配层预留） |

## 1. 依赖清单（建议锁定版本）

| 包 | 版本 | 许可证 | 用途 |
|----|------|--------|------|
| monaco-editor | 0.52.x（申请时最新稳定） | MIT | SQL Lab 代码编辑器：语法高亮 / 补全 / 多光标 / 查找替换 |
| vite-plugin-monaco-editor（或自写 worker 引入） | 可选 | MIT | Vite 构建 worker 支持；可用原生 `new Worker` 方案替代（零新增） |

> 传递依赖：monaco-editor 无运行时传递依赖（自包含）。构建期仅上述一项。

## 2. 供应链与合规评估

- **来源**：npm 内网镜像（团队规范：外部依赖走内网镜像；禁止 CDN/公网加载，编辑器资源自托管打包进 dist）；
- **许可证**：MIT（兼容 Apache 2.0 商业双轨）；许可证文本随 SBOM 归档；
- **体积影响**：worker + css + 主包约 2–4MB（按需语言：仅引入 `sql` + 基础编辑器，禁用全部 languages 推荐按需裁剪），gzip 后对 SQL Lab 懒加载分包，不影响首屏；
- **SBOM 条目**：
  ```json
  { "name": "monaco-editor", "version": "0.52.x", "license": "MIT", "purl": "pkg:npm/monaco-editor@0.52.x", "scope": "runtime-frontend", "usage": "sqllab-editor", "approvedBy": "SCA-<编号>" }
  ```
- **已知风险**：无 CVE 高危记录（申请时点复查）；XSS 面仅限编辑器本地渲染，不涉及服务端。

## 3. 接入方案（过审后执行，当前代码已预留接口）

- 适配层：`src/utils/sqlEditor.js`——`monacoAvailable()` 探测 `window.__SBAI_SQL_EDITOR__`；
- 过审后：新增 `src/utils/monacoLoader.js`（动态 import('monaco-editor')，设置 SQL 语言、只读校验不走编辑器层），注册到 `window.__SBAI_SQL_EDITOR__`，`SqlLab.vue` 与 DatasetService 的 SQL 文本域自动升级；
- **回滚**：移除注册即回落现有 Textarea 增强版（Tab/Ctrl+/ 格式化），零业务影响。

## 4. 过审前的过渡实现（本轮已落地，零依赖）

- Tab / Shift+Tab 缩进与反缩进；
- Ctrl+/ 行注释开关（`--`）；
- Ctrl+Enter / F5 运行；
- F5/按钮共用服务端正则格式化（已有）。

## 5. 评审清单（SCA 填写）

1. 包名/版本/哈希：`monaco-editor@0.52.x`（npm sha512 由申请人归档）；
2. 许可证：MIT ✅；
3. 依赖树深度：0（自包含）✅；
4. CVE 扫描：申请时点无高危 ✅；
5. 网络行为：无运行时外联（资源自托管）✅；
6. 弃用/维护状态：微软官方维护（VS Code 内核）✅；
7. 交付影响：仅前端 SQL Lab 分包，无后端/数据面影响 ✅。
