#!/usr/bin/env python3
"""
harness/runtime/runner.py — Runtime 主循环

职责：编排 Memory / Tools / Planner / Review 四个组件，
      对一个 golden case 执行"生成 → 检查 → 重试"循环。

对应书第八章"Harness 最小五要素 — ② Runtime"：
  Runtime 是 Harness 的"大脑"：它不做业务判断，
  只负责把其他组件串联成一个可重复执行的流程。

用法：
  # mock 模式（无需 API Key）
  python harness/runtime/runner.py --case eval/golden/UC-01-happy --provider mock

  # 真实 API
  python harness/runtime/runner.py --case eval/golden/UC-01-happy --provider openai_compatible

  # 批量运行所有 golden cases（供 nightly.sh 调用）
  python harness/runtime/runner.py --all --provider mock
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path

# ── 把仓库根目录加到 sys.path，使跨目录 import 正常工作 ──────────────────────
_REPO_ROOT = Path(__file__).resolve().parent.parent.parent
sys.path.insert(0, str(_REPO_ROOT))

from harness.memory.session_store import SessionStore
from harness.memory.context_builder import ContextBuilder
from harness.tools.code_validator import extract_java_blocks, run_assertions
from harness.planner.task_planner import TaskPlanner
from harness.review.review_agent import ReviewAgent

from eval.scripts.llm_client import LLMClient  # type: ignore[import]

MAX_RETRY = 3  # 最多重试次数（包含第一次）


def run_case(case_dir: str, provider: str, model: str | None) -> dict:
    """
    对单个 golden case 执行完整的生成→检查→重试循环。

    Returns:
        结果 dict，包含 passed / score / attempts / cost_usd / elapsed_s
    """
    case_path = Path(case_dir)
    case_id = case_path.name

    store = SessionStore(case_id, out_dir=str(_REPO_ROOT / "eval" / "out"))
    builder = ContextBuilder(repo_root=str(_REPO_ROOT))
    reviewer = ReviewAgent()
    client = LLMClient(provider=provider, model=model)

    feedback: str | None = None
    result: dict = {}

    for attempt in range(1, MAX_RETRY + 1):
        # 1. 组装 Prompt（重试时追加反馈）
        prompt = builder.build(case_id, retry_feedback=feedback)
        store.append("prompt", {"attempt": attempt, "length": len(prompt)})

        # 2. 调 LLM（mock provider 需要 case_id 找到 fixture 文件）
        t0 = time.time()
        llm_resp = client.generate(prompt, case_id=case_id)
        elapsed = time.time() - t0
        store.append("response", {
            "attempt": attempt,
            "provider": provider,
            "elapsed_s": round(elapsed, 2),
            "tokens": llm_resp.get("usage", {}),
            "output_preview": llm_resp["output"][:200],
        })

        # 3. 提取代码
        code_blocks = extract_java_blocks(llm_resp["output"])
        code = "\n\n".join(code_blocks)

        # 4. 运行断言
        assertion_result = run_assertions(str(case_path), code)
        store.append("assertion", {"attempt": attempt, "result": assertion_result})

        # 5. Review
        review = reviewer.review(assertion_result)
        store.append("review", {
            "attempt": attempt,
            "passed": review.passed,
            "score": review.score,
        })

        result = {
            "case_id": case_id,
            "passed": review.passed,
            "score": review.score,
            "attempts": attempt,
            "session_file": store.path,
            "cost_usd": llm_resp.get("cost_usd", 0.0),
        }

        if review.passed:
            break

        # 6. 未通过：生成反馈，进入下一轮
        feedback = review.feedback
        if attempt < MAX_RETRY:
            store.append("feedback", {"attempt": attempt, "feedback": feedback})

    return result


def run_all(provider: str, model: str | None, case_ids: list[str] | None) -> list[dict]:
    """批量运行所有（或指定）golden cases。"""
    planner = TaskPlanner(golden_dir=str(_REPO_ROOT / "eval" / "golden"))
    tasks = planner.plan(case_ids=case_ids)

    if not tasks:
        print("[runner] 没有找到 golden cases，请检查 eval/golden/ 目录", file=sys.stderr)
        return []

    results = []
    for task in tasks:
        print(f"[runner] 运行: {task.case_id} ...", end=" ", flush=True)
        r = run_case(
            str(_REPO_ROOT / "eval" / "golden" / task.case_id),
            provider=provider,
            model=model,
        )
        status = "✅ PASS" if r["passed"] else f"❌ FAIL (score={r['score']:.0%})"
        print(f"{status}  attempts={r['attempts']}")
        results.append(r)

    return results


def _print_summary(results: list[dict]) -> None:
    total = len(results)
    passed = sum(1 for r in results if r["passed"])
    total_cost = sum(r.get("cost_usd", 0.0) for r in results)
    avg_score = sum(r["score"] for r in results) / total if total else 0

    print("\n" + "=" * 60)
    print(f"  通过率:  {passed}/{total}  ({passed/total:.0%})")
    print(f"  平均分:  {avg_score:.1%}")
    print(f"  API 成本: ${total_cost:.4f}")
    print("=" * 60)

    # 输出结构化 JSON（供 nightly.sh 解析）
    summary = {
        "total": total,
        "passed": passed,
        "pass_rate": round(passed / total, 4) if total else 0,
        "avg_score": round(avg_score, 4),
        "total_cost_usd": round(total_cost, 6),
        "details": results,
    }
    out_path = _REPO_ROOT / "eval" / "out" / "summary.json"
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(summary, ensure_ascii=False, indent=2))
    print(f"\n  详细报告: {out_path}")


def main() -> None:
    parser = argparse.ArgumentParser(description="mini-library Harness Runtime")
    parser.add_argument("--case", help="指定 golden case 目录路径（单个运行）")
    parser.add_argument("--all", action="store_true", help="运行所有 golden cases")
    parser.add_argument("--cases", nargs="+", help="指定多个 case ID")
    parser.add_argument("--provider", default="mock",
                        choices=["mock", "openai_compatible", "anthropic"],
                        help="LLM 提供商（默认 mock）")
    parser.add_argument("--model", default=None, help="指定模型名称")
    args = parser.parse_args()

    if args.case:
        result = run_case(args.case, provider=args.provider, model=args.model)
        print(json.dumps(result, ensure_ascii=False, indent=2))
        sys.exit(0 if result["passed"] else 1)
    elif args.all or args.cases:
        results = run_all(
            provider=args.provider,
            model=args.model,
            case_ids=args.cases,
        )
        _print_summary(results)
        all_passed = all(r["passed"] for r in results)
        sys.exit(0 if all_passed else 1)
    else:
        parser.print_help()
        sys.exit(1)


if __name__ == "__main__":
    main()
