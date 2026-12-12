#!/usr/bin/env bash
# ============================================================
# 备份脚本：MySQL 数据 + 上传目录，保留最近 7 天
# 使用：chmod +x scripts/backup.sh && ./scripts/backup.sh
# ============================================================
set -euo pipefail

cd "$(dirname "$0")/.."

# 读取 .env（DB_PASSWORD / SERVER_PORT 等）
if [ -f .env ]; then
  set -a
  # shellcheck disable=SC1091
  . ./.env
  set +a
fi

: "${DB_PASSWORD:?缺少 DB_PASSWORD，请先在 .env 中配置}"
DATE="$(date +%Y%m%d_%H%M%S)"
mkdir -p backups

echo "[1/3] 备份 MySQL 数据库 club_signup ..."
docker compose exec -T mysql mysqldump -uroot -p"${DB_PASSWORD}" \
  --default-character-set=utf8mb4 --single-transaction --routines --triggers \
  club_signup > "backups/db_${DATE}.sql"

echo "[2/3] 打包上传目录 /app/uploads ..."
docker compose exec -T app tar czf - -C /app uploads > "backups/uploads_${DATE}.tar.gz"

echo "[3/3] 清理 7 天前的备份 ..."
find backups -type f -mtime +7 -delete

echo "备份完成：backups/db_${DATE}.sql、backups/uploads_${DATE}.tar.gz"
