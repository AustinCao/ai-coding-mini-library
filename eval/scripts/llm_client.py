"""
llm_client.py — LLM 后端抽象层
支持三种 provider，换 .env 变量即可切换，无需改调用代码。

  mock             — 读取 eval/fixtures/mock-responses/ 离线回放
  openai_compatible — 兼容 OpenAI Chat Completions API 的任意服务
                      （OpenAI / Qwen / DeepSeek / Kimi / GLM …）
  anthropic        — Anthropic 原生 SDK
"""

from __future__ import annotations

import os
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Optional

from dotenv import load_dotenv

load_dotenv()

# ─── 回调结果 ──────────────────────────────────────────────────────────────────

@dataclass
class LLMResponse:
    content: str
    input_tokens: int
    output_tokens: int
    latency_ms: int
    cost_usd: float
    provider: str
    model: str


# ─── provider 实现 ─────────────────────────────────────────────────────────────

def _call_mock(case_id: str, prompt: str) -> LLMResponse:
    """离线回放：读取 eval/fixtures/mock-responses/<case_id>/response.java"""
    repo_root = Path(__file__).parent.parent.parent
    fixture_dir = repo_root / "eval" / "fixtures" / "mock-responses" / case_id
    response_file = fixture_dir / "response.java"
    meta_file = fixture_dir / "meta.yaml"

    if not response_file.exists():
        # 兜底：返回最小合法内容
        content = f"// [mock] 未找到 {case_id} 的 fixture，返回占位内容\n"
        return LLMResponse(content=content, input_tokens=0, output_tokens=0,
                           latency_ms=0, cost_usd=0.0, provider="mock", model="mock")

    content = response_file.read_text(encoding="utf-8")

    # 读 meta.yaml 获取模拟统计数据
    input_tokens, output_tokens, latency_ms, cost_usd = 0, 0, 0, 0.0
    if meta_file.exists():
        import yaml
        meta = yaml.safe_load(meta_file.read_text())
        input_tokens  = meta.get("simulated_input_tokens", 0)
        output_tokens = meta.get("simulated_output_tokens", 0)
        latency_ms    = meta.get("simulated_latency_ms", 0)
        cost_usd      = meta.get("simulated_cost_usd", 0.0)

    return LLMResponse(content=content,
                       input_tokens=input_tokens,
                       output_tokens=output_tokens,
                       latency_ms=latency_ms,
                       cost_usd=cost_usd,
                       provider="mock",
                       model="mock")


def _call_openai_compatible(prompt: str) -> LLMResponse:
    """调用任意兼容 OpenAI Chat Completions 的服务。"""
    from openai import OpenAI

    base_url = os.getenv("LLM_BASE_URL") or None
    api_key  = os.getenv("LLM_API_KEY", "sk-placeholder")
    model    = os.getenv("LLM_MODEL", "gpt-4o-mini")
    timeout  = int(os.getenv("LLM_TIMEOUT_MS", "60000")) / 1000

    client = OpenAI(base_url=base_url, api_key=api_key, timeout=timeout)

    start = time.time()
    response = client.chat.completions.create(
        model=model,
        messages=[{"role": "user", "content": prompt}],
        temperature=0.2,
    )
    latency_ms = int((time.time() - start) * 1000)

    content      = response.choices[0].message.content or ""
    input_tokens  = response.usage.prompt_tokens     if response.usage else 0
    output_tokens = response.usage.completion_tokens if response.usage else 0

    # 成本估算（第十三章口径；Opus 单价以书为准，此处用 openai_compatible 通用算法）
    cost_usd = _estimate_cost(model, input_tokens, output_tokens)

    return LLMResponse(content=content,
                       input_tokens=input_tokens,
                       output_tokens=output_tokens,
                       latency_ms=latency_ms,
                       cost_usd=cost_usd,
                       provider="openai_compatible",
                       model=model)


