# 信创交付包（xinchuang/）— 设计

> 面向政企招投标，将《信创适配测试清单》三份同源交付物（MD / XLSX / JSON）所引用的文件按类准备齐全，形成自包含的信创交付包，供现场适配测试与招投标复用。

## 1. 目标与范围

在仓库根新建统一目录 `xinchuang/`，按清单引用分类准备全部文件：

- **deploy/** — 部署物（后端 jar、前端 dist、DB 脚本、nginx 配置、Docker 构建物、SBOM）
- **evidence/** — 51 个测试项逐项取证骨架（每项一目录 + README）
- **docs/** — 清单与用例库副本，交付包自包含
- **根文档** — README.md（目录说明）+ 部署手册

不修改清单/用例库原文件内容；副本用于交付包自包含。原三份交付物（`docs/信创适配测试清单.md/.xlsx`、`docs/xinchuang-test-cases.json`）保持为唯一权威源。

## 2. 目录结构

```
xinchuang/
├── README.md                       # 根说明：目录结构、文件用途、与清单/用例库对应、现场使用法
├── 部署手册.md                     # 二进制 + 容器双路径启动、nginx 说明、DB 迁移顺序
├── docs/                           # 清单与用例库副本（自包含）
│   ├── 信创适配测试清单.md
│   ├── 信创适配测试清单.xlsx
│   └── xinchuang-test-cases.json
├── deploy/                         # 部署物
│   ├── backend/
│   │   └── sbai-ai-startup-1.0.0.jar   # mvn package 构建 fat-jar 后复制
│   ├── frontend/                   # dist 全量复制（约 28M）
│   ├── db/mysql/
│   │   ├── schema.sql
│   │   └── migration_*.sql         # 3 个迁移脚本
│   ├── nginx/nginx.conf            # 新增：/api 反代 8080 + / 静态→dist
│   ├── docker/                     # 新增
│   │   ├── backend.Dockerfile      # jar → 镜像
│   │   ├── frontend.Dockerfile     # dist → nginx 镜像
│   │   └── docker-compose.yml      # 后端 + 前端
│   └── sbom/                       # L6-001 直接可交
│       ├── backend-deps.csv        # pom.xml 依赖导出
│       └── frontend-deps.csv       # package.json 依赖导出
└── evidence/                       # 测试证据骨架
    ├── L1-001/README.md … L6-004/README.md   # 51 项，每项说明取证内容
```

## 3. 各组成部分规格

### 3.1 deploy/backend

执行 `mvn -DskipTests package`（工作目录 `sbai-ai-startup/`）构建 fat-jar，产物 `target/sbai-ai-startup-1.0.0.jar` 复制到 `xinchuang/deploy/backend/`。验证：`java -jar` 可正常启动（`sbai.demo-data.enabled=false` 默认态）。

### 3.2 deploy/frontend

复制 `sbai-vue-startup/dist/` 全量（含 assets/demo/layout/index.html/favicon 等）到 `xinchuang/deploy/frontend/`。

### 3.3 deploy/db/mysql

复制 `sbai-ai-startup/src/main/resources/db/mysql/` 下 `schema.sql` 与全部 `migration_*.sql`（当前 3 个：migration_002_connector_types.sql、migration_003_report_templates.sql、migration_ds_type_url_template.sql；demo_data.sql 为演示数据不入部署 DB 脚本）。

### 3.4 deploy/nginx/nginx.conf

新增一份 nginx 配置：`server` 块监听 80；`location /api/` 反代到后端 8080；`location /` 静态指向 dist 目录；含 gzip、安全响应头注释占位（HTTPS/安全头为清单 R-S-002 待建设项目，不实现仅注释）。验证：nginx 存在时 `nginx -t` 语法检查（不存在则跳过，记录于报告）。

### 3.5 deploy/docker

- `backend.Dockerfile`：多阶段或单阶段，基础镜像 `eclipse-temurin:21-jre`（或毕昇/国产 JDK 占位注释），复制 jar，`ENTRYPOINT ["java","-jar","/app/sbai-ai-startup-1.0.0.jar"]`。
- `frontend.Dockerfile`：`nginx:1.27-alpine`（或国产镜像占位注释），复制 dist 到 `/usr/share/nginx/html`，复制 nginx.conf 到 `/etc/nginx/conf.d/default.conf`（含 /api 反代配置）。
- `docker-compose.yml`：两个服务 `backend`（8080 映射）+ `frontend`（80 映射，依赖 backend），共享网络；backend 环境变量含 DB 连接占位。

### 3.6 deploy/sbom

用 Python 脚本解析生成：
- `backend-deps.csv`：列 `groupId,artifactId,version,scope`——从 `pom.xml` 提取（含 `<dependencyManagement>` 可解析的版本；直接列出 pom 声明的 dependencies，版本取自 pom 或父 POM 显式值；无法解析的版本标 `TBD`）。
- `frontend-deps.csv`：列 `name,version`——从 `package.json` dependencies 与 devDependencies 合并导出。
- 验证：两 CSV 行数 ≥ 1，header 正确。

### 3.7 evidence/

51 个测试项（L1-001…L6-004）各建一目录，每目录含 README.md。README 模板包含：对应测试项编号/名称/层级、关联用例 ID、建议取证内容清单（截图/日志/录像/命令输出）、文件命名约定（`{编号}_{用例ID}.png`、`{编号}_screenshot.png` 等）、填写状态说明。目录清单来源：`docs/信创适配测试清单.md` 分层表中 51 行编号。

### 3.8 根文档

- `README.md`：交付包目录树、每个目录/文件用途、与清单/用例库的对应关系、现场测试使用步骤、维护说明（重建命令）。
- `部署手册.md`：二进制路径（jar + nginx 指向 dist）+ 容器路径（docker compose）双部署步骤；DB 迁移顺序（schema.sql → migration_*.sql 按文件名序）；环境变量说明；健康检查与日志查看。

## 4. 一致性要求

- evidence 目录数 = 51，编号集合 == 清单分层表 51 行编号集合。
- deploy 物与清单「二、技术栈映射」引用一致（jar、dist、mysql 驱动、nginx 反代、docker 双形态）。
- docs 副本与权威源 `docs/` 下三文件字节一致（复制而非改写）。
- 原三份权威交付物零改动。

## 5. 验证门

1. `xinchuang/` 目录树齐全（deploy/docs/evidence + 根文档）。
2. jar 存在且可启动（`java -jar` 后 `Started SbaiApplication`，随后停止）。
3. dist 复制完整（与源 `du -sh` 一致或文件数一致）。
4. nginx.conf 存在；`nginx -t` 通过（如本机有 nginx）。
5. docker 三文件存在；`docker compose config` 通过（如本机有 docker）。
6. sbom 两 CSV 非空且 header 正确。
7. evidence 恰 51 目录，编号与清单一致。
8. docs 副本三文件与权威源字节一致。
9. 权威源 `docs/信创适配测试清单.md`、`docs/信创适配测试清单.xlsx`、`docs/xinchuang-test-cases.json` 未改动（记录 mtime/hash 前后对比）。

## 6. 非目标

- 不实测运行 60 格覆盖矩阵（现场测试另行执行，本交付包只准备骨架与部署物）。
- 不编写第三方测评/证书申请材料（属清单「四、信创认证要求」后续 R-* 任务）。
- 不实现 HTTPS/国密（清单 R-S-002/007 待建设项目，仅注释占位）。
- 不修改业务代码、清单、用例库。
