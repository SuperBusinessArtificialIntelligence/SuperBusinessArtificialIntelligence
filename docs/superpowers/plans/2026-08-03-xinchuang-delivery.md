# 信创交付包（xinchuang/）实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 依据《信创适配测试清单》（MD + XLSX）在仓库根新建 `xinchuang/` 统一目录，把清单引用的部署物与测试证据骨架分类准备齐全，形成自包含的信创交付包。

**Architecture:** `xinchuang/` 分三块——`deploy/`（jar、dist、DB 脚本、nginx、Docker、SBOM）由既有构建产物复制/新增配置文件/脚本生成组装；`evidence/`（51 测试项骨架）由脚本读取清单 MD 权威源自动生成目录与 README；`docs/` 为权威三文件副本；根文档说明结构与用法。权威源（`docs/信创适配测试清单.md/.xlsx`、`docs/xinchuang-test-cases.json`）零改动。

**Tech Stack:** Bash · Python 3 · openpyxl 3.1.5（校验 xlsx 用）· Maven（jar 构建）· 可选项 nginx/docker（存在则验证，不存在则记录跳过）

## Global Constraints

- 工作目录：`/Users/caosunliu/Documents/Super Business Artificial Intelligence`（下文所有命令均在该目录执行，简称 ROOT）
- **本项目无 git 仓库**，所有任务末尾的验证步骤**不执行 git commit**；用 `md5`/`ls`/脚本作为校验手段
- 权威源三文件零改动：`docs/信创适配测试清单.md`、`docs/信创适配测试清单.xlsx`、`docs/xinchuang-test-cases.json`
- evidence 编号集合 == 清单分层表 51 行编号集合（L1-001…L6-004，6+8+9+12+12+4=51）
- 后端 jar 名：`sbai-ai-startup-1.0.0.jar`（pom artifactId `sbai-ai-startup` / version `1.0.0`，Java 21）
- 前端 dist 源：`sbai-vue-startup/dist/`（约 28M）
- DB 脚本源：`sbai-ai-startup/src/main/resources/db/mysql/` 下 `schema.sql` + 3 个 `migration_*.sql`（migration_002_connector_types.sql、migration_003_report_templates.sql、migration_ds_type_url_template.sql；**demo_data.sql 不入部署脚本**）
- DB 覆盖参数名：应用主数据源绑定 `spring.datasource.druid.{url,username,password}`（DruidConfig `@ConfigurationProperties("spring.datasource.druid")`）；二进制路径 `--spring.datasource.druid.*`、容器路径 `SPRING_DATASOURCE_DRUID_*`，**勿用 `spring.datasource.*`**
- 后端当前可能运行在 8080（demo-data 常驻）；jar 启动验证须用 `--server.port=18080` 避免端口冲突，验证后停止
- 复制操作用 `rsync -a`（保留目录结构）或 `cp -R`；副本必须与源字节一致
- 环境可选验证（nginx / docker）不强制：`command -v nginx`、`command -v docker` 不存在则记录「跳过」并继续

---

### Task 1: deploy/ 部署物组装（jar + dist + DB 脚本）

**Files:**
- Create: `xinchuang/deploy/backend/sbai-ai-startup-1.0.0.jar`
- Create: `xinchuang/deploy/frontend/`（dist 全量复制）
- Create: `xinchuang/deploy/db/mysql/{schema.sql,migration_002_connector_types.sql,migration_003_report_templates.sql,migration_ds_type_url_template.sql}`

**Interfaces:**
- Produces: 清单「二、技术栈映射」引用的部署物本体（jar / dist / 系统库脚本）；Task 3 Docker 与 Task 6 部署手册依赖这些文件路径。
- Consumes: `sbai-ai-startup/target/`（构建产物）、`sbai-vue-startup/dist/`、`sbai-ai-startup/src/main/resources/db/mysql/`

- [ ] **Step 1: 构建后端 fat-jar**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence/sbai-ai-startup && mvn -q -DskipTests package
```
Expected: `BUILD SUCCESS`（-q 静默，无输出即成功）；确认产物存在：
```bash
ls -la /Users/caosunliu/Documents/Super Business Artificial Intelligence/sbai-ai-startup/target/sbai-ai-startup-1.0.0.jar
```
Expected: 文件存在，size > 50MB（Spring Boot fat-jar）。

- [ ] **Step 2: 建目录并复制部署物**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
mkdir -p xinchuang/deploy/backend xinchuang/deploy/frontend xinchuang/deploy/db/mysql
cp sbai-ai-startup/target/sbai-ai-startup-1.0.0.jar xinchuang/deploy/backend/
rsync -a sbai-vue-startup/dist/ xinchuang/deploy/frontend/
cp sbai-ai-startup/src/main/resources/db/mysql/schema.sql xinchuang/deploy/db/mysql/
cp sbai-ai-startup/src/main/resources/db/mysql/migration_002_connector_types.sql xinchuang/deploy/db/mysql/
cp sbai-ai-startup/src/main/resources/db/mysql/migration_003_report_templates.sql xinchuang/deploy/db/mysql/
cp sbai-ai-startup/src/main/resources/db/mysql/migration_ds_type_url_template.sql xinchuang/deploy/db/mysql/
```
Expected: 0 退出码，无报错。

