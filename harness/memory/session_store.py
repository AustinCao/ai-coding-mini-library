"""
harness/memory/session_store.py — Memory 组件

职责：把每一轮"提示词 + 模型输出 + 断言结果"持久化为 JSONL，
      供后续轮次的反馈组装（context_builder）和离线分析使用。

对应书第八章"Harness 最小五要素 — ① Memory"：
  Memory 不必复杂；这里用追加写 JSONL 文件实现，
  不依赖向量数据库或外部存储，开发者本地即可运行。
"""

from __future__ import annotations

import json
import time
from pathlib import Path
from typing import Any


class SessionStore:
    """
    每个 golden case 一个 JSONL 文件，路径为：
        eval/out/<case_id>/session_<timestamp>.jsonl
    """

    def __init__(self, case_id: str, out_dir: str = "eval/out") -> None:
        self.case_id = case_id
        ts = int(time.time())
        path = Path(out_dir) / case_id
        path.mkdir(parents=True, exist_ok=True)
        self._file = path / f"session_{ts}.jsonl"

    def append(self, role: str, content: Any) -> None:
        """写入一条记录（role: prompt / response / assertion / feedback）。"""
        record = {
            "ts": time.time(),
            "role": role,
            "content": content,
        }
        with self._file.open("a", encoding="utf-8") as f:
            f.write(json.dumps(record, ensure_ascii=False) + "\n")

    def read_all(self) -> list[dict]:
        """读取本会话所有记录（用于调试 / 报告生成）。"""
        if not self._file.exists():
            return []
        records = []
        with self._file.open("r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if line:
                    records.append(json.loads(line))
        return records

    @property
    def path(self) -> str:
        return str(self._file)
