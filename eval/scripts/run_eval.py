#!/usr/bin/env python3
"""
run_eval.py — 黄金集评测入口
用法：
  python eval/scripts/run_eval.py                          # 跑全部 golden，mock provider
  python eval/scripts/run_eval.py --case UC-01-happy       # 只跑一条
  python eval/scripts/run_eval.py --provider openai_compatible  # 真调 API

输出：eval/out/<date>/report.md + metrics.json
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from dataclasses import asdict
from datetime import date
from pathlib import Path

import yaml
from dotenv import load_dotenv
from rich.console import Console
from rich.table import Table

load_dotenv()

# 把仓库根加入 path
REPO_ROOT = Path(__file__).parent.parent.parent
sys.path.insert(0, str(REPO_ROOT / "eval" / "scripts"))

from llm_client import call, LLMResponse
from assertions import run_assertions, CaseResult

console = Console()

GOLDEN_DIR = REPO_ROOT / "eval" / "golden"
OUT_DIR    = REPO_ROOT / "eval" / "out" / str(date.today())


def load_golden_cases(case_filter: str | None) -> list[Path]:
    cases = sorted(GOLDEN_DIR.iterdir()) if GOLDEN_DIR.exists() else []
    cases = [c for c in cases if c.is_dir()]
    if case_filter:
        cases = [c for c in cases if c.name == case_filter]
    return cases


def build_prompt(case_dir: Path, input_data: dict) -> str:
    """
    把 input.json 里的字段填入 4-segment 模板，产出最终 Prompt。
    P0 阶段做简单拼接；P1 阶段接 prompts/task-templates/4-segment.md。
    """
    task = input_data.get("task", "")
    rules = "\n".join(f"  - {r}" for r in input_data.get("business_rules", []))
    sigs = json.dumps(input_data.get("class_signatures", {}), ensure_ascii=False, indent=2)
    seed = json.dumps(input_data.get("seed", {}), ensure_ascii=False)

    return f"""# 角色
你是一名 mini-library 项目的 Java 后端工程师，严格遵守《阿里巴巴 Java 开发手册》。
项目栈：Spring Boot 3.x + Spring MVC + MyBatis 3.5。代码必须通过项目 checkstyle 与 spotbugs。

# 输入
{task}
业务规则：
{rules}
已有类签名（不得修改）：
{sigs}
数据 seed：{seed}

# 约束
[C1] Controller 只调 Service，禁调 Mapper。
[C2] 返回 Result<T>；禁自创响应体。
[C3] 业务异常抛 BizException；Controller 不 try-catch。
[C4] Service 写操作加 @Transactional(rollbackFor = Exception.class)。
[C5] 日志用 SLF4J {{}} 占位符；禁 printStackTrace。
[C6] 必须给 BorrowServiceTest：至少 1 happy + 2 异常分支。