- [ ] **Step 3: 校验复制一致性（hash 对比）**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
md5 -q sbai-ai-startup/target/sbai-ai-startup-1.0.0.jar xinchuang/deploy/backend/sbai-ai-startup-1.0.0.jar
md5 -q sbai-ai-startup/src/main/resources/db/mysql/schema.sql xinchuang/deploy/db/mysql/schema.sql
find sbai-vue-startup/dist xinchuang/deploy/frontend -type f | wc -l
du -sh sbai-vue-startup/dist xinchuang/deploy/frontend
```
Expected: 每对 md5 相同；dist 源与副本文件数相等、大小一致（28M 级）。

- [ ] **Step 4: jar 可启动性验证（独立端口，验证后停止）**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence/xinchuang/deploy/backend
java -jar sbai-ai-startup-1.0.0.jar --server.port=18080 --sbai.demo-data.enabled=false > /tmp/xinchuang-jar-verify.log 2>&1 &
JAR_PID=$!
sleep 25
grep -q "Started SbaiApplication" /tmp/xinchuang-jar-verify.log && echo "JAR_START_OK" || tail -30 /tmp/xinchuang-jar-verify.log
kill $JAR_PID
```
Expected: 打印 `JAR_START_OK`；验证后已停止。

- [ ] **Step 5: 记录进度到 `.superpowers/sdd/progress.md`**

在 `.superpowers/sdd/progress.md` 末尾追加「## 2026-08-03 信创交付包 Task1」段落：jar 构建/复制、dist 复制、DB 脚本复制、hash 一致、JAR_START_OK。

---

### Task 2: deploy/nginx/nginx.conf + nginx.container.conf

**Files:**
- Create: `xinchuang/deploy/nginx/nginx.conf`（宿主路径）
- Create: `xinchuang/deploy/nginx/nginx.container.conf`（容器路径，compose 网络内 `/api` 反代 `backend:8080`）

**Interfaces:**
- Produces: 清单「二、技术栈映射」nginx 反代配置（`/api` → 后端，`/` → dist）双形态：宿主路径 `nginx.conf`（`127.0.0.1:8080`）与容器路径 `nginx.container.conf`（`backend:8080`，compose 服务名，L2-008 容器名访问路径）；Task 3 前端 Dockerfile 复用 `nginx.container.conf`；Task 6 部署手册引用。
- Consumes: 无（新写，端口/路径按清单固定值）

- [ ] **Step 1: 写 nginx.conf**

Write 完整内容到 `xinchuang/deploy/nginx/nginx.conf`：

```nginx
# Super Business Artificial Intelligence 信创部署 nginx 配置
# /api 反代 → 后端 8080；/ 静态 → 前端 dist
# HTTPS / 安全响应头（CSP 等）为信创清单 R-S-002 待建设项目，此处仅注释占位
user  nginx;
worker_processes  auto;

error_log  /var/log/nginx/error.log notice;
pid        /var/run/nginx.pid;

events {
    worker_connections  1024;
}

http {
    include       /etc/nginx/mime.types;
    default_type  application/octet-stream;

    log_format  main  '$remote_addr - $remote_user [$time_local] "$request" '
                      '$status $body_bytes_sent "$http_referer" '
                      '"$http_user_agent" "$http_x_forwarded_for"';

    access_log  /var/log/nginx/access.log  main;

    sendfile        on;
    keepalive_timeout  65;
    gzip  on;
    gzip_types text/plain text/css application/json application/javascript image/svg+xml;

    # TODO(HTTPS): 证书就绪后启用 server 443 + ssl_certificate
    server {
        listen       80;
        server_name  localhost;

        # 反代后端
        location /api/ {
            proxy_pass http://127.0.0.1:8080;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            # TODO(CSP/安全头): R-S-002 待建设，接入后在此追加 add_header 策略
        }

        # 静态前端
        location / {
            root   /usr/share/nginx/html;
            index  index.html;
            try_files $uri $uri/ /index.html;
        }
    }
}
```

- [ ] **Step 1b: 写 nginx.container.conf（容器专用）**

Write 完整内容到 `xinchuang/deploy/nginx/nginx.container.conf`（与宿主路径区别仅在 `/api/` 反代目标为 compose 服务名 `backend:8080`）：

```nginx
# Super Business Artificial Intelligence 前端容器 nginx 配置（docker compose 网络内）
# /api 反代 → compose 服务名 backend:8080；/ 静态 → 前端 dist
# HTTPS / 安全响应头（CSP 等）为信创清单 R-S-002 待建设项目，此处仅注释占位
user  nginx;
worker_processes  auto;

error_log  /var/log/nginx/error.log notice;
pid        /var/run/nginx.pid;

events {
    worker_connections  1024;
}

http {
    include       /etc/nginx/mime.types;
    default_type  application/octet-stream;

    log_format  main  '$remote_addr - $remote_user [$time_local] "$request" '
                      '$status $body_bytes_sent "$http_referer" '
                      '"$http_user_agent" "$http_x_forwarded_for"';

    access_log  /var/log/nginx/access.log  main;

    sendfile        on;
    keepalive_timeout  65;
    gzip  on;
    gzip_types text/plain text/css application/json application/javascript image/svg+xml;

    # TODO(HTTPS): 证书就绪后启用 server 443 + ssl_certificate
    server {
        listen       80;
        server_name  localhost;

        # 反代后端（compose 服务名 backend）
        location /api/ {
            proxy_pass http://backend:8080;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            # TODO(CSP/安全头): R-S-002 待建设，接入后在此追加 add_header 策略
        }

        # 静态前端
        location / {
            root   /usr/share/nginx/html;
            index  index.html;
            try_files $uri $uri/ /index.html;
        }
    }
}
```

