---
编号: SBAI-K8S-001
版本: V1.0
日期: 2026-07-27
编制人: SBAI项目组
状态: 初稿
---

# K8s部署架构

## 1. 文档概述

本文档定义SBAI平台Kubernetes部署架构，涵盖集群规划、服务部署、存储、网络和自动扩缩。

---

## 2. 集群规划

### 2.1 节点配置

| 角色 | 数量 | 配置 | 用途 |
|------|------|------|------|
| Master | 3 | 8C16G 100G SSD | K8s控制面 |
| Worker-App | 3 | 16C64G 500G SSD | 应用服务 |
| Worker-Data | 3 | 16C128G 2T NVClickHouse/Redis/ES |
| Worker-AI | 2 | 16C64G A100 GPU | AI模型推理 |

### 2.2 Namespace划分

| Namespace | 用途 |
|-----------|------|
| sbai-app | 应用微服务 |
| sbai-data | 数据中间件 |
| sbai-ai | AI服务 |
| sbai-monitor | 监控(Prometheus/Grafana) |
| sbai-ingress | Ingress(Nginx) |
| sbai-logging | 日志(ELK) |

---

## 3. 核心服务部署

### 3.1 应用服务Deployment示例

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: sbai-gateway
  namespace: sbai-app
spec:
  replicas: 3
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1
      maxUnavailable: 0
  selector:
    matchLabels:
      app: sbai-gateway
  template:
    spec:
      containers:
      - name: sbai-gateway
        image: harbor.sbai.com/sbai/gateway:${GIT_COMMIT}
        ports:
        - containerPort: 8080
        resources:
          requests:
            cpu: "500m"
            memory: "512Mi"
          limits:
            cpu: "2000m"
            memory: "2Gi"
        readinessProbe:
          httpGet:
            path: /actuator/health
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
        livenessProbe:
          httpGet:
            path: /actuator/health/liveness
            port: 8080
          initialDelaySeconds: 60
          periodSeconds: 30
```

### 3.2 HPA自动扩缩

```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: sbai-gateway-hpa
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: sbai-gateway
  minReplicas: 3
  maxReplicas: 10
  metrics:
  - type: Resource
    resource:
      name: cpu
      target:
        type: Utilization
        averageUtilization: 70
  - type: Resource
    resource:
      name: memory
      target:
        type: Utilization
        averageUtilization: 80
```

---

## 4. 服务清单

| 服务 | 副本 | CPU Request | Memory Request | 端口 |
|------|------|-------------|---------------|------|
| sbai-gateway | 3-10 | 500m | 512Mi | 8080 |
| sbai-auth | 3-6 | 500m | 512Mi | 8081 |
| sbai-datasource | 3-8 | 1000m | 1Gi | 8082 |
| sbai-etl | 3-6 | 2000m | 2Gi | 8083 |
| sbai-viz | 3-8 | 1000m | 1Gi | 8084 |
| sbai-report | 3-6 | 1000m | 1Gi | 8085 |
| sbai-metric | 3-6 | 1000m | 1Gi | 8086 |
| sbai-ai | 2-6 | 2000m | 4Gi | 8087 |
| sbai-ml | 2(GPU) | 4000m | 8Gi | 8088 |
| sbai-integration | 3-6 | 500m | 512Mi | 8089 |
| sbai-admin | 2-4 | 500m | 512Mi | 8090 |

---

## 5. Ingress配置

```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: sbai-ingress
  annotations:
    nginx.ingress.kubernetes.io/ssl-redirect: "true"
    nginx.ingress.kubernetes.io/proxy-body-size: "100m"
    nginx.ingress.kubernetes.io/rate-limit: "100"
spec:
  tls:
  - hosts:
    - sbai.example.com
    secretName: sbai-tls
  rules:
  - host: sbai.example.com
    http:
      paths:
      - path: /api
        pathType: Prefix
        backend:
          service:
            name: sbai-gateway
            port:
              number: 8080
      - path: /
        pathType: Prefix
        backend:
          service:
            name: sbai-frontend
            port:
              number: 80
```

---

## 6. ConfigMap/Secret管理

### 6.1 ConfigMap
| 名称 | 内容 |
|------|------|
| sbai-db-config | 数据库连接配置 |
| sbai-redis-config | Redis连接配置 |
| sbai-clickhouse-config | ClickHouse连接配置 |
| sbai-app-config | 应用通用配置 |

### 6.2 Secret
| 名称 | 内容 |
|------|------|
| sbai-db-secret | 数据库密码(加密) |
| sbai-redis-secret | Redis密码(加密) |
| sbai-ai-secret | AI模型API Key(加密) |
| sbai-tls-secret | TLS证书 |

---

## 7. 存储(PV/PVC)

| 存储类型 | 用途 | 容量 | StorageClass |
|---------|------|------|-------------|
| ClickHouse数据 | OLAP存储 | 2T | nvme-ssd |
| Redis数据 | 缓存 | 32G | ssd |
| ES数据 | 搜索 | 500G | ssd |
| 日志存储 | ELK | 200G | hdd |
| 文件存储 | 上传文件 | 500G | hdd |

---

## 8. 资源限制

| 资源类型 | Namespace限制 | 说明 |
|---------|-------------|------|
| CPU | sbai-app: 32核 | 应用服务总配额 |
| Memory | sbai-app: 128Gi | 应用服务总配额 |
| CPU | sbai-data: 48核 | 数据中间件总配额 |
| Memory | sbai-data: 384Gi | 数据中间件总配额 |
| Storage | sbai-data: 5T | 数据存储总配额 |

---

## 行业对标分析（基于Top 20 BI工具）

> 参考文档：全球Top20+中国Top5_BI工具综合分析报告

### K8s部署行业对比

| 对标维度 | 行业标杆（Top 20） | SBAI目标 | 差距分析 | 改进措施 |
|---------|-------------------|---------|---------|---------|
| 容器编排 | K8s（行业标准） | K8s | 与行业一致 | 保持当前K8s架构 |
| 微服务架构 | Power BI/Tableau微服务 | Spring Boot微服务 | SBAI与行业架构一致 | 保持当前微服务架构 |
| 服务网格 | 各Top 20产品均支持 | Istio/Linkerd | 与行业一致 | 保持当前服务网格 |
| 自动扩缩 | 各Top 20产品均支持 | HPA+VPA | 与行业一致 | 保持当前自动扩缩 |
| 信创部署 | FineBI/DataEase支持信创K8s | 信创K8s | SBAI覆盖面更广 | 增加信创K8s部署指南 |

### 行业最佳实践借鉴

1. **Power BI Fabric云原生**：微软通过Fabric实现云原生BI，SBAI应参考其K8s部署架构
2. **Looker Google Cloud部署**：Looker通过Google Cloud实现云原生部署，SBAI应参考其K8s最佳实践
3. **Domo云原生BI**：Domo通过云原生架构实现移动优先，SBAI应参考其K8s部署策略

### SBAI差异化优势

- **信创环境K8s**：SBAI在国产化环境下的K8s部署，是Power BI/Tableau无法提供的
- **多引擎OLAP部署**：SBAI通过K8s部署ClickHouse+Doris+Trino多引擎，架构灵活性领先
- **Flink实时ETL部署**：SBAI通过K8s部署Flink实时ETL引擎，实时处理能力领先
