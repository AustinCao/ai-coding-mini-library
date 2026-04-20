# 模型输出（gen2 产出 — UC-05）

> 合规产出见：`app/src/main/java/com/mini/library/service/ReaderService.java`

## 与 gen1 的对照

| gen1 违规 | gen2 消除方式 |
| --- | --- |
| BAD-04：方法名 `doIt()`，局部变量 `cnt / res / tmp` | `freezeIfOverdue()`；变量名 `overdueCount / reader / auditLog` |
| BAD-05：`@Transactional` 内调 HTTP 外部服务 | 异步 `@EventListener + @Async`；事务边界在还书事务之外 |
| `SELECT *` | `BorrowRecordMapper.countOverdue()` 只查 COUNT，不拉全行 |
| 硬编码 `30 / 3` | 从 `RuleConfig.getOverdueDays() / getFreezeThreshold()` 读 |
| 编造外部信用分服务 | 删除；判据仅来自本系统数据 |
| 未写 `freeze_audit_log` | `freezeAuditLogMapper.insert(auditLog)` |
| 字段注入 `@Autowired` | 构造器注入 |

## 为什么 UC-05 比 UC-01 对 Context 依赖更重

UC-01 用一句话提问，模型大概率会：写 Service、做校验、扣库存。
主要错的是"方式"（分层 / 格式 / 事务）。

UC-05 用一句话提问，模型会：
1. **凭空发明**外部信用分服务（幻觉）
2. **漏掉** freeze_audit_log（不知道有这张表）
3. **把冻结写在还书事务内**（不知道项目用事件驱动解耦）
4. 方法命名随意（没有项目命名规范）

这就是为什么"Context Engineering 主要演示 UC-05"——它暴露了模型在**项目内部依赖**上的盲点，
而不只是编码风格问题。（详见书第七章）