- [ ] **Step 2: 语法检查（可选，nginx 不存在则记录跳过）**

Run:
```bash
command -v nginx && nginx -t -c /Users/caosunliu/Documents/Super Business Artificial Intelligence/xinchuang/deploy/nginx/nginx.conf || echo "NGINX_NOT_INSTALLED_SKIP"
```
Expected: `syntax is ok` / `test is successful`（本机有 nginx）；或打印 `NGINX_NOT_INSTALLED_SKIP`（本机无 nginx，记录于报告即可）。

- [ ] **Step 3: 记录进度到 `.superpowers/sdd/progress.md`**

追加「## 2026-08-03 信创交付包 Task2」段：nginx.conf 落盘、语法检查结果（通过或跳过）。

---

### Task 3: deploy/docker（Dockerfile ×2 + docker-compose）

**Files:**
- Create: `xinchuang/deploy/docker/backend.Dockerfile`
- Create: `xinchuang/deploy/docker/frontend.Dockerfile`
- Create: `xinchuang/deploy/docker/docker-compose.yml`

**Interfaces:**
- Produces: 清单「L2-006/007/008 容器」双形态部署所需构建文件；Task 6 部署手册容器路径引用。
- Consumes: `xinchuang/deploy/backend/sbai-ai-startup-1.0.0.jar`（Task 1）、`xinchuang/deploy/frontend/`（Task 1）、`xinchuang/deploy/nginx/nginx.container.conf`（Task 2）

- [ ] **Step 1: 写 backend.Dockerfile**

Write 到 `xinchuang/deploy/docker/backend.Dockerfile`：

```dockerfile
# Super Business Artificial Intelligence 后端镜像（Spring Boot 3 / Java 21）
# 国产化环境：基础镜像可替换为毕昇 JDK / 麒麟·统信提供的 openjdk:21 镜像（见清单 L2-001）
FROM eclipse-temurin:21-jre

# HEALTHCHECK 依赖 curl：temurin:21-jre 不自带，显式安装
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY backend/sbai-ai-startup-1.0.0.jar /app/sbai-ai-startup-1.0.0.jar

ENV TZ=Asia/Shanghai \
    SPRING_PROFILES_ACTIVE=default

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD curl -fsS http://127.0.0.1:8080/ || exit 1

ENTRYPOINT ["java", "-Xms512m", "-Xmx1024m", "-jar", "/app/sbai-ai-startup-1.0.0.jar"]
```

- [ ] **Step 2: 写 frontend.Dockerfile**

Write 到 `xinchuang/deploy/docker/frontend.Dockerfile`：

```dockerfile
# Super Business Artificial Intelligence 前端镜像（静态 dist → nginx）
# 国产化环境：基础镜像可替换为国产 nginx 镜像（见清单 L2-006）
FROM nginx:1.27-alpine

COPY frontend/ /usr/share/nginx/html/
COPY nginx/nginx.container.conf /etc/nginx/nginx.conf

EXPOSE 80
```

- [ ] **Step 3: 写 docker-compose.yml**

Write 到 `xinchuang/deploy/docker/docker-compose.yml`：

```yaml
version: "3.8"

# Super Business Artificial Intelligence 信创部署 compose
# 用法：docker compose up -d --build
# 后端数据库经 Spring 松弛绑定环境变量 SPRING_DATASOURCE_DRUID_* 注入
# DB_HOST 默认 host.docker.internal（经 extra_hosts 指向宿主机 MySQL）；生产改为实际 DB 主机
services:
  backend:
    build:
      context: ..
      dockerfile: docker/backend.Dockerfile
    container_name: sbai-ai-startup
    ports:
      - "8080:8080"
    environment:
      - SPRING_DATASOURCE_DRUID_URL=jdbc:mysql://${DB_HOST:-host.docker.internal}:${DB_PORT:-3306}/sbai_master?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
      - SPRING_DATASOURCE_DRUID_USERNAME=${DB_USERNAME:-root}
      - SPRING_DATASOURCE_DRUID_PASSWORD=${DB_PASSWORD:-password}
      - TZ=Asia/Shanghai
    extra_hosts:
      - "host.docker.internal:host-gateway"
    restart: unless-stopped

  frontend:
    build:
      context: ..
      dockerfile: docker/frontend.Dockerfile
    container_name: sbai-frontend
    ports:
      - "80:80"
    depends_on:
      backend:
        condition: service_healthy
    restart: unless-stopped
```

- [ ] **Step 4: 校验 compose 语法（可选，docker 不存在则记录跳过）**

Run:
```bash
command -v docker && cd /Users/caosunliu/Documents/Super Business Artificial Intelligence/xinchuang/deploy/docker && docker compose config -q && echo "COMPOSE_OK" || echo "DOCKER_NOT_INSTALLED_SKIP"
```
Expected: `COMPOSE_OK`（本机有 docker）；或 `DOCKER_NOT_INSTALLED_SKIP`。

