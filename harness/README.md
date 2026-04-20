# harness/ — Harness 框架（书第八章）

## 最小五要素

| 组件 | 文件 | 职责 |
| --- | --- | --- |
| ① Memory | `memory/session_store.py` | 把每轮 prompt/response/断言结果持久化为 JSONL |
| ① Memory | `memory/context_builder.py` | 把 6 段来源文件自动组装成 prompt |
| ② Runtime | `runtime/runner.py` | 主循环：生成 → 检查 → 重试（最多 3 轮） |
| ③ Tools | `tools/code_validator.py` | 提取 Java 代码块、javac 编译检查、调 eval 断言 |
| ④ Planner | `planner/task_planner.py` | 扫描 eval/golden/，按 priority 排序返回任务列表 |
| ⑤ Review Agent | `review/review_agent.py` | 解析断言结果，生成可读中文反馈供下轮 retry |

## 快速上手

```bash
cd /path/to/ai-coding-mini-library

# 安装依赖
pip install -r eval/scripts/requirements.txt

# 单个用例（mock，无需 API Key）
python harness/runtime/runner.py --case eval/golden/UC-01-happy --provider mock

# 所有用例（mock）
python harness/runtime/runner.py --all --provider mock

# 接真实 API（需先配置 .env）
cp .env.example .env   # 填写 API Key
python harness/runtime/runner.py --all --provider openai_compatible
```

## 数据流

```
eval/golden/<case>/input.json
          ↓ (Planner 读取)
      TaskPlanner.plan()
          ↓
      ContextBuilder.build()   ← prompts/system/ + prompts/project/ + shots/
          ↓ (prompt string)
      LLMClient.generate()
          ↓ (LLM output)
      code_validator.run_assertions()   ← eval/golden/<case>/expected.json
          ↓ (assertion result)
      ReviewAgent.review()
          ↓
      passed? → 记录到 SessionStore → 输出报告
      failed? → build_feedback() → 追加到下一轮 prompt → 重试
```

## 与 gen2 的关系

gen2 里开发者手工填写 6 段 Context 模板（prompts/task-templates/6-segment-context.md）。
harness 做的事是**自动化这个组装过程**，并在输出后**自动运行语义检查**，
失败时**自动生成反馈并重试**——把"一次性的 Prompt 工程"变成"持续运行的工作台"。
