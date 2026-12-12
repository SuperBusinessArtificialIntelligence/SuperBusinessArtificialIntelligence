# SBAI 前端镜像：Vite 构建 + Nginx 托管（/api/v1 反代 backend）
FROM node:22-alpine AS build
WORKDIR /build
COPY sbai-vue-startup/package.json sbai-vue-startup/package-lock.json* ./
RUN npm ci || npm install
COPY sbai-vue-startup/ ./
ARG VITE_API_BASE=/api/v1
ENV VITE_API_BASE=$VITE_API_BASE
RUN npm run build

FROM nginx:1.27-alpine
COPY --from=build /build/dist /usr/share/nginx/html
COPY sbai-vue-startup/nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
