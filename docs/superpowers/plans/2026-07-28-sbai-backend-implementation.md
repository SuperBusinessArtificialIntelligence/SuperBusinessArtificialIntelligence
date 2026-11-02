# SBAI Backend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development to implement this plan task-by-task.

**Goal:** Build a monolithic Spring Boot 4.1.* + JDBC backend for Super Business Artificial Intelligence BI platform, with all 9 modules integrated with existing Vue frontend.

**Architecture:** Single Spring Boot application with package-level module isolation, multi-datasource routing (MySQL + ClickHouse + Neo4j + ES + Redis), pure JDBC/Druid, Spring Security JWT auth.

**Tech Stack:** Spring Boot 4.1.*, JDBC + Druid, Spring Security + JWT, Redis 7.x, ClickHouse JDBC, Neo4j JDBC, Elasticsearch RestClient, Maven

## Global Constraints

- Pure JDBC only — no MyBatis, no JPA, no ORM
- All SQL must be hand-written in DAO layer
- REST API prefix: `/api/v1`
- Response format: `{ code, message, data, timestamp }`
- Error code format: 6-digit (module(2) + type(2) + seq(2))
- JWT token in Authorization header: `Bearer <token>`
- Java package: `ai.businessintelligence`
- Use SLF4J + Logback for logging
- Use Lombok for boilerplate reduction

---

### Phase 1: Project Scaffold & Common Infrastructure

### Task 1: Maven Project & Spring Boot Bootstrap

**Files:**
- Create: `pom.xml`
- Create: `src/main/java/ai/businessintelligence/SbaiApplication.java`
- Create: `src/main/resources/application.yml`
- Create: `src/main/resources/application-dev.yml`
- Create: `src/main/resources/logback-spring.xml`

**Interfaces:**
- Consumes: nothing
- Produces: runnable Spring Boot application with all dependency declarations

- [ ] **Step 1: Create pom.xml**
```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.1.0-SNAPSHOT</version>
        <relativePath/>
    </parent>
    <groupId>com.sbai</groupId>
    <artifactId>sbai-ai-startup</artifactId>
    <version>1.0.0</version>
    <name>SBAI Backend</name>
    <description>Super Business Artificial Intelligence AI BI Platform</description>

    <properties>
        <java.version>21</java.version>
        <druid.version>1.2.23</druid.version>
        <clickhouse-jdbc.version>0.7.2</clickhouse-jdbc.version>
        <neo4j-jdbc.version>6.0.2</neo4j-jdbc.version>
        <jjwt.version>0.12.6</jjwt.version>
    </properties>

    <dependencies>
        <!-- Spring Boot Starters -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-websocket</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-mail</artifactId>
        </dependency>

        <!-- Database -->
        <dependency>
            <groupId>com.alibaba</groupId>
            <artifactId>druid-spring-boot-3-starter</artifactId>
            <version>${druid.version}</version>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>com.clickhouse</groupId>
            <artifactId>clickhouse-jdbc</artifactId>
            <version>${clickhouse-jdbc.version}</version>
        </dependency>
        <dependency>
            <groupId>org.neo4j</groupId>
            <artifactId>neo4j-jdbc</artifactId>
            <version>${neo4j-jdbc.version}</version>
        </dependency>
        <dependency>
            <groupId>org.elasticsearch.client</groupId>
            <artifactId>elasticsearch-rest-client</artifactId>
        </dependency>
        <dependency>
            <groupId>co.elastic.clients</groupId>
            <artifactId>elasticsearch-java</artifactId>
        </dependency>

        <!-- JWT -->
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>${jjwt.version}</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>${jjwt.version}</version>
            <scope>runtime</scope>
        </dependency>

        <!-- Utils -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
        <dependency>
            <groupId>org.apache.commons</groupId>
            <artifactId>commons-lang3</artifactId>
        </dependency>
        <dependency>
            <groupId>commons-io</groupId>
            <artifactId>commons-io</artifactId>
            <version>2.16.1</version>
        </dependency>

        <!-- Test -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>

    <repositories>
        <repository>
            <id>spring-snapshots</id>
            <name>Spring Snapshots</name>
            <url>https://repo.spring.io/snapshot</url>
            <snapshots>
                <enabled>true</enabled>
            </snapshots>
        </repository>
        <repository>
            <id>spring-milestones</id>
            <name>Spring Milestones</name>
            <url>https://repo.spring.io/milestone</url>
        </repository>
    </repositories>
</project>
```

