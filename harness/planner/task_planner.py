"""
harness/planner/task_planner.py — Planner 组件

职责：把一个 golden case 的 input.json 解析成结构化的"任务描述"，
      供 context_builder 的 ③ Task 段使用，以及在多用例批跑时
      决定执行顺序和优先级。

对应书第八章"Harness 最小五要素 — ④ Planner"：
  这里的 Planner 非常轻量——对于固定用例集，"规划"就是"读 YAML / JSON"。
  真正的 Planner（子任务拆分、依赖管理）适合更复杂的自主 Agent 场景。
  书中明确：从最简的 Planner 开始，按需升级。
"""

from __future__ import annotations

import json
from dataclasses import dataclass
from pathlib import Path


@dataclass
class Task:
    case_id: str           # e.g. "UC-01-happy"
    uc_id: str             # e.g. "UC-01"
    priority: int          # 越小越优先
    description: str       # 任务描述（来自 input.json）
    business_rules: list[str]
    shot_file: str
    code_context: str
    class_signatures: list[str]


class TaskPlanner:
    """
    从 eval/golden/ 目录扫描所有 golden cases，
    按 priority（meta.yaml 里的字段）排序后返回 Task 列表。
    """

    def __init__(self, golden_dir: str = "eval/golden") -> None:
        self._golden_dir = Path(golden_dir)

    def plan(self, case_ids: list[str] | None = None) -> list[Task]:
        """
        Args:
            case_ids: 指定运行的 case ID 列表；None 表示全部运行。

        Returns:
            按 priority 排序的 Task 列表。
        """
        tasks = []
        for case_dir in sorted(self._golden_dir.iterdir()):
            if not case_dir.is_dir():
                continue
            case_id = case_dir.name
            if case_ids and case_id not in case_ids:
                continue

            meta_file = case_dir / "meta.yaml"
            input_file = case_dir / "input.json"
            if not input_file.exists():
                continue

            priority = self._read_priority(meta_file)
            inp = json.loads(input_file.read_text(encoding="utf-8"))

            tasks.append(Task(
                case_id=case_id,
                uc_id=inp.get("uc_id", case_id.split("-")[0] + "-" + case_id.split("-")[1]),
                priority=priority,
                description=inp.get("task_description", ""),
                business_rules=inp.get("business_rules", []),
                shot_file=inp.get("shot_file", "uc01-borrow-service.java"),
                code_context=inp.get("code_context", ""),
                class_signatures=inp.get("class_signatures", []),
            ))

        tasks.sort(key=lambda t: t.priority)
        return tasks

    @staticmethod
    def _read_priority(meta_file: Path) -> int:
        if not meta_file.exists():
            return 99
        try:
            import yaml
            meta = yaml.safe_load(meta_file.read_text(encoding="utf-8"))
            return int(meta.get("priority", 99))
        except Exception:
            return 99
