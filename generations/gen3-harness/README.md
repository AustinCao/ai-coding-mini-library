# gen3 — Harness（第三代）

## 核心转变：从"每次手动组装 Context"到"工作台自动运行"

| | gen2（Context Engineering） | gen3（Harness） |
| --- | --- | --- |
| Prompt 从哪来 | 人工填写 6 段模板 | `harness/runtime/runner.py` 自动从项目文件组装 |
| 规范怎么执行 | 靠 Prompt 里的文字描述 | `eval/golden/` 里的语义断言自动判定合规 |
| 失败了怎么办 | 人工 review → 重试 | Review Agent 自动生成反馈 → 重试（最多 N 轮） |
| 何时运行 | 开发者手动触发 | 夜跑管线（cron / CI）每晚自动跑 |

## 第三代的工作流

```
┌──────────────────────────────────────────────────────────────────┐
│  harness/runtime/runner.py                                        │
│                                                                   │
│  1. 读 eval/golden/UC-01-happy/      → golden case               │
│  2. harness/memory/context_builder   → 组装 6 段 Context          │
│  3. llm_client.py                   → 调 LLM 生成代码             │
│  4. harness/review/review_agent.py  → 运行语义断言                │
│     ├── PASS → 输出报告                                           │
│     └── FAIL → 生成反馈 → 回到步骤 3（最多 MAX_RETRY 轮）         │
└──────────────────────────────────────────────────────────────────┘
         ↑
   由 scripts/nightly.sh 每晚触发（cron）
   或 .github/workflows/nightly.yml（CI）
```

## 这一代代码在哪里

| 组件 | 路径 | 说明 |
| --- | --- | --- |
| Memory / Context 组装 | `harness/memory/` | 把 project / task / shots 拼成 6 段 Context |
| Tools（代码验证） | `harness/tools/` | 调 `javac` 编译检查 + 运行 eval 断言 |
| Planner | `harness/planner/` | 把用例拆成 task 描述（目前简化为读 YAML） |
| Review Agent | `harness/review/` | 解析断言结果，生成可供下轮重试的反馈文本 |
| Runtime 主循环 | `harness/runtime/runner.py` | 编排以上组件 |
| 夜跑入口 | `scripts/nightly.sh` | 一键跑所有 golden cases，输出 Markdown 报告 |
| CI 触发 | `.github/workflows/nightly.yml` | 同上，在 GitHub Actions 里运行（mock 模式） |

## 关键代码指针

```bash
# 本地单次运行（mock 模式，无需 API Key）
python harness/runtime/runner.py --case eval/golden/UC-01-happy --provider mock

# 本地夜跑（所有 golden cases）
bash scripts/nightly.sh

# 真实 API（需先配置 .env）
LLM_PROVIDER=openai_compatible python harness/runtime/runner.py --case eval/golden/UC-01-happy
```

## 为什么要有第三代

gen2 解决了"产出合规"的问题，但有一个隐患：**Prompt 是手写的，规范是文字描述的**。

- 规范变了（比如新增约束 7），要记得更新 Prompt——人会忘记
- 新同事不知道有这套 6 段模板，直接一句话问——回到 gen1
- 模型版本升级后，原来合规的 Prompt 可能不再合规——没有自动检测

Harness 把规范从"Prompt 里的文字"变成"工作台里的断言文件"：
任何人、任何时候调用，都经过同一套断言过滤。这是"规范即代码"（CASESPEC → YAML assertions）。
（详见书第九章"团队规范即缰绳"）