- [ ] **Step 2: Create application.yml**
```yaml
server:
  port: 8080

spring:
  application:
    name: sbai-ai-startup
  profiles:
    active: dev

  datasource:
    druid:
      master:
        url: jdbc:mysql://localhost:3306/sbai_master?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai
        username: root
        password: root
        driver-class-name: com.mysql.cj.jdbc.Driver
        initial-size: 5
        min-idle: 5
        max-active: 20
      clickhouse:
        url: jdbc:clickhouse://localhost:8123/sbai_olap
        username: default
        password: ""
        driver-class-name: com.clickhouse.jdbc.ClickHouseDriver
        initial-size: 2
        min-idle: 2
        max-active: 10
      neo4j:
        url: jdbc:neo4j://localhost:7687
        username: neo4j
        password: password
        driver-class-name: org.neo4j.jdbc.Neo4jDriver

  data:
    redis:
      host: localhost
      port: 6379
      database: 0
      timeout: 3000ms
      lettuce:
        pool:
          max-active: 16
          max-idle: 8
          min-idle: 4

  elasticsearch:
    uris: http://localhost:9200

  jackson:
    date-format: yyyy-MM-dd HH:mm:ss
    time-zone: Asia/Shanghai
    default-property-inclusion: non_null

logging:
  level:
    ai.businessintelligence: DEBUG
    org.springframework.jdbc.core: DEBUG

jwt:
  secret: SBAI-Super Business Artificial Intelligence-JWT-Secret-Key-2026
  expiration: 86400000  # 24 hours
  refresh-expiration: 604800000  # 7 days
```

- [ ] **Step 3: Create SbaiApplication.java**
```java
package ai.businessintelligence;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class SbaiApplication {
    public static void main(String[] args) {
        SpringApplication.run(SbaiApplication.class, args);
    }
}
```

- [ ] **Step 4: Create directory structure**
```bash
mkdir -p src/main/java/ai/businessintelligence/{config,common,auth,datasource,etl,olap,visual,report,metric,ai,governance,notification,monitor,system,embed}
mkdir -p src/main/resources/db/mysql
mkdir -p src/test/java/ai/businessintelligence
```

---

### Task 2: Common Infrastructure (Response, Exception, Utils)

**Files:**
- Create: `src/main/java/ai/businessintelligence/common/ApiResponse.java`
- Create: `src/main/java/ai/businessintelligence/common/BusinessException.java`
- Create: `src/main/java/ai/businessintelligence/common/ErrorCode.java`
- Create: `src/main/java/ai/businessintelligence/common/PageResult.java`
- Create: `src/main/java/ai/businessintelligence/common/BaseEntity.java`

**Interfaces:**
- Consumes: nothing
- Produces: `ApiResponse<T>`, `BusinessException`, `ErrorCode`, `PageResult<T>`, `BaseEntity`

- [ ] **Step 1: Create ApiResponse.java**
```java
package ai.businessintelligence.common;

import lombok.Data;
import java.time.Instant;

@Data
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;
    private long timestamp;
    private String requestId;

    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.code = 200;
        resp.message = "success";
        resp.data = data;
        resp.timestamp = Instant.now().toEpochMilli();
        return resp;
    }

    public static <T> ApiResponse<T> success() {
        return success(null);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.code = code;
        resp.message = message;
        resp.timestamp = Instant.now().toEpochMilli();
        return resp;
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode) {
        return error(errorCode.getCode(), errorCode.getMessage());
    }
}
```

