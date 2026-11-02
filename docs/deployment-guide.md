# SBAI Deployment Guide

> Super Business Artificial Intelligence Deployment Reference

---

## Prerequisites

| Requirement | Version | Notes |
|-------------|---------|-------|
| Java | 21+ | Required by Spring Boot 3.3.5 |
| Maven | 3.8+ | Build tool |
| MySQL | 8.0+ | Primary database |
| Node.js | 18+ | Frontend build |
| Redis | 6.0+ | Caching (optional in dev) |

Optional services:
- ClickHouse — OLAP engine
- Neo4j — Graph database for lineage
- Elasticsearch 8.x — Knowledge base full-text search

---

## Backend Setup

### 1. Database Creation

```sql
CREATE DATABASE sbai_master CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. Application Configuration

Edit `sbai-ai-startup/src/main/resources/application.yml`:

```yaml
server:
  port: 8080

spring:
  datasource:
    druid:
      url: jdbc:mysql://localhost:3306/sbai_master?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
      username: root
      password: password
      driver-class-name: com.mysql.cj.jdbc.Driver

  data:
    redis:
      host: localhost
      port: 6379

jwt:
  secret: <your-secure-secret-key>
  expiration: 86400000
  refresh-expiration: 604800000
```

### 3. Build

```bash
cd sbai-ai-startup
mvn clean package -DskipTests
```

### 4. Run

```bash
java -jar target/sbai-ai-startup-1.0.0.jar
```

The application starts on `http://localhost:8080`.

---

## Frontend Setup

Project directory: `sbai-vue-startup/`

### 1. Install Dependencies

```bash
cd sbai-vue-startup
npm install
```

### 2. Development

```bash
npm run dev
```

Runs on `http://localhost:5173` (Vite default).

### 3. Build for Production

```bash
npm run build
```

Output: `sbai-vue-startup/dist/`

### 4. Deploy Frontend

Copy `dist/` to nginx or Apache document root. Example nginx config:

```nginx
server {
    listen 80;
    server_name your-domain.com;
    root /var/www/sbai;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

---

## Environment Variables

Override `application.yml` values via environment variables:

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_DATASOURCE_DRUID_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/sbai_master?...` |
| `SPRING_DATASOURCE_DRUID_USERNAME` | MySQL username | `root` |
| `SPRING_DATASOURCE_DRUID_PASSWORD` | MySQL password | `password` |
| `SPRING_DATA_REDIS_HOST` | Redis host | `localhost` |
| `SPRING_DATA_REDIS_PORT` | Redis port | `6379` |
| `JWT_SECRET` | JWT signing secret | `SBAI-Super Business Artificial Intelligence-JWT-Secret-Key-2026` |
| `JWT_EXPIRATION` | Token expiry (ms) | `86400000` |
| `SPRING_PROFILES_ACTIVE` | Spring profile | `dev` |
| `DB_HOST` | Database host (Docker) | `host.docker.internal` |
| `DB_PORT` | Database port (Docker) | `3306` |
| `DB_USERNAME` | Database user (Docker) | `root` |
| `DB_PASSWORD` | Database password (Docker) | `password` |

---

## Docker Deployment

A Docker Compose setup exists at `xinchuang/deploy/docker/docker-compose.yml`.

### Services

| Service | Container | Port | Description |
|---------|-----------|------|-------------|
| backend | sbai-ai-startup | 8080 | Spring Boot backend |
| formdata | sbai-formdata | 8083 | Form data microservice |
| frontend | sbai-frontend | 80 | Nginx serving Vue frontend |

### Run with Docker Compose

```bash
cd xinchuang/deploy/docker

# Start all services
docker compose up -d --build

# View logs
docker compose logs -f

# Stop services
docker compose down
```

### Environment Configuration

Set variables before running:

```bash
export DB_HOST=host.docker.internal
export DB_PORT=3306
export DB_USERNAME=root
export DB_PASSWORD=your-password

# Optional: formdata service PostgreSQL
export PG_HOST=host.docker.internal
export PG_PORT=5432
export PG_USERNAME=postgres
export PG_PASSWORD=postgres
```

---

## Production Checklist

1. Change `jwt.secret` to a secure random value
2. Set `spring.profiles.active` to `prod`
3. Configure MySQL with proper credentials (not root/password)
4. Enable Redis if not already running
5. Configure reverse proxy (nginx) with HTTPS
6. Set proper CORS origins for frontend domain
7. Disable `sbai.demo-data.enabled`
8. Configure backup strategy for MySQL
9. Set up monitoring via `/api/v1/monitor/health`
