# 模型输出（gen2 产出）

> gen2 的合规产出 **就是 `app/` 里的正式代码**，不在此目录重复维护，避免两份代码不同步。
>
> 直接查看对应文件：
> - `app/src/main/java/com/mini/library/service/BorrowService.java`
> - `app/src/main/java/com/mini/library/controller/BorrowController.java`

## 与 gen1 的对照（逐条消除的 BAD-xx）

| gen1 违规 | gen1 行号 | gen2 消除方式 |
| --- | --- | --- |
| BAD-01：Controller 直接调 Mapper | L34–L42 | Controller 只调 BorrowService |
| BAD-02：返回裸 Map | L30 | 返回 `Result<BorrowRecordDO>` |
| BAD-03：catch + printStackTrace | L52–L56 | 无 try-catch；GlobalExceptionHandler 统一处理 |
| 无事务 / 超卖风险 | L36 | `@Transactional` + CAS `decrAvailableCopies` |
| 日志 + 拼串 | L47 | `log.info("借书成功: readerId={}, bookId={}", ...)` |
| 硬编码 30 天 | L39 | `RuleConfig.getDueDays()` |
| 漏掉 ACTIVE 校验 | — | Service 先校验 reader.status |

## 关键 token 对比

| | gen1 Prompt | gen2 Prompt |
| --- | --- | --- |
| 大小 | ~20 tokens（1 句话） | ~700 tokens（6 段） |
| 违规数 | 7 条 | 0 条 |
| 可直接上线？ | ❌ | ✅ |

> 700 tokens ≈ Claude Sonnet 4.6 API 成本 $0.0009 / 次。
> 消除 7 条违规所节省的 review 时间，通常远超这个成本。
> （详见书第十三章 token 成本矩阵）
