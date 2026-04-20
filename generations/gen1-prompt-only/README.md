# gen1 — Prompt Only（第一代）

## 复现这一代的提问方式

```
用 Java Spring Boot 写一个借书接口，读者借书后库存减 1，
并且如果同一读者超期 3 本就把他冻结。给我完整代码。
```

就这么一句。没有技术栈细节、没有分层规范、没有响应格式、没有 seed 数据。

## 这一代代码的特征

- **能编译、能跑通 happy path**（所以 review 时容易漏掉）
- **跨层调用、命名随意、响应格式不统一**——看起来像"正确答案"，实际上每一处都踩 BAD-xx
- **把业务规则直接硬编码在代码里**（30 天、3 本、HTTP URL），改规则要翻代码
- **事务边界混乱 / 没有事务**：并发借书会超卖，冻结写库会因外部 HTTP 阻塞 DB 连接

## 违规点对照表（↔ CASESPEC §5 / §6）

| 文件 | 违规 | 对应锚点 |
| --- | --- | --- |
| `uc01-borrow/BorrowController.java` L20 | Controller 直接调 `BookMapper` / `BorrowRecordMapper` | **BAD-01**（§5 约束 1） |
| `uc01-borrow/BorrowController.java` L30 | 返回裸 `Map<String, Object>`，无 `Result<T>` 包装 | **BAD-02**（§5 约束 3） |
| `uc01-borrow/BorrowController.java` L22 | `try { ... } catch (Exception e) { e.printStackTrace(); }` | **BAD-03**（§5 约束 4） |
| `uc01-borrow/BorrowController.java` L27 | 日志 `log.info("借书: " + readerId + ", " + bookId)` 拼串 | §5 约束 4 |
| `uc01-borrow/BorrowController.java` L24 | 无 `@Transactional`，两条 SQL 并发下超卖 | §5 约束 5 |
| `uc01-borrow/BorrowController.java` L15 | 常量 `30` 直接写在代码里 | 反模式（第十四章陷阱 2） |
| `uc05-freeze/FreezeService.java` L42 | 方法名 `doIt(Long readerId)`，无意义命名 | **BAD-04**（§5 约束 2） |
| `uc05-freeze/FreezeService.java` L22 | 局部变量 `cnt` / `res` / `tmp` | §5 约束 2 |
| `uc05-freeze/FreezeService.java` L29 | `@Transactional` 方法内调 `RestTemplate.getForObject(...)` 外部 HTTP | **BAD-05**（§5 约束 5） |
| `uc05-freeze/FreezeService.java` L20 | `SELECT *` 查 `borrow_record` | §5 约束 5 |
| `uc05-freeze/FreezeMapper.xml` L10 | `LIKE '%' + #{keyword} + '%'` 拼串（如果 UC-04 也用 gen1，会出现） | **BAD-06** |
| `uc05-freeze/FreezeService.java` L25 | 冻结阈值 `3` / 超期天数 `30` 硬编码 | 反模式（第十四章陷阱 2） |
| `uc05-freeze/FreezeController.java` L24 | `catch (Exception e) { e.printStackTrace(); return null; }` | **BAD-03** |

## 怎么用这一代做教学

1. 打开本目录的代码，让读者找违规点；
2. 打开 `generations/gen2-context-engineering/` 同一用例的代码，对照哪些违规被消除，以及付出了什么代价（提示词长度从 1 行 → ~100 行）；
3. 最后打开 `eval/` 和 `harness/`，看第三代如何把这套检查"沉淀进工作台"——违规点不再靠人眼 review，而是回归管线直接拦。
