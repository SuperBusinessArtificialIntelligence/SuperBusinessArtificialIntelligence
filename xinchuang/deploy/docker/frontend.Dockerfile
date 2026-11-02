# Super Business Artificial Intelligence 前端镜像（静态 dist → nginx）
# 国产化环境：基础镜像可替换为国产 nginx 镜像（见清单 L2-006）
FROM nginx:1.27-alpine

COPY frontend/ /usr/share/nginx/html/
COPY nginx/nginx.container.conf /etc/nginx/nginx.conf

EXPOSE 80
