# Form Management 后端镜像（Spring Boot 3 / Java 21 运行环境，兼容信创 JDK 替换）
# 国产化环境：基础镜像可替换为毕昇 JDK / 麒麟·统信提供的 openjdk:21 镜像（见清单 L2-001）
FROM eclipse-temurin:21-jre

# HEALTHCHECK 依赖 curl：temurin:21-jre 不自带，显式安装
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY formdata/dafengqi-formdata-seed-1.0.3.jar /app/dafengqi-formdata-seed-1.0.3.jar

ENV TZ=Asia/Shanghai \
    SPRING_PROFILES_ACTIVE=default

EXPOSE 8083

HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD curl -fsS http://127.0.0.1:8083/api/form/list || exit 1

ENTRYPOINT ["java", "-Xms512m", "-Xmx1024m", "-jar", "/app/dafengqi-formdata-seed-1.0.3.jar"]