- [ ] **Step 2: Create ErrorCode.java**
```java
package ai.businessintelligence.common;

import lombok.Getter;

@Getter
public enum ErrorCode {
    SUCCESS(200, "success"),
    // Auth (01)
    UNAUTHORIZED(010001, "未登录或token已过期"),
    FORBIDDEN(010002, "无权限访问"),
    INVALID_TOKEN(010003, "无效的token"),
    LOGIN_FAILED(010004, "用户名或密码错误"),
    ACCOUNT_LOCKED(010005, "账户已锁定"),
    // DataSource (02)
    CONNECTION_FAILED(020001, "数据源连接失败"),
    DATASOURCE_NOT_FOUND(020002, "数据源不存在"),
    QUERY_FAILED(020003, "查询执行失败"),
    // Common (99)
    BAD_REQUEST(990001, "请求参数错误"),
    NOT_FOUND(990002, "资源不存在"),
    INTERNAL_ERROR(990003, "服务器内部错误"),
    VALIDATION_FAILED(990004, "参数校验失败");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
```

- [ ] **Step 3: Create BusinessException.java**
```java
package ai.businessintelligence.common;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
```

- [ ] **Step 4: Create PageResult.java**
```java
package ai.businessintelligence.common;

import lombok.Data;
import java.util.List;

@Data
public class PageResult<T> {
    private List<T> records;
    private long total;
    private int page;
    private int size;
    private int pages;

    public static <T> PageResult<T> of(List<T> records, long total, int page, int size) {
        PageResult<T> result = new PageResult<>();
        result.records = records;
        result.total = total;
        result.page = page;
        result.size = size;
        result.pages = (int) Math.ceil((double) total / size);
        return result;
    }
}
```

- [ ] **Step 5: Create BaseEntity.java**
```java
package ai.businessintelligence.common;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class BaseEntity {
    private Long id;
    private Long tenantId;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private Integer deleted;
}
```

---

### Task 3: Multi-Datasource Configuration

**Files:**
- Create: `src/main/java/ai/businessintelligence/config/DruidConfig.java`
- Create: `src/main/java/ai/businessintelligence/config/DataSourceContextHolder.java`
- Create: `src/main/java/ai/businessintelligence/config/DataSourceRouter.java`
- Create: `src/main/java/ai/businessintelligence/config/RedisConfig.java`
- Create: `src/main/java/ai/businessintelligence/config/ElasticsearchConfig.java`
- Create: `src/main/java/ai/businessintelligence/config/WebMvcConfig.java`
- Create: `src/main/java/ai/businessintelligence/config/GlobalExceptionHandler.java`

**Interfaces:**
- Consumes: `application.yml` datasource config
- Produces: configured `DataSource` beans (master, clickhouse, neo4j), `RedisTemplate`, `ElasticsearchClient`, exception handler

- [ ] **Step 1: Create DruidConfig.java**
```java
package ai.businessintelligence.config;

import com.alibaba.druid.spring.boot3.autoconfigure.DruidDataSourceBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class DruidConfig {

    public static final String MASTER = "master";
    public static final String CLICKHOUSE = "clickhouse";
    public static final String NEO4J = "neo4j";

    @Bean(MASTER)
    @Primary
    @ConfigurationProperties("spring.datasource.druid")
    public DataSource masterDataSource() {
        return DruidDataSourceBuilder.create().build();
    }

    @Bean(CLICKHOUSE)
    @ConfigurationProperties("spring.datasource.druid.clickhouse")
    public DataSource clickhouseDataSource() {
        return DruidDataSourceBuilder.create().build();
    }

    @Bean(NEO4J)
    @ConfigurationProperties("spring.datasource.druid.neo4j")
    public DataSource neo4jDataSource() {
        return DruidDataSourceBuilder.create().build();
    }

    @Bean
    public DataSource dynamicDataSource(
            @Qualifier(MASTER) DataSource master,
            @Qualifier(CLICKHOUSE) DataSource clickhouse,
            @Qualifier(NEO4J) DataSource neo4j) {
        DynamicRoutingDataSource routing = new DynamicRoutingDataSource();
        Map<Object, Object> map = new HashMap<>();
        map.put(MASTER, master);
        map.put(CLICKHOUSE, clickhouse);
        map.put(NEO4J, neo4j);
        routing.setDefaultTargetDataSource(master);
        routing.setTargetDataSources(map);
        return routing;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dynamicDataSource) {
        return new JdbcTemplate(dynamicDataSource);
    }

    static class DynamicRoutingDataSource extends AbstractRoutingDataSource {
        @Override
        protected Object determineCurrentLookupKey() {
            return DataSourceContextHolder.getDataSource();
        }
    }
}
```