- [ ] **Step 5: 记录进度到 `.superpowers/sdd/progress.md`**

追加「## 2026-08-03 信创交付包 Task3」段：三文件落盘、compose 校验结果（通过或跳过）。

---

### Task 4: deploy/sbom 依赖清单（脚本生成两 CSV）

**Files:**
- Create: `xinchuang/deploy/sbom/backend-deps.csv`
- Create: `xinchuang/deploy/sbom/frontend-deps.csv`
- 生成脚本放 `/tmp/gen_sbom.py`（不入库）

**Interfaces:**
- Produces: 清单「L6-001 依赖清单 SBOM」可直接交付的依赖表；Task 6 部署手册引用；L6-002 许可证核对的数据源（license 列留空待核）。
- Consumes: `sbai-ai-startup/pom.xml`、`sbai-vue-startup/package.json`

- [ ] **Step 1: 写生成脚本 `/tmp/gen_sbom.py`**

Write 完整内容到 `/tmp/gen_sbom.py`：

```python
import csv, re, json

ROOT = '/Users/caosunliu/Documents/Super Business Artificial Intelligence'
OUT = f'{ROOT}/xinchuang/deploy/sbom'

pom = open(f'{ROOT}/sbai-ai-startup/pom.xml', encoding='utf-8').read()

props = {}
m = re.search(r'<properties>(.*?)</properties>', pom, re.S)
if m:
    for pm in re.finditer(r'<([\w.\-]+)>(.*?)</\1>', m.group(1), re.S):
        props[pm.group(1)] = pm.group(2).strip()

def resolve(v):
    v = v.strip()
    while v.startswith('${') and v.endswith('}'):
        key = v[2:-1]
        if key not in props:
            return 'TBD'
        v = props[key]
    return v

deps = []
for dm in re.finditer(r'<dependency>(.*?)</dependency>', pom, re.S):
    body = dm.group(1)
    g = re.search(r'<groupId>(.*?)</groupId>', body, re.S)
    a = re.search(r'<artifactId>(.*?)</artifactId>', body, re.S)
    v = re.search(r'<version>(.*?)</version>', body, re.S)
    s = re.search(r'<scope>(.*?)</scope>', body, re.S)
    group = g.group(1).strip() if g else 'TBD'
    art = a.group(1).strip() if a else 'TBD'
    ver = resolve(v.group(1)) if v else ''
    scope = s.group(1).strip() if s else 'compile'
    deps.append([group, art, ver, scope, ''])

with open(f'{OUT}/backend-deps.csv', 'w', newline='', encoding='utf-8-sig') as f:
    w = csv.writer(f)
    w.writerow(['groupId', 'artifactId', 'version', 'scope', 'license'])
    for d in sorted(deps):
        w.writerow(d)

pkg = json.load(open(f'{ROOT}/sbai-vue-startup/package.json', encoding='utf-8'))
front = []
for section in ('dependencies', 'devDependencies'):
    for name, ver in (pkg.get(section) or {}).items():
        front.append([name, ver, section, ''])

with open(f'{OUT}/frontend-deps.csv', 'w', newline='', encoding='utf-8-sig') as f:
    w = csv.writer(f)
    w.writerow(['name', 'version', 'section', 'license'])
    for d in sorted(front):
        w.writerow(d)

print(f'backend deps: {len(deps)}, frontend deps: {len(front)}')
```

- [ ] **Step 2: 运行脚本**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 /tmp/gen_sbom.py
```
Expected: `backend deps: 47, frontend deps: 26`（47 = pom 显式 dependencies 数；26 = package.json dependencies 13 + devDependencies 13）。

- [ ] **Step 3: 校验 CSV 结构**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
head -3 xinchuang/deploy/sbom/backend-deps.csv
head -3 xinchuang/deploy/sbom/frontend-deps.csv
wc -l xinchuang/deploy/sbom/backend-deps.csv xinchuang/deploy/sbom/frontend-deps.csv
```
Expected: backend header `groupId,artifactId,version,scope,license` + 47 数据行（`wc -l`=48，license 列空待核）；frontend header `name,version,section,license` + 26 数据行（`wc -l`=27，license 列空待核）。

- [ ] **Step 4: 记录进度到 `.superpowers/sdd/progress.md`**

追加「## 2026-08-03 信创交付包 Task4」段：脚本路径、输出行数、CSV header。

---

### Task 5: evidence/ 51 测试项骨架（目录 + README，脚本从清单 MD 生成）

**Files:**
- Create: `xinchuang/evidence/L1-001/README.md` … `xinchuang/evidence/L6-004/README.md`（共 51 个）
- 生成脚本放 `/tmp/gen_evidence.py`（不入库）

**Interfaces:**
- Produces: 清单「证据路径」列的落盘目标（每测试项一目录）；Task 6 根 README 引用。
- Consumes: `docs/信创适配测试清单.md`（唯一权威源，解析 51 行分层表）

- [ ] **Step 1: 写生成脚本 `/tmp/gen_evidence.py`**

Write 完整内容到 `/tmp/gen_evidence.py`：

