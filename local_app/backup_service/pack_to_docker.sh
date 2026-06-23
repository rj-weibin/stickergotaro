#!/bin/bash

cd "$(dirname "$0")"

echo "====================================="
echo "📦 正在打包 磁贴成长纪 备份服务..."
echo "====================================="

# 构建 Docker 镜像
docker build -t stickergo-backup-service:latest .

echo ""
echo "✅ 构建完成！镜像名称: stickergo-backup-service:latest"
echo "👉 现在你可以直接在 Docker Desktop 中找到这该镜像并点击 'Run' 运行。"
echo "👉 或者执行以下命令启动："
echo "   docker run -d --name stickergo-backup -p 8765:8765 stickergo-backup-service:latest"
echo "====================================="