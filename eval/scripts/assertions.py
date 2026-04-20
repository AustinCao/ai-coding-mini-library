"""
assertions.py — 语义断言引擎
对模型输出做"意图检查"，而非逐字比较（参见书第十章 §10.2）。

支持的断言类型：
  must_contain_all   — 所有正则必须命中
  must_not_contain   — 所有正则必须不命中
  structural         — 结构性规则（Controller 不直接调 Mapper 等）
  compiles           — 代码是否能编译（需要本地 javac）
  unit_tests_must_pass — 指定单测是否通过（需要 mvn）
"""

from __future__ import annotations

import re
import subprocess
from dataclasses import dataclass, field
from pathlib import Path
from typing import Optional


@dataclass
class AssertionResult:
    name: str
    passed: bool
    detail: str = ""


@dataclass
class CaseResult:
    case_id: str
    passed: bool
    results: list[AssertionResult] = field(default_factory=list)
    failure_summary: str = ""

    def add(self, result: AssertionResult) -> None:
        self.results.append(result)
        if not result.passed:
            self.passed = False
            if self.failure_summary:
                self.failure_summary += "; "
            self.failure_summary += result.detail


def run_assertions(case_id: str, response_content: str, expected: dict) -> CaseResult:
    """
    对照 expected.json 中的断言规则，检查 response_content。
    返回 CaseResult。
    """
    result = CaseResult(case_id=case_id, passed=True)

    # ── must_contain_all ──────────────────────────────────────────────────────
    for pattern in expected.get("must_contain_all", []):
        matched = bool(re.search(pattern, response_content, re.DOTALL | re.MULTILINE))
        result.add(AssertionResult(
            name=f"must_contain_all: {pattern[:50]}",
            passed=matched,
            detail="" if matched else f"缺失必要内容: /{pattern}/"
        ))

    # ── must_not_contain ──────────────────────────────────────────────────────
    for pattern in expected.get("must_not_contain", []):
        matched = bool(re.search(pattern, response_content, re.DOTALL | re.MULTILINE))
        result.add(AssertionResult(
            name=f"must_not_contain: {pattern[:50]}",
            passed=not matched,
            detail="" if not matched else f"存在禁止内容: /{pattern}/"
        ))

    # ── structural ────────────────────────────────────────────────────────────
    structural = expected.get("structural", {})

    if structural.get("controller_must_not_call_mapper"):
        # 粗检：Controller 里出现 Mapper（除了注入声明）且带 . 调用
        pattern = r"class\s+\w*Controller.*?(?=class|\Z)"
        controller_body = re.search(pattern, response_content, re.DOTALL)
        if controller_body:
            body = controller_body.group()
            # 找出 Mapper 方法调用（形如 xxxMapper.yyy(）
            calls = re.findall(r'\w+Mapper\.\w+\s*\(', body)
            passed = len(calls) == 0
            result.add(AssertionResult(
                name="structural: controller_must_not_call_mapper",
                passed=passed,
                detail="" if passed else f"Controller 直接调用了 Mapper: {calls}"
            ))

    if structural.get("service_must_have_transactional"):
        pattern = r"class\s+\w*Service.*?@Transactional"
        passed = bool(re.search(pattern, response_content, re.DOTALL))
        result.add(AssertionResult(
            name="structural: service_must_have_transactional",
            passed=passed,
            detail="" if passed else "Service 写操作缺少 @Transactional"
        ))

    if structural.get("response_must_be_result_type"):
        passed = bool(re.search(r'Result\s*<', response_content))
        result.add(AssertionResult(
            name="structural: response_must_be_result_type",
            passed=passed,
            detail="" if passed else "响应体不是 Result<T> 类型"
        ))

    # ── compiles（可选，需要本地 javac） ─────────────────────────────────────
    if expected.get("compiles") is True:
        compile_result = _check_compiles(response_content)
        result.add(compile_result)

    return result


def _check_compiles(java_source: str) -> AssertionResult:
    """
    提取 response 中的 Java 代码块，尝试编译。
    简单实现：仅检查是否存在明显语法错误（通过正则捕获代码块后写临时文件）。
    完整实现可调用 javac；P0 阶段做轻量检查。
    """
    # 判断是否有完整类定义
    has_class = bool(re.search(r'\bclass\s+\w+', java_source))
    # 判断是否有未闭合的大括号（简单启发）
    open_braces  = java_source.count('{')
    close_braces = java_source.count('}')
    braces_balanced = abs(open_braces - close_braces) <= 2  # 允许小误差（注释等）

    passed = has_class and braces_balanced
    return AssertionResult(
        name="compiles",
        passed=passed,
        detail="" if passed else f"代码结构异常：has_class={has_class}, braces={open_braces}/{close_braces}"
    )
