"""
harness/tools/code_validator.py — Tools 组件（代码验证工具）

职责：
  1. 从 LLM 输出中提取 Java 代码块
  2. 用 javac 做基础编译检查（可选，需要 JDK）
  3. 调用 eval/scripts/assertions.py 运行语义断言

对应书第八章"Harness 最小五要素 — ③ Tools"：
  Tools 是 Harness 中 Agent 能调用的外部能力。
  这里的"工具"是本地的 javac 和 Python 断言脚本——
  不需要联网、不需要沙箱，开发者本地即可验证。
"""

from __future__ import annotations

import re
import subprocess
import sys
import tempfile
from pathlib import Path


def extract_java_blocks(llm_output: str) -> list[str]:
    """从 LLM 输出里提取所有 ```java ... ``` 代码块。"""
    pattern = r"```(?:java)?\s*\n(.*?)```"
    blocks = re.findall(pattern, llm_output, re.DOTALL)
    if not blocks:
        # 如果没有代码块标记，把整个输出视为代码（兼容纯代码输出）
        blocks = [llm_output.strip()]
    return [b.strip() for b in blocks if b.strip()]


def compile_check(java_code: str) -> tuple[bool, str]:
    """
    用 javac 编译单个 Java 文件（提取到临时目录）。
    返回：(success: bool, output: str)
    注意：这是语法级检查，缺少 import 会失败；用于捕获明显的语法错误。
    """
    javac_path = _find_javac()
    if javac_path is None:
        return True, "(javac not found, compile check skipped)"

    with tempfile.TemporaryDirectory() as tmpdir:
        # 尝试从代码里提取类名，写成对应文件名
        class_name = _extract_class_name(java_code) or "Generated"
        java_file = Path(tmpdir) / f"{class_name}.java"
        java_file.write_text(java_code, encoding="utf-8")

        try:
            result = subprocess.run(
                [javac_path, "-encoding", "UTF-8", str(java_file)],
                capture_output=True,
                text=True,
                timeout=30,
            )
            if result.returncode == 0:
                return True, "compile OK"
            return False, result.stderr.strip()
        except subprocess.TimeoutExpired:
            return False, "javac timeout"
        except Exception as e:
            return False, str(e)


def _find_javac() -> str | None:
    try:
        result = subprocess.run(["which", "javac"], capture_output=True, text=True, timeout=5)
        path = result.stdout.strip()
        return path if path else None
    except Exception:
        return None


def _extract_class_name(java_code: str) -> str | None:
    m = re.search(r"\bpublic\s+class\s+(\w+)", java_code)
    return m.group(1) if m else None


def run_assertions(case_dir: str, llm_output: str) -> dict:
    """
    直接 import eval/scripts/assertions.py 运行语义断言（避免 subprocess 调用问题）。

    Args:
        case_dir:   golden case 目录路径（含 expected.json）
        llm_output: LLM 输出的代码字符串

    Returns:
        断言结果 dict，格式：
          { "results": [ {"type":..., "passed":bool, "description":..., "detail":...} ] }
    """
    import json

    case_path = Path(case_dir)
    expected_file = case_path / "expected.json"
    if not expected_file.exists():
        return {"error": f"expected.json not found: {expected_file}"}

    expected = json.loads(expected_file.read_text(encoding="utf-8"))
    case_id = case_path.name

    # 把 eval/scripts/ 加入 sys.path 以便 import
    scripts_dir = Path(__file__).parent.parent.parent / "eval" / "scripts"
    if str(scripts_dir) not in sys.path:
        sys.path.insert(0, str(scripts_dir))

    try:
        import importlib
        assertions_mod = importlib.import_module("assertions")
        case_result = assertions_mod.run_assertions(case_id, llm_output, expected)

        # 把 CaseResult 转成 dict
        results = []
        for ar in case_result.results:
            results.append({
                "type": ar.name,
                "passed": ar.passed,
                "description": ar.name,
                "detail": ar.detail,
            })
        return {"results": results, "passed": case_result.passed}
    except Exception as e:
        return {"error": f"assertions import/run failed: {e}"}
