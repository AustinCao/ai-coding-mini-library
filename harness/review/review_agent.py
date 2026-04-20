"""
harness/review/review_agent.py — Review Agent 组件

职责：
  1. 接收 Tools 组件的断言结果（pass/fail + 详情）
  2. 判断本轮是否通过
  3. 如果失败，生成可读的"反馈文本"供下一轮 retry 时追加到 Prompt 尾部

对应书第八章"Harness 最小五要素 — ⑤ Review Agent"：
  Review Agent 的核心价值不是"发现问题"（断言已经发现了），
  而是把机器可读的断言结果转化成"模型能理解并据此修正"的自然语言反馈。
  这是 Harness 能自动重试的关键。
"""

from __future__ import annotations

from dataclasses import dataclass


@dataclass
class ReviewResult:
    passed: bool
    score: float              # 0.0 ~ 1.0，passed_assertions / total_assertions
    feedback: str             # 供下一轮重试使用的自然语言反馈
    details: dict             # 原始断言结果


class ReviewAgent:

    def review(self, assertion_result: dict) -> ReviewResult:
        """
        解析断言结果，判断是否通过，并生成反馈文本。

        Args:
            assertion_result: code_validator.run_assertions() 的返回值

        Returns:
            ReviewResult
        """
        if "error" in assertion_result:
            return ReviewResult(
                passed=False,
                score=0.0,
                feedback=f"断言执行出错：{assertion_result['error']}",
                details=assertion_result,
            )

        results = assertion_result.get("results", [])
        if not results:
            return ReviewResult(passed=True, score=1.0, feedback="", details=assertion_result)

        failed = [r for r in results if not r.get("passed", True)]
        total = len(results)
        score = (total - len(failed)) / total if total > 0 else 1.0
        passed = len(failed) == 0

        feedback = self._build_feedback(failed) if not passed else ""

        return ReviewResult(
            passed=passed,
            score=score,
            feedback=feedback,
            details=assertion_result,
        )

    @staticmethod
    def _build_feedback(failed_assertions: list[dict]) -> str:
        """把失败断言列表转成模型能读懂的中文反馈。"""
        lines = [
            "上一轮输出未通过以下检查，请针对每条问题修改代码：",
            "",
        ]
        for i, f in enumerate(failed_assertions, 1):
            atype = f.get("type", "unknown")
            desc = f.get("description", "")
            detail = f.get("detail", "")

            if atype in ("must_contain", "must_contain_all"):
                lines.append(f"{i}. 【缺少必要内容】代码中必须包含：`{desc}`")
                if detail:
                    lines.append(f"   具体要求：{detail}")

            elif atype == "must_not_contain":
                lines.append(f"{i}. 【包含禁止内容】代码中出现了违规内容：`{desc}`")
                if detail:
                    lines.append(f"   原因：{detail}")

            elif atype == "structural":
                lines.append(f"{i}. 【结构约束违反】{desc}")
                if detail:
                    lines.append(f"   检查结果：{detail}")

            elif atype == "compile":
                lines.append(f"{i}. 【编译失败】{detail or desc}")

            else:
                lines.append(f"{i}. 【检查失败】{desc}：{detail}")

        lines += [
            "",
            "请仅修改与上述问题相关的代码，不要改动其他部分。",
        ]
        return "\n".join(lines)