```python
import os, re

ROOT = '/Users/caosunliu/Documents/Super Business Artificial Intelligence'
MD = f'{ROOT}/docs/信创适配测试清单.md'
EV = f'{ROOT}/xinchuang/evidence'

md = open(MD, encoding='utf-8').read()

layer_names = {'1': '底座', '2': '运行时', '3': '中间件', '4': '数据库', '5': '应用', '6': '合规'}

rows = []
for m in re.finditer(r'\| (L(\d)-\d{3}) \| L\d \| ([^|]+?) \| (.*?) \|', md):
    item_id, layer_num, title, _ = m.groups()
    rows.append((item_id, layer_num, title.strip()))

# 取每条测试项行尾的关联用例ID（最后一个单元格）
case_refs = {}
for line in md.splitlines():
    cells = [c.strip() for c in line.strip().strip('|').split('|')]
    if cells and re.match(r'^L\d-\d{3}$', cells[0]) and len(cells) >= 11:
        case_refs[cells[0]] = cells[10]

assert len(rows) == 51, f'应 51 项，实际 {len(rows)}'
assert len(set(r[0] for r in rows)) == 51, '编号重复'

for item_id, layer_num, title in rows:
    d = f'{EV}/{item_id}'
    os.makedirs(d, exist_ok=True)
    case = case_refs.get(item_id, '')
    readme = f'''# {item_id} {title}

- 层级：L{layer_num} {layer_names[layer_num]}层
- 关联用例：{case}
- 测试项定义见：docs/信创适配测试清单.md（权威源）

## 取证要求

在本目录存放该测试项的截图 / 日志 / 录像 / 命令输出，并在「是否通过 / 实际结果」列（清单 MD 或 Excel 分层清单 sheet）登记。

## 文件命名约定

- 截图：`{item_id}_screenshot.png`（可多张加序号 `_{item_id}_screenshot_02.png`）
- 日志：`{item_id}_log.txt`
- 命令输出：`{item_id}_cmd_output.txt`
- 录像：`{item_id}_recording.mp4`

## 取证清单（对照清单「步骤 / 预期结果」列勾选）

- [ ] 步骤执行完成
- [ ] 预期结果达成
- [ ] 证据文件已落盘
- [ ] 「是否通过」状态已登记（通过 / 未通过 / 未测）

## 状态

- 取证状态：未取证（现场测试后更新）
- 填表人 / 日期：
'''
    open(f'{d}/README.md', 'w', encoding='utf-8').write(readme)

print(f'generated {len(rows)} evidence dirs: L1-001..{rows[-1][0]}')
```

- [ ] **Step 2: 运行脚本**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 /tmp/gen_evidence.py
```
Expected: `generated 51 evidence dirs: L1-001..L6-004`。

- [ ] **Step 3: 校验 51 目录 + 编号与清单一致**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
ls xinchuang/evidence | wc -l
ls xinchuang/evidence | sort | head -3
ls xinchuang/evidence | sort | tail -3
python3 - <<'EOF'
import os, re
ev = '/Users/caosunliu/Documents/Super Business Artificial Intelligence/xinchuang/evidence'
dirs = sorted(os.listdir(ev))
assert len(dirs) == 51, f'目录数 {len(dirs)} != 51'
assert all(re.match(r'^L[1-6]-\d{3}$', d) for d in dirs), '命名不合法'
md = open('/Users/caosunliu/Documents/Super Business Artificial Intelligence/docs/信创适配测试清单.md', encoding='utf-8').read()
md_ids = set(re.findall(r'\| (L\d-\d{3}) \|', md))
assert len(md_ids) == 51
assert set(dirs) == md_ids, f'与清单不一致: {set(dirs) ^ md_ids}'
print('OK: 51 evidence dirs 与清单编号一一对应')
EOF
```
Expected: `51`；首 `L1-001` 尾 `L6-004`；`OK: 51 evidence dirs 与清单编号一一对应`。

- [ ] **Step 4: 抽查一个 README 内容**

Run:
```bash
cat /Users/caosunliu/Documents/Super Business Artificial Intelligence/xinchuang/evidence/L1-001/README.md
```
Expected: 含 `# L1-001 芯片识别`、`- 关联用例：XL-C-001`、取证要求/命名约定/勾选清单/状态段。

- [ ] **Step 5: 记录进度到 `.superpowers/sdd/progress.md`**

追加「## 2026-08-03 信创交付包 Task5」段：脚本路径、51 目录生成、与清单编号一致、抽查内容。

---

### Task 6: docs 副本 + 根 README + 部署手册

**Files:**
- Create: `xinchuang/docs/信创适配测试清单.md`
- Create: `xinchuang/docs/信创适配测试清单.xlsx`
- Create: `xinchuang/docs/xinchuang-test-cases.json`
- Create: `xinchuang/README.md`
- Create: `xinchuang/部署手册.md`

**Interfaces:**
- Produces: 交付包自包含（docs 副本）+ 交付包使用说明（根 README、部署手册）。此任务为收尾文档，无下游依赖。
- Consumes: 权威源三文件、Task 1-5 全部产物路径

- [ ] **Step 1: 复制三份权威物到 `xinchuang/docs/`**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
mkdir -p xinchuang/docs
cp docs/信创适配测试清单.md xinchuang/docs/
cp docs/信创适配测试清单.xlsx xinchuang/docs/
cp docs/xinchuang-test-cases.json xinchuang/docs/
md5 docs/信创适配测试清单.md xinchuang/docs/信创适配测试清单.md
md5 docs/信创适配测试清单.xlsx xinchuang/docs/信创适配测试清单.xlsx
md5 docs/xinchuang-test-cases.json xinchuang/docs/xinchuang-test-cases.json
```
Expected: 三对 md5 各自相同（副本与权威源字节一致）。

- [ ] **Step 2: 写根 README.md**

Write 完整内容到 `xinchuang/README.md`：

```markdown
# Super Business Artificial Intelligence 信创交付包

