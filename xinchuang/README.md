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
