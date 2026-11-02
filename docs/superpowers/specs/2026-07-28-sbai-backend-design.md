# SBAI Backend Architecture Design

## Overview
Super Business Artificial Intelligence (SBAI) is an AI Agent-driven enterprise BI platform. This document describes the backend architecture using Spring Boot 4.1.* + JDBC as a monolithic application.

## Technology Stack
- **Framework**: Spring Boot 4.1.*
- **Database Access**: JDBC + Druid connection pool
- **Security**: Spring Security + JWT (RBAC)
- **Cache**: Spring Data Redis 7.x
- **OLAP**: ClickHouse JDBC driver
- **Graph**: Neo4j JDBC
- **Search**: Elasticsearch RestClient
- **Build**: Maven
- **API**: RESTful JSON

## Project Structure (Monolith by Package)
```
ai.businessintelligence
├── SbaiApplication.java
├── config/           # Multi-datasource, Redis, Security config
├── common/           # Response wrapper, exceptions, utils
├── auth/             # Auth + RBAC module
├── datasource/       # Data source connector (SPI adapter)
├── etl/              # ETL pipeline management
├── olap/             # OLAP multi-dimension analysis
├── visual/           # Dashboard & chart management
├── report/           # Report engine
├── metric/           # Metrics center
├── ai/               # AI Agent (NL2SQL, insight, chart rec)
├── governance/       # Data governance (metadata + lineage)
├── notification/     # Notifications (WebSocket + email)
├── monitor/          # Monitoring & audit logging
└── system/           # System config, tenant, logs
```

## Databases
| Type | Purpose |
|------|---------|
| MySQL 8.0 | Primary metadata storage |
| Redis 7.x | Cache, session, JWT |
| ClickHouse | OLAP engine |
| Neo4j | Data lineage graph |
| Elasticsearch | Metadata search, logs |

## Core Design Decisions
1. Pure JDBC (no ORM) for full SQL control
2. Druid connection pool with multi-datasource routing
3. Adapter pattern for 100+ data source connectors
4. JWT token-based auth with RBAC
5. Plugin-style module isolation via packages