def _call_anthropic(prompt: str) -> LLMResponse:
    """调用 Anthropic 原生 SDK（Review 阶段跨家族用）。"""
    import anthropic as ant

    api_key = os.getenv("ANTHROPIC_API_KEY", "")
    model   = os.getenv("ANTHROPIC_MODEL", "claude-sonnet-4-5")

    client = ant.Anthropic(api_key=api_key)

    start = time.time()
    message = client.messages.create(
        model=model,
        max_tokens=4096,
        messages=[{"role": "user", "content": prompt}],
    )
    latency_ms = int((time.time() - start) * 1000)

    content       = message.content[0].text if message.content else ""
    input_tokens  = message.usage.input_tokens
    output_tokens = message.usage.output_tokens
    cost_usd      = _estimate_cost(model, input_tokens, output_tokens)

    return LLMResponse(content=content,
                       input_tokens=input_tokens,
                       output_tokens=output_tokens,
                       latency_ms=latency_ms,
                       cost_usd=cost_usd,
                       provider="anthropic",
                       model=model)


# ─── 成本估算（对应书第十三章单价）─────────────────────────────────────────────

# 单价表（$/ 1M token）。以书第十三章为准；如有变动在此处更新。
_PRICE_TABLE: dict[str, tuple[float, float]] = {
    "claude-opus-4-7":   (5.0,   25.0),
    "claude-sonnet-4-5": (3.0,   15.0),
    "claude-haiku-4":    (0.25,   1.25),
    "gpt-4o":            (5.0,   15.0),
    "gpt-4o-mini":       (0.15,   0.60),
    "gpt-5":             (10.0,  30.0),
    "gemini-2.5-pro":    (1.25,   5.0),
    "deepseek-chat":     (0.14,   0.28),
    "qwen-plus":         (0.08,   0.30),
}

def _estimate_cost(model: str, input_tokens: int, output_tokens: int) -> float:
    for key, (in_price, out_price) in _PRICE_TABLE.items():
        if key in model.lower():
            return (input_tokens * in_price + output_tokens * out_price) / 1_000_000
    # 未知模型默认用 gpt-4o-mini 价格
    return (input_tokens * 0.15 + output_tokens * 0.60) / 1_000_000


# ─── 统一入口 ──────────────────────────────────────────────────────────────────

def call(prompt: str, case_id: Optional[str] = None) -> LLMResponse:
    """
    统一调用入口。
    provider 由环境变量 LLM_PROVIDER 控制（默认 mock）。
    """
    provider = os.getenv("LLM_PROVIDER", "mock").lower()

    if provider == "mock":
        if case_id is None:
            raise ValueError("mock provider 需要传入 case_id")
        return _call_mock(case_id, prompt)
    elif provider == "openai_compatible":
        return _call_openai_compatible(prompt)
    elif provider == "anthropic":
        return _call_anthropic(prompt)
    else:
        raise ValueError(f"未知 LLM_PROVIDER: {provider}，支持: mock / openai_compatible / anthropic")


# ─── 面向 harness 的类包装 ──────────────────────────────────────────────────────

class LLMClient:
    """
    对 call() 函数的简单类包装，供 harness/runtime/runner.py 使用。
    runner 传入 provider / model 参数；这里通过环境变量覆盖实现兼容。
    """

    def __init__(self, provider: str = "mock", model: Optional[str] = None) -> None:
        self._provider = provider
        self._model = model
        # 通过环境变量把 provider 传给 call()（call() 内部读 LLM_PROVIDER）
        os.environ.setdefault("LLM_PROVIDER", provider)
        if model:
            os.environ.setdefault("LLM_MODEL", model)

    def generate(self, prompt: str, case_id: Optional[str] = None) -> dict:
        """
        调用 LLM，返回 dict（harness 友好格式）：
            output: str       — LLM 输出文本
            usage:  dict      — {input_tokens, output_tokens}
            cost_usd: float   — 估算费用
        """
        os.environ["LLM_PROVIDER"] = self._provider
        resp: LLMResponse = call(prompt, case_id=case_id)
        return {
            "output": resp.content,
            "usage": {
                "input_tokens": resp.input_tokens,
                "output_tokens": resp.output_tokens,
            },
            "cost_usd": resp.cost_usd,
            "latency_ms": resp.latency_ms,
        }
