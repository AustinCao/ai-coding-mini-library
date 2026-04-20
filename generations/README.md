# generations/ — 三代着力点对照

本目录用同一组用例（UC-01 借书、UC-05 读者冻结），演示书第一章「三代杠杆」的差异。

| 子目录 | 对应书中哪一代 | 核心差异 |
| --- | --- | --- |
| `gen1-prompt-only/` | 第一代：Prompt Only | 只给一句话需求，模型凭"通识"产出代码。**能编译、功能看起来对**，但系统性违反 CASESPEC §5 的 6 条硬约束。 |
| `gen2-context-engineering/` | 第二代：Context Engineering | 用「6 段 Context」模板喂入 system / project / task / shots / code / output；模型产出**符合规范**的代码。 |
| `gen3-harness/` | 第三代：Harness | 指向 `harness/` 与 `eval/`：规范变成工作台的一部分——review Agent、回归用例、规则白名单都在齐跑。 |

**怎么读**：每个子目录的 `README.md` 在顶部给出了「违规点清单 / 合规检查清单」，把代码行号与 CASESPEC 条目对应起来，方便在课堂或 review 场合做 diff 展示。

> gen1 的代码**故意不合规**，请不要复制到 `app/`。
