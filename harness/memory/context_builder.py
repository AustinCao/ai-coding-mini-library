"""
harness/memory/context_builder.py — Context 组装

职责：自动把 6 段 Context 拼成一条发给 LLM 的 prompt string。
      每一段的来源：
        ① System  → prompts/system/mini-library.system.md
        ② Project → prompts/project/mini-library.compact.md
        ③ Task    → eval/golden/<case_id>/input.json 里的 task_description
        ④ Shots   → prompts/shots/<shot_file>（在 input.json 里指定）
        ⑤ Code    → eval/golden/<case_id>/input.json 里的 code_context
        ⑥ Output  → prompts/output-formats/java-service.md

对应书第七章"六段 Context"和书第八章"② Memory（上下文窗口管理）"。
"""

from __future__ import annotations

import json
from pathlib import Path


class ContextBuilder:

    def __init__(self, repo_root: str = ".") -> None:
        self._root = Path(repo_root)

    def _read(self, rel_path: str) -> str:
        p = self._root / rel_path
        if not p.exists():
            return f"<!-- {rel_path} not found -->"
        return p.read_text(encoding="utf-8").strip()

    def build(self, case_id: str, retry_feedback: str | None = None) -> str:
        """
        组装完整 6 段 Context prompt。

        Args:
            case_id:         golden case 目录名，如 "UC-01-happy"
            retry_feedback:  上一轮 Review Agent 生成的反馈文本（重试时传入）

        Returns:
            完整 prompt 字符串
        """
        input_path = self._root / "eval" / "golden" / case_id / "input.json"
        if not input_path.exists():
            raise FileNotFoundError(f"golden input not found: {input_path}")
        inp = json.loads(input_path.read_text(encoding="utf-8"))

        # ① System
        system_text = self._read("prompts/system/mini-library.system.md")

        # ② Project
        project_text = self._read("prompts/project/mini-library.compact.md")

        # ③ Task
        task_text = inp.get("task_description", "（无任务描述）")
        business_rules = inp.get("business_rules", [])
        if business_rules:
            rules_block = "\n".join(f"  {i+1}. {r}" for i, r in enumerate(business_rules))
            task_text += f"\n\n业务规则：\n{rules_block}"

        # ④ Shots
        shot_file = inp.get("shot_file", "uc01-borrow-service.java")
        shots_text = self._read(f"prompts/shots/{shot_file}")

        # ⑤ Code
        code_context = inp.get("code_context", "")
        class_signatures = inp.get("class_signatures", [])
        if class_signatures:
            code_context += "\n\n// 相关类签名：\n"
            for sig in class_signatures:
                code_context += f"//   {sig}\n"

        # ⑥ Output
        output_fmt = self._read("prompts/output-formats/java-service.md")

        # 组装
        segments = [
            ("## ① System（角色与全局约束）", system_text),
            ("## ② Project（项目稳定上下文）", project_text),
            ("## ③ Task（本次任务）", task_text),
            ("## ④ Shots（参考示例）", shots_text),
            ("## ⑤ Code（相关代码）", code_context if code_context.strip() else "（无需额外代码片段）"),
            ("## ⑥ Output（期望输出）", output_fmt),
        ]

        parts = []
        for title, body in segments:
            parts.append(f"{title}\n\n{body}")

        prompt = "\n\n---\n\n".join(parts)

        # 重试时追加上一轮的反馈
        if retry_feedback:
            prompt += (
                "\n\n---\n\n"
                "## ⚠️ 上一轮输出未通过自动检查，请根据以下反馈修正：\n\n"
                + retry_feedback
            )

        return prompt