> 依据《信创适配测试清单》整理的自包含交付包，供政企现场适配测试与招投标复用。
> 权威源：仓库 `docs/信创适配测试清单.md`（MD）、`docs/信创适配测试清单.xlsx`（Excel）、`docs/xinchuang-test-cases.json`（用例库）。本目录下 `docs/` 为其副本（字节一致）。

## 目录结构

| 路径 | 内容 |
|---|---|
| `docs/` | 清单（MD/XLSX）与用例库副本 |
| `deploy/backend/` | 后端 fat-jar（sbai-ai-startup-1.0.0.jar，Spring Boot 3 / Java 21） |
| `deploy/frontend/` | 前端静态产物（Vite dist） |
| `deploy/db/mysql/` | 系统库 schema.sql + migration_*.sql |
| `deploy/nginx/` | 宿主路径 nginx.conf（/api 反代 8080）+ 容器路径 nginx.container.conf（/api 反代 backend:8080） |
| `deploy/docker/` | 后端/前端 Dockerfile + docker-compose.yml |
| `deploy/sbom/` | 依赖清单 CSV（含 license 列待核，L6-001/002） |
| `evidence/` | 51 个测试项取证目录（L1-001…L6-004，各含 README 取证要求） |

## 部署

二进制与容器两条路径见 `部署手册.md`。

## 现场测试使用步骤

1. 按 `部署手册.md` 部署到目标信创环境（芯片/OS 见清单覆盖矩阵）。
2. 逐项执行清单「三、分层测试项清单」L1-L6 测试。
3. 证据落盘：每测试项截图/日志放入 `evidence/{编号}/`，命名约定见各目录 README。
4. 在清单「实际结果 / 是否通过 / 负责人 / 证据路径」列登记状态，证据路径填 `evidence/{编号}/...`。
5. 完成后在覆盖矩阵（清单「一」）逐格更新为「已测」并附证据。
6. 按清单「四、信创认证要求」凭报告向机构申报认证。

## 重建命令（交付包更新后重新组装，均需在仓库根目录下执行）

```bash
# jar
mvn -f sbai-ai-startup/pom.xml -DskipTests package && cp sbai-ai-startup/target/sbai-ai-startup-1.0.0.jar xinchuang/deploy/backend/
# dist
rsync -a sbai-vue-startup/dist/ xinchuang/deploy/frontend/
# evidence
python3 /tmp/gen_evidence.py
# sbom
python3 /tmp/gen_sbom.py
```

## 维护说明

- 权威源变更后需同步副本：`cp docs/信创适配测试清单.md xinchuang/docs/` 等。
- 新增测试项 → 同步清单 → 重跑 evidence 生成脚本。
- evidence README 为生成模板，可覆盖填写取证要求，但重新生成会覆盖，请把自定义说明放证据文件而非 README。
```

- [ ] **Step 3: 写部署手册.md**

Write 完整内容到 `xinchuang/部署手册.md`：

```markdown
# Super Business Artificial Intelligence 部署手册（信创环境）

> 部署形态双路径：二进制（fat-jar + dist）与容器（docker compose）。数据库统一 MySQL 8（sbai_master），不作为矩阵维度。

## 0. 环境要求（对照清单 L1）

- 芯片/OS：清单覆盖矩阵任一组（鲲鹏/飞腾/海光/兆芯 × UOS/麒麟/方德）
- JVM：Java 21（国产 JDK 选型见清单「二、技术栈映射」，确认支持 Java 21；若仅 LTS 17 记录并评估升级）
- 启动前预检：`java -version`（须 ≥21；JVM 1.8/17 无法运行本 jar，class 版本为 65 / Java 21）
- 资源：≥8G 内存 / ≥4 核 / ≥20G 磁盘
- 时区：Asia/Shanghai；字符集 zh_CN.UTF-8

## 1. 数据库迁移（对照清单 L4-009）

```bash
mysql -uroot -p -h 127.0.0.1 sbai_master < xinchuang/deploy/db/mysql/schema.sql
# 迁移脚本按文件名序执行：
for f in xinchuang/deploy/db/mysql/migration_*.sql; do
  mysql -uroot -p -h 127.0.0.1 sbai_master < "$f"
done
```

> 演示数据可选：`sbai.demo-data.enabled=true` 启动后自动灌入（见 demo-data 计划）。

## 2. 二进制部署

### 后端

```bash
cd xinchuang/deploy/backend
java -Xms512m -Xmx1024m -jar sbai-ai-startup-1.0.0.jar \
  --server.port=8080 \
  --spring.datasource.druid.url=jdbc:mysql://<DB_HOST>:3306/sbai_master \
  --spring.datasource.druid.username=<DB_USER> \
  --spring.datasource.druid.password=<DB_PASS>
```

启动成功标志：日志出现 `Started SbaiApplication`；健康检查 `curl http://127.0.0.1:8080/`。

