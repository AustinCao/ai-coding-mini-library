#!/usr/bin/env bash
# sync-casespec.sh — 从书仓库同步 CASESPEC.md
# 使用：bash scripts/sync-casespec.sh [BOOK_REPO_PATH]
set -euo pipefail

BOOK_REPO="${1:-../ai-book-cc_opus47}"
SRC="$BOOK_REPO/meta/CASESPEC.md"
DST="$(cd "$(dirname "$0")/.." && pwd)/CASESPEC.md"

if [[ ! -f "$SRC" ]]; then
  echo "❌ 找不到书仓库 CASESPEC：$SRC"
  echo "   用法：bash scripts/sync-casespec.sh /path/to/ai-book-cc_opus47"
  exit 1
fi

cp "$SRC" "$DST"
echo "✅ CASESPEC.md 已同步"
echo "   来源：$SRC"
echo "   目标：$DST"
echo "   时间：$(date '+%Y-%m-%d %H:%M:%S')"