- [ ] **Step 2: Create DataSourceContextHolder.java**
```java
package ai.businessintelligence.config;

public class DataSourceContextHolder {
    private static final ThreadLocal<String> CONTEXT = new ThreadLocal<>();

    public static void setDataSource(String dataSource) {
        CONTEXT.set(dataSource);
    }

    public static String getDataSource() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }
}
```

- [ ] **Step 3: Create RedisConfig.java**
```java
package ai.businessintelligence.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL, JsonTypeInfo.As.PROPERTY);

        Jackson2JsonRedisSerializer<Object> serializer =
                new Jackson2JsonRedisSerializer<>(mapper, Object.class);

        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(serializer);
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(serializer);
        template.afterPropertiesSet();
        return template;
    }
}
```

- [ ] **Step 4: Create ElasticsearchConfig.java**
```java
package ai.businessintelligence.config;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ElasticsearchConfig {

    @Value("${spring.elasticsearch.uris}")
    private String uris;

    @Bean
    public ElasticsearchClient elasticsearchClient() {
        HttpHost host = HttpHost.create(uris);
        RestClient restClient = RestClient.builder(host).build();
        ElasticsearchTransport transport = new RestClientTransport(restClient, new JacksonJsonpMapper());
        return new ElasticsearchClient(transport);
    }
}
```

- [ ] **Step 5: Create WebMvcConfig.java**
```java
package ai.businessintelligence.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
```

- [ ] **Step 6: Create GlobalExceptionHandler.java**
```java
package ai.businessintelligence.config;

import ai.businessintelligence.common.ApiResponse;
import ai.businessintelligence.common.BusinessException;
import ai.businessintelligence.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleBusinessException(BusinessException e) {
        log.warn("Business exception: code={}, message={}", e.getCode(), e.getMessage());
        return ApiResponse.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = fieldError != null ? fieldError.getDefaultMessage() : "参数校验失败";
        return ApiResponse.error(ErrorCode.VALIDATION_FAILED.getCode(), message);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleException(Exception e) {
        log.error("Unexpected error", e);
        return ApiResponse.error(ErrorCode.INTERNAL_ERROR);
    }
}
```

---

### Task 4: Auth Module (JWT + Spring Security + RBAC)

**Files:**
- Create: `src/main/java/ai/businessintelligence/auth/entity/User.java`
- Create: `src/main/java/ai/businessintelligence/auth/entity/Role.java`
- Create: `src/main/java/ai/businessintelligence/auth/entity/Permission.java`
- Create: `src/main/java/ai/businessintelligence/auth/dao/UserDao.java`
- Create: `src/main/java/ai/businessintelligence/auth/dao/RoleDao.java`
- Create: `src/main/java/ai/businessintelligence/auth/service/AuthService.java`
- Create: `src/main/java/ai/businessintelligence/auth/service/UserDetailsServiceImpl.java`
- Create: `src/main/java/ai/businessintelligence/auth/controller/AuthController.java`
- Create: `src/main/java/ai/businessintelligence/auth/controller/UserController.java`
- Create: `src/main/java/ai/businessintelligence/auth/dto/LoginRequest.java`
- Create: `src/main/java/ai/businessintelligence/auth/dto/LoginResponse.java`
- Create: `src/main/java/ai/businessintelligence/auth/dto/RegisterRequest.java`
- Create: `src/main/java/ai/businessintelligence/config/JwtProvider.java`
- Create: `src/main/java/ai/businessintelligence/config/JwtAuthFilter.java`
- Create: `src/main/java/ai/businessintelligence/config/SecurityConfig.java`
- Create: `src/main/java/ai/businessintelligence/config/RedisService.java`