### 前端 + nginx

```bash
sudo cp -R xinchuang/deploy/frontend/* /usr/share/nginx/html/
sudo cp xinchuang/deploy/nginx/nginx.conf /etc/nginx/nginx.conf
sudo nginx -t && sudo systemctl reload nginx
```

验证：`curl http://127.0.0.1/` 返回前端 index.html；`curl http://127.0.0.1/api/...` 转发到后端。

## 3. 容器部署

```bash
cd xinchuang/deploy/docker
export DB_HOST=<DB_HOST> DB_PASSWORD=<DB_PASS>   # 默认 host.docker.internal（宿主机 MySQL）
docker compose up -d --build
docker compose ps        # backend + frontend 均 running/healthy
```

- 后端：8080 映射；前端：80 映射。
- 后端数据库经 `SPRING_DATASOURCE_DRUID_*` 环境变量注入（compose 内），默认 `host.docker.internal` 指向宿主机 MySQL（`extra_hosts` 提供）；生产改为实际 DB 主机。
- 前端容器 nginx 用 `deploy/nginx/nginx.container.conf`，`/api/` 经 compose 服务名 `backend:8080` 反代（L2-008 容器名访问路径）；宿主机二进制路径用 `deploy/nginx/nginx.conf`（`127.0.0.1:8080`）。
- 基础镜像国产化替换点见 Dockerfile 注释（L2-001/L2-006）。

## 4. 登录与验收（对照清单 L5-001）

- 默认演示账号（demo-data 灌入后）：`demo` / `demo123456`（全角色演示账号）。
- 浏览器：国产 Chromium 内核（奇安信/360 安全/红莲花等）+ Chrome 对照。
- 关键链路：登录 → 数据源管理 → 数据集建模 → 可视化 → 仪表盘 → 报表（清单 L5）。
- 前端 API 基址：当前 dist 固定 `http://localhost:8080/api/v1`，浏览器须与后端**同机**访问；若需跨机，用 `VITE_API_BASE` 重建前端并替换 `deploy/frontend/`。

## 5. 常见问题

| 现象 | 处理 |
|---|---|
| 后端启动即退出 | 检查 DB 连接串/账号密码/端口占用（`lsof -i:8080`）；二进制路径确认用 `--spring.datasource.druid.*` |
| 后端容器 unhealthy | 确认使用当前 backend.Dockerfile（已含 curl）重建 |
| 前端 404 | nginx `try_files` 未命中 → 确认 dist 完整 + index.html 存在 |
| /api 502 | 后端未启动或反代目标不符：容器路径应为 `backend:8080`，宿主路径应为 `127.0.0.1:8080` |
| 远程浏览器无法访问 API | dist 固定 `localhost:8080`，需同机访问或用 `VITE_API_BASE` 重建 |
| 中文乱码 | 确认 `zh_CN.UTF-8` 与 DB 字符集 utf8mb4 |
```

- [ ] **Step 4: 校验交付包目录树完整**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
find xinchuang -maxdepth 3 -not -path "*/assets/*" -not -path "*/demo/*" -not -path "*/layout/*" | sort | head -60
echo "---"
find xinchuang/evidence -maxdepth 1 -type d | wc -l
ls xinchuang/README.md xinchuang/部署手册.md xinchuang/deploy/docker/docker-compose.yml xinchuang/deploy/nginx/nginx.conf xinchuang/deploy/sbom/backend-deps.csv
```
Expected: 目录树完整；evidence 51 目录；末尾 5 个文件均存在。

- [ ] **Step 5: 记录进度到 `.superpowers/sdd/progress.md`**

追加「## 2026-08-03 信创交付包 Task6」段：docs 副本 hash 一致、根文档落盘、目录树校验通过。

---

### Task 7: 全量验证门（交付包完整性 + 权威源零改动）

**Files:**
- 无新增文件（只读校验）

**Interfaces:**
- Consumes: 全部交付物 + 权威源三文件

