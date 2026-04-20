# 与书章节对应关系 · ai-coding-mini-library

> 本文件是配套书《AI Coding 工程化》与本仓库目录之间的**索引表**。  
> 读书时如果想动手验证，直接找对应行的"仓库路径"打开即可。

| 章节 | 书里的关键内容 | 本仓库对应路径 | 可运行动作 |
|------|--------------|--------------|-----------|
| 第三章 · Prompt 骨架 | 2022 式祈使 vs 4 段式对照 | `generations/gen1-prompt-only/` | 读 `RESULT.md` |
| 第三章 | 4 段式 Prompt 模板 | `prompts/task-templates/4-segment.md` | 复制粘贴用 |
| 第五章 · Context 包裹 | 6 段 Context payload（UC-05）| `generations/gen2-context-engineering/` | 读 `RESULT.md` |
| 第五章 | System / Project / Task 模板 | `prompts/task-templates/6-segment-context.md` | 复制粘贴用 |
| 第六章 · RAG 纪律 | RAG 切片策略、恒定核心 vs 任务情境 | `prompts/project/` | 对照 `casespec-section5.full.md` vs `.compact.md` |
| 第七章 · 代码场景 | 5 圈同心圆 Code 段、协作层示例 | `harness/planner/example-plan-uc01.md` | 阅读 |
| 第八章 · Harness 五要素 | memory / tools / planner / review / runtime | `harness/` | `bash harness/tools/run-agent.sh` |
| 第九章 · 团队规范即缰绳 | checkstyle + Review Agent（第三层缰绳）| `ci/` + `harness/review/` | `bash harness/review/run-review.sh` |
| 第十章 · 黄金用例集 | 20 条 golden + 语义断言 + 回归对比 | `eval/` | `python eval/scripts/run_eval.py` |
| 第十一章 · 模型能力地图 | UC-01 在不同模型上的合规率对照 | `generations/gen2-context-engineering/uc01-borrow/RESULT.md` | 阅读 |
| 第十二章 · 模型组合使用 | 5 角色分工链路（Plan→Code→Review→Test→Regress）| `scripts/dispatch.sh` + `harness/` | `bash scripts/dispatch.sh` |
| 第十三章 · Token 账单 | 成本计算口径 | `scripts/token_accounting.py` | `python scripts/token_accounting.py` |
| 第十四章 · 风险边界 | 漏检型陷阱、总成本公式 | `scripts/nightly-regress.sh` | `bash scripts/nightly-regress.sh` |

## 快速开始（3 分钟）

```bash
# 1. 克隆
git clone https://github.com/austincao/ai-coding-mini-library.git
cd ai-coding-mini-library

# 2. 编译 + 单测（不需要 MySQL，Testcontainers 会自动起）
cd app && mvn test && cd ..

# 3. 跑一次 mock 评测（无需 API Key）
cp .env.example .env          # 默认 LLM_PROVIDER=mock
pip install -r eval/scripts/requirements.txt
python eval/scripts/run_eval.py
# → 输出 eval/out/<date>/report.md
```

## CASESPEC 同步

本仓库的 `CASESPEC.md` 从书仓库同步，**以书仓库为准，不在此处直接修改**。

```bash
# 手动同步（需要本地同时有两个仓库）
bash scripts/sync-casespec.sh
```