- [ ] **Step 1: Auth entity, DAO, service, controller**
- [ ] **Step 2: JWT provider, filter, security config**
- [ ] **Step 3: Auth API endpoints**

---

### Task 5: DataSource Module

**Files:**
- Create: `src/main/java/ai/businessintelligence/datasource/entity/DataSourceConfig.java`
- Create: `src/main/java/ai/businessintelligence/datasource/entity/DataSourceType.java`
- Create: `src/main/java/ai/businessintelligence/datasource/dao/DataSourceDao.java`
- Create: `src/main/java/ai/businessintelligence/datasource/service/DataSourceService.java`
- Create: `src/main/java/ai/businessintelligence/datasource/service/ConnectionPoolManager.java`
- Create: `src/main/java/ai/businessintelligence/datasource/controller/DataSourceController.java`
- Create: `src/main/java/ai/businessintelligence/datasource/spi/DataSourceAdapter.java`
- Create: `src/main/java/ai/businessintelligence/datasource/spi/MysqlAdapter.java`
- Create: `src/main/java/ai/businessintelligence/datasource/spi/PostgresqlAdapter.java`

---

### Task 6: Visual Dashboard Module

**Files:**
- Create: `src/main/java/ai/businessintelligence/visual/entity/Dashboard.java`
- Create: `src/main/java/ai/businessintelligence/visual/entity/Chart.java`
- Create: `src/main/java/ai/businessintelligence/visual/dao/DashboardDao.java`
- Create: `src/main/java/ai/businessintelligence/visual/dao/ChartDao.java`
- Create: `src/main/java/ai/businessintelligence/visual/service/DashboardService.java`
- Create: `src/main/java/ai/businessintelligence/visual/controller/DashboardController.java`

---

### Task 7: OLAP Module

**Files:**
- Create: `src/main/java/ai/businessintelligence/olap/entity/CubeDefinition.java`
- Create: `src/main/java/ai/businessintelligence/olap/dao/OlapDao.java`
- Create: `src/main/java/ai/businessintelligence/olap/service/OlapService.java`
- Create: `src/main/java/ai/businessintelligence/olap/controller/OlapController.java`

---

### Task 8: AI Agent Module

**Files:**
- Create: `src/main/java/ai/businessintelligence/ai/entity/AiSession.java`
- Create: `src/main/java/ai/businessintelligence/ai/entity/AiMessage.java`
- Create: `src/main/java/ai/businessintelligence/ai/dao/AiDao.java`
- Create: `src/main/java/ai/businessintelligence/ai/service/AiAgentService.java`
- Create: `src/main/java/ai/businessintelligence/ai/service/Nl2SqlService.java`
- Create: `src/main/java/ai/businessintelligence/ai/controller/AiController.java`

---

### Task 9: ETL Module

**Files:**
- Create: `src/main/java/ai/businessintelligence/etl/entity/EtlPipeline.java`
- Create: `src/main/java/ai/businessintelligence/etl/entity/EtlTaskRun.java`
- Create: `src/main/java/ai/businessintelligence/etl/dao/EtlDao.java`
- Create: `src/main/java/ai/businessintelligence/etl/service/EtlService.java`
- Create: `src/main/java/ai/businessintelligence/etl/controller/EtlController.java`

---

### Task 10: Report & Metric Modules

**Files:**
- Create: report entity, DAO, service, controller
- Create: metric entity, DAO, service, controller

---

### Task 11: Data Governance Module

**Files:**
- Create: governance entity, DAO, service, controller
- Create: lineage service (Neo4j)

---

### Task 12: System Management Module

**Files:**
- Create: system config, tenant, audit log entity/DAO/service/controller

---

### Phase 2: Database Scripts

### Task 13: MySQL DDL Scripts

**Files:**
- Create: `src/main/resources/db/mysql/schema.sql`

---

### Phase 3: Frontend Integration

### Task 14: Vue Frontend API Integration

- Add axios
- Add Pinia
- Create api modules
- Replace mock data with real API calls
- Add auth flow

---

### Phase 4: Testing

### Task 15: Integration Tests
- Test auth flow
- Test CRUD APIs
