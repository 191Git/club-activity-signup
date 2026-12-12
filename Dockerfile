# syntax=docker/dockerfile:1
# ============================================================
# 三阶段构建：前端 → 后端（合并 dist）→ 精简 JRE 运行
# ============================================================

# ---------- Stage 1：构建 Vue 前端 ----------
FROM node:20-slim AS frontend-build
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --cache /tmp/npm-cache --prefer-offline
COPY frontend/ ./
RUN npm run build

# ---------- Stage 2：构建 Spring Boot 后端（把 dist 放进 static） ----------
FROM maven:3.9-eclipse-temurin-21 AS backend-build
WORKDIR /build
COPY backend/ ./
COPY --from=frontend-build /app/dist ./src/main/resources/static/
RUN mvn -B -DskipTests package

# ---------- Stage 3：运行时（只保留 jar） ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend-build /build/target/club-activity-signup-1.0.0.jar app.jar
# spa profile：旧页面控制器关闭，改为转发 index.html；端口与上传目录走环境变量
ENV SPRING_PROFILES_ACTIVE=spa \
    SERVER_PORT=8080 \
    UPLOAD_DIR=/app/uploads
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
