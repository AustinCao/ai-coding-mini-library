#!/usr/bin/env bash
# =============================================================================
# scripts/nightly.sh — mini-library 夜跑回归管线
#
# 对应书第八章"Harness"与第九章"团队规范即缰绳"中的"夜间回归管线"实操示例。
#
# 功能：
#   1. 运行 mvn test（Java 单测，仅 Mockito 层，不需要 Docker）
#   2. 运行 harness/runtime/runner.py --all（golden case 语义断言）
#   3. 生成 Markdown 报告到 eval/out/report-<date>.md
#   4. 若有失败项，以非零 exit code 退出（触发 CI 告警 / 本地 cron 邮件）
#
# 用法：
#   bash scripts/nightly.sh                  # mock 模式（默认，无需 API Key）
#   LLM_PROVIDER=openai_compatible bash scripts/nightly.sh   # 真实 API
#
# 本地 cron 示例（每晚 02:00 跑，日志写到 logs/）：
#   0 2 * * * cd /path/to/ai-coding-mini-library && bash scripts/nightly.sh >> logs/nightly.log 2>&1
# =============================================================================

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DATE="$(date '+%Y-%m-%d')"
REPORT_DIR="${REPO_ROOT}/eval/out"
REPORT_FILE="${REPORT_DIR}/report-${DATE}.md"
PROVIDER="${LLM_PROVIDER:-mock}"

# ── 颜色输出 ──────────────────────────────────────────────────────────────────
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m'

info()    { echo -e "${GREEN}[nightly]${NC} $*"; }
warn()    { echo -e "${YELLOW}[nightly]${NC} $*"; }
error()   { echo -e "${RED}[nightly]${NC} $*" >&2; }

# ── 初始化 ────────────────────────────────────────────────────────────────────
mkdir -p "${REPORT_DIR}"
FAILED=0

info "===== mini-library 夜跑回归 ${DATE} (provider=${PROVIDER}) ====="

# ── Step 1：Java 单测 ─────────────────────────────────────────────────────────
info "[1/3] 运行 mvn test（Mockito 层，跳过 integration tag）..."

MVN_LOG="${REPORT_DIR}/mvn-${DATE}.log"
cd "${REPO_ROOT}/app"

if mvn test -q 2>&1 | tee "${MVN_LOG}"; then
    info "[1/3] mvn test ✅ PASS"
    MVN_STATUS="✅ PASS"
else
    error "[1/3] mvn test ❌ FAIL  (详见 ${MVN_LOG})"
    MVN_STATUS="❌ FAIL"
    FAILED=$((FAILED + 1))
fi

cd "${REPO_ROOT}"

# ── Step 2：Python 依赖检查 ───────────────────────────────────────────────────
info "[2/3] 检查 Python 依赖..."
PYTHON="${PYTHON:-python3}"

if ! "${PYTHON}" -c "import yaml, rich, openai" 2>/dev/null; then
    warn "Python 依赖不完整，尝试安装..."
    "${PYTHON}" -m pip install -q -r "${REPO_ROOT}/eval/scripts/requirements.txt"
fi

# ── Step 3：Harness 语义断言 ─────────────────────────────────────────────────
info "[3/3] 运行 harness golden case 断言（provider=${PROVIDER})..."

HARNESS_LOG="${REPORT_DIR}/harness-${DATE}.log"
SUMMARY_JSON="${REPORT_DIR}/summary.json"

if "${PYTHON}" "${REPO_ROOT}/harness/runtime/runner.py" \
        --all \
        --provider "${PROVIDER}" \
        2>&1 | tee "${HARNESS_LOG}"; then
    info "[3/3] harness ✅ 全部通过"
    HARNESS_STATUS="✅ PASS"
else
    error "[3/3] harness ❌ 存在失败用例  (详见 ${HARNESS_LOG})"
    HARNESS_STATUS="❌ FAIL"
    FAILED=$((FAILED + 1))
fi

# ── 生成 Markdown 报告 ────────────────────────────────────────────────────────
info "生成报告: ${REPORT_FILE}"

{
    echo "# mini-library 夜跑报告 — ${DATE}"
    echo ""
    echo "> provider: \`${PROVIDER}\`  "
    echo "> 生成时间: $(date '+%Y-%m-%d %H:%M:%S')"
    echo ""
    echo "## 汇总"
    echo ""
    echo "| 检查项 | 结果 |"
    echo "| --- | --- |"
    echo "| Java 单测 (mvn test) | ${MVN_STATUS} |"
    echo "| Harness 语义断言 | ${HARNESS_STATUS} |"
    echo ""

    # 读 summary.json（如果存在）
    if [ -f "${SUMMARY_JSON}" ]; then
        echo "## Harness 详情"
        echo ""
        echo '```json'
        cat "${SUMMARY_JSON}"
        echo '```'
        echo ""
    fi

    if [ "${FAILED}" -gt 0 ]; then
        echo "## ❌ 存在 ${FAILED} 个失败项，请查看上方日志文件"
    else
        echo "## ✅ 全部检查通过"
    fi
} > "${REPORT_FILE}"

# ── 结束 ──────────────────────────────────────────────────────────────────────
if [ "${FAILED}" -gt 0 ]; then
    error "夜跑完成，${FAILED} 个失败项。报告: ${REPORT_FILE}"
    exit 1
else
    info "夜跑完成，全部通过。报告: ${REPORT_FILE}"
    exit 0
fi
