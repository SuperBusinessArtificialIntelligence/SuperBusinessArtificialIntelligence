# sbai-shot：无头浏览器截图 sidecar
# 基础镜像内置 Playwright + Chromium（依赖引入须过 SCA：镜像体积约 1.5GB，
# 内网镜像仓库需同步 mcr.microsoft.com/playwright:1.49.0-noble）
FROM mcr.microsoft.com/playwright:v1.49.0-noble

WORKDIR /app
COPY package.json ./
# 内网环境走内部 npm 镜像（团队规范：外部依赖走内网镜像）
RUN npm install --omit=dev --registry=${NPM_MIRROR:-https://registry.npmmirror.com}

COPY server.js ./
ENV NODE_ENV=production
# SHOT_SECRET 必须由 {env:} 注入，缺失即退出（防默认密钥）
ENV SHOT_SECRET=
USER pwuser
EXPOSE 9500
HEALTHCHECK --interval=30s --timeout=5s CMD wget -qO- http://127.0.0.1:9500/healthz || exit 1
CMD ["node", "server.js"]