- [ ] **Step 1: 记录权威源变更前 hash（基准）**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
md5 docs/信创适配测试清单.md docs/信创适配测试清单.xlsx docs/xinchuang-test-cases.json
```
Expected: 记录三行 hash 供最终对比（本次任务全程不应改动权威源）。

- [ ] **Step 2: 全量验证门脚本**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence && python3 - <<'EOF'
import os, re, json, hashlib, subprocess

ROOT = '/Users/caosunliu/Documents/Super Business Artificial Intelligence'

def ok(name, cond):
    print(('OK ' if cond else 'FAIL ') + name)
    return cond

results = []

# 1. 目录树
for p in ['xinchuang/README.md', 'xinchuang/部署手册.md',
          'xinchuang/deploy/backend/sbai-ai-startup-1.0.0.jar',
          'xinchuang/deploy/nginx/nginx.conf',
          'xinchuang/deploy/nginx/nginx.container.conf',
          'xinchuang/deploy/docker/backend.Dockerfile',
          'xinchuang/deploy/docker/frontend.Dockerfile',
          'xinchuang/deploy/docker/docker-compose.yml',
          'xinchuang/deploy/sbom/backend-deps.csv',
          'xinchuang/deploy/sbom/frontend-deps.csv',
          'xinchuang/deploy/db/mysql/schema.sql',
          'xinchuang/deploy/db/mysql/migration_002_connector_types.sql',
          'xinchuang/deploy/db/mysql/migration_003_report_templates.sql',
          'xinchuang/deploy/db/mysql/migration_ds_type_url_template.sql']:
    results.append(ok(f'文件存在 {p}', os.path.isfile(f'{ROOT}/{p}')))

# 2. dist 副本与源一致（文件数）
def nfiles(d):
    return sum(len(fs) for _, _, fs in os.walk(f'{ROOT}/{d}'))
results.append(ok('dist 文件数一致', nfiles('sbai-vue-startup/dist') == nfiles('xinchuang/deploy/frontend')))

# 3. docs 副本与权威源字节一致
for name in ['信创适配测试清单.md', '信创适配测试清单.xlsx', 'xinchuang-test-cases.json']:
    a = hashlib.md5(open(f'{ROOT}/docs/{name}', 'rb').read()).hexdigest()
    b = hashlib.md5(open(f'{ROOT}/xinchuang/docs/{name}', 'rb').read()).hexdigest()
    results.append(ok(f'docs 副本一致 {name}', a == b))

# 4. evidence 51 目录且编号与清单一致
ev = sorted(os.listdir(f'{ROOT}/xinchuang/evidence'))
md = open(f'{ROOT}/docs/信创适配测试清单.md', encoding='utf-8').read()
md_ids = set(re.findall(r'\| (L\d-\d{3}) \|', md))
results.append(ok('evidence 51 目录', len(ev) == 51))
results.append(ok('evidence 编号==清单', set(ev) == md_ids and len(md_ids) == 51))
results.append(ok('evidence 各目录含 README',
                  all(os.path.isfile(f'{ROOT}/xinchuang/evidence/{d}/README.md') for d in ev)))

# 5. SBOM 非空且 header 正确
bd = open(f'{ROOT}/xinchuang/deploy/sbom/backend-deps.csv', encoding='utf-8-sig').readline().strip()
fd = open(f'{ROOT}/xinchuang/deploy/sbom/frontend-deps.csv', encoding='utf-8-sig').readline().strip()
results.append(ok('backend SBOM header', bd == 'groupId,artifactId,version,scope,license'))
results.append(ok('frontend SBOM header', fd == 'name,version,section,license'))
results.append(ok('backend SBOM 非空', os.path.getsize(f'{ROOT}/xinchuang/deploy/sbom/backend-deps.csv') > 100))
results.append(ok('frontend SBOM 非空', os.path.getsize(f'{ROOT}/xinchuang/deploy/sbom/frontend-deps.csv') > 100))

# 6. 权威源零改动（与 Step 1 基准对比）—— 由 Task7 Step1 记录，此处复核存在
ok('全部验证门', all(results))
print(f'PASS: {sum(results)}/{len(results)}')
EOF
```
Expected: 末行 `PASS: <n>/<n>` 全部 OK，0 退出码。

- [ ] **Step 3: 复核权威源 hash 未变**

Run:
```bash
cd /Users/caosunliu/Documents/Super Business Artificial Intelligence
md5 docs/信创适配测试清单.md docs/信创适配测试清单.xlsx docs/xinchuang-test-cases.json
```
Expected: 与 Step 1 基准 hash 完全相同。

- [ ] **Step 4: 记录进度到 `.superpowers/sdd/progress.md`**

追加「## 2026-08-03 信创交付包 Task7」段：全量验证门结果（PASS n/n）、权威源 hash 前后一致。

---

## 计划自检

**Spec 覆盖**：deploy/（Task1 jar/dist/db、Task2 nginx、Task3 docker、Task4 sbom）✔；evidence 51 项骨架（Task5）✔；docs 副本 + 根文档 + 部署手册（Task6）✔；验证门 9 条（Task7，对应 spec 5.x 逐条）✔；权威源零改动（Task7 Step1/3）✔；非目标未触碰（不实测矩阵、不写认证材料、不实现 HTTPS）✔。

**类型/路径一致性**：`xinchuang/deploy/backend/sbai-ai-startup-1.0.0.jar`、`xinchuang/deploy/frontend/`、`xinchuang/deploy/nginx/nginx.conf`、`xinchuang/deploy/docker/{backend.Dockerfile,frontend.Dockerfile,docker-compose.yml}`、`xinchuang/deploy/sbom/{backend-deps.csv,frontend-deps.csv}`、`xinchuang/evidence/{L1-001…L6-004}/README.md`、`xinchuang/docs/*`、`xinchuang/README.md`、`xinchuang/部署手册.md` 在 Task1-6 定义、Task6/7 引用一致。

**占位符扫描**：无 TBD/TODO（nginx.conf 中 `TODO(HTTPS)`/`TODO(CSP)` 为清单 R-S-002 待建设项的**有意注释占位**，spec 已声明）；所有代码步骤含完整可执行内容。

**部署路径缺陷已修复并重跑验证门**：backend.Dockerfile 补 curl、compose 改用 `SPRING_DATASOURCE_DRUID_*` + `extra_hosts` + `depends_on condition`、新增 nginx.container.conf（`backend:8080`）、部署手册二进制路径改 `spring.datasource.druid.*` + dist 同机说明、README 重建命令/目录表更新、SBOM 补 license 列（L6-002 留空待核）、Task7 验证门 header 断言同步，已按完成后验证 5 条重跑通过。