# 输出
只出代码，不出解释。按以下顺序 3 个 ```java 代码块：
1. BorrowController.java
2. BorrowService.java
3. BorrowServiceTest.java（JUnit5 + Mockito）
包路径完整（com.mini.library.xxx）。如任何约束无法满足，停止输出并说明原因。"""


def run_one_case(case_dir: Path) -> tuple[CaseResult, LLMResponse]:
    case_id = case_dir.name

    input_path    = case_dir / "input.json"
    expected_path = case_dir / "expected.json"

    if not input_path.exists() or not expected_path.exists():
        console.print(f"[yellow]⚠ 跳过 {case_id}：缺少 input.json 或 expected.json[/yellow]")
        return CaseResult(case_id=case_id, passed=False, failure_summary="缺少必要文件"), None

    input_data = json.loads(input_path.read_text())
    expected   = json.loads(expected_path.read_text())

    prompt   = build_prompt(case_dir, input_data)
    response = call(prompt, case_id=case_id)

    result = run_assertions(case_id, response.content, expected)
    return result, response


def write_report(results: list[CaseResult], responses: list[LLMResponse | None], out_dir: Path) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)

    total     = len(results)
    passed    = sum(1 for r in results if r.passed)
    pass_rate = passed / total * 100 if total else 0

    # ── Markdown 报告 ───────────────────────────────────────────────────────
    report_lines = [
        f"# 评测报告 · {date.today()}",
        "",
        f"**通过率：{passed}/{total} = {pass_rate:.1f}%**",
        "",
        f"Provider: `{os.getenv('LLM_PROVIDER', 'mock')}`  "
        f"Model: `{os.getenv('LLM_MODEL', 'mock')}`",
        "",
        "## 逐条结果",
        "",
    ]
    for r in results:
        icon = "✅" if r.passed else "❌"
        report_lines.append(f"### {icon} {r.case_id}")
        if not r.passed:
            report_lines.append(f"> 失败原因：{r.failure_summary}")
        for ar in r.results:
            mark = "✓" if ar.passed else "✗"
            report_lines.append(f"- [{mark}] {ar.name}" + (f"  ← {ar.detail}" if ar.detail else ""))
        report_lines.append("")

    # ── 成本汇总 ───────────────────────────────────────────────────────────
    total_cost = sum(resp.cost_usd for resp in responses if resp)
    total_in   = sum(resp.input_tokens for resp in responses if resp)
    total_out  = sum(resp.output_tokens for resp in responses if resp)
    report_lines += [
        "## Token & 成本（按书第十三章口径）",
        "",
        f"| 项 | 值 |",
        f"|---|---|",
        f"| 输入 token | {total_in:,} |",
        f"| 输出 token | {total_out:,} |",
        f"| 总成本估算 | ${total_cost:.4f} |",
        "",
    ]

    report_path = out_dir / "report.md"
    report_path.write_text("\n".join(report_lines), encoding="utf-8")

    # ── metrics.json ──────────────────────────────────────────────────────
    metrics = {
        "date": str(date.today()),
        "provider": os.getenv("LLM_PROVIDER", "mock"),
        "model": os.getenv("LLM_MODEL", "mock"),
        "total": total,
        "passed": passed,
        "pass_rate": round(pass_rate, 1),
        "total_input_tokens": total_in,
        "total_output_tokens": total_out,
        "total_cost_usd": round(total_cost, 6),
        "cases": [
            {
                "case_id": r.case_id,
                "passed":  r.passed,
                "failure": r.failure_summary,
            }
            for r in results
        ],
    }
    (out_dir / "metrics.json").write_text(
        json.dumps(metrics, ensure_ascii=False, indent=2), encoding="utf-8"
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="mini-library 黄金集评测")
    parser.add_argument("--case",     help="只跑指定 case ID，如 UC-01-happy")
    parser.add_argument("--provider", help="覆盖 LLM_PROVIDER 环境变量")
    parser.add_argument("--golden",   help="golden 目录路径，默认 eval/golden")
    args = parser.parse_args()

    if args.provider:
        os.environ["LLM_PROVIDER"] = args.provider
    if args.golden:
        global GOLDEN_DIR
        GOLDEN_DIR = Path(args.golden)

    cases = load_golden_cases(args.case)
    if not cases:
        console.print("[red]未找到可跑的 golden case[/red]")
        sys.exit(1)

    console.print(f"\n[bold cyan]mini-library 黄金集评测[/bold cyan]  "
                  f"provider=[yellow]{os.getenv('LLM_PROVIDER', 'mock')}[/yellow]  "
                  f"cases={len(cases)}\n")

    all_results: list[CaseResult] = []
    all_responses: list[LLMResponse | None] = []

    for case_dir in cases:
        console.print(f"  → {case_dir.name} ...", end=" ")
        result, response = run_one_case(case_dir)
        all_results.append(result)
        all_responses.append(response)
        status = "[green]PASS[/green]" if result.passed else f"[red]FAIL[/red] {result.failure_summary[:60]}"
        console.print(status)

    write_report(all_results, all_responses, OUT_DIR)

    passed    = sum(1 for r in all_results if r.passed)
    pass_rate = passed / len(all_results) * 100

    # 终端汇总表
    table = Table(title=f"\n结果汇总  {passed}/{len(all_results)} PASS ({pass_rate:.1f}%)")
    table.add_column("Case ID", style="cyan")
    table.add_column("结果", justify="center")
    table.add_column("失败原因", style="yellow")
    for r in all_results:
        table.add_row(r.case_id,
                      "[green]✅ PASS[/green]" if r.passed else "[red]❌ FAIL[/red]",
                      r.failure_summary[:70] if not r.passed else "")
    console.print(table)

    console.print(f"\n报告已写入：[cyan]{OUT_DIR}/report.md[/cyan]\n")
    sys.exit(0 if passed == len(all_results) else 1)


if __name__ == "__main__":
    main()
