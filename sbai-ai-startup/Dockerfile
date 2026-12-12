# SBAI 后端镜像（多阶段构建；生产建议使用信创认证 JDK 21 基础镜像重建）
# 构建要求：JDK 21（CI/生产）；本机开发验证可用 -Djava.version=17 覆盖
FROM maven:3.8.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY sbai-ai-startup/pom.xml .
RUN mvn -B dependency:go-offline -q || true
COPY sbai-ai-startup/src ./src
RUN mvn -B clean package -DskipTests -q

FROM eclipse-temurin:21-jre
WORKDIR /app
# 硬化：非 root 运行
RUN useradd -r -u 10001 sbai
COPY --from=build /build/target/*.jar app.jar
USER sbai
EXPOSE 8080
# 密钥一律 {env:VAR} 注入，禁止写入镜像
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
