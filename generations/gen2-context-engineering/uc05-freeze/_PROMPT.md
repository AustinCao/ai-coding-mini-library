# 完整 Prompt（第二代：6 段 Context — UC-05 读者冻结）

> UC-05 是书第七章"Context Engineering 代码场景"的主演示用例：
> 它涉及 4 张表、异步事件、外部配置，**一句话提问必然产出错误代码**（见 gen1）。
> 这里展示消除这些问题所需的 6 段 Context 全貌。

---

## ① System

你是一位严格遵守阿里《Java 开发手册》（泰山版）的 Java 后端工程师。
你在对话中只输出代码，不做多余解释。

---

## ② Project（同 UC-01 ② 段，此处省略重复内容，重点补充 UC-05 相关）

（同 UC-01 的 ② 段内容——技术栈、分层、响应格式、异常规范）

**额外约束（UC-05 特有）**：
- 冻结逻辑必须**异步执行**，不能在还书（UC-02）的 `@Transactional` 方法里触发
  - 原因：事务内禁止发消息 / 远程调用（CASESPEC §5 约束 5）
  - 实现：还书完成后发布 `ReturnedEvent`，`ReaderService` 用 `@Async + @EventListener` 接收
- 冻结判据参数来自 `RuleConfig`（禁止硬编码）：
  - `ruleConfig.getOverdueDays()` → 超期天数（默认 30）
  - `ruleConfig.getFreezeThreshold()` → 冻结阈值（默认 3）
- 触发冻结时必须写 `freeze_audit_log`（审计要求，gen1 遗漏了这一步）
- **禁止**查"外部信用分服务"——不存在这个服务，gen1 是模型幻觉

**已有组件**：
- `BorrowRecordMapper.countOverdue(Long readerId, int overdueDays)` → int（统计超期本数）
- `ReaderMapper.selectById(Long readerId)` → `ReaderDO`
- `ReaderMapper.updateStatus(Long readerId, String status)` → int
- `FreezeAuditLogMapper.insert(FreezeAuditLog log)` → int
- `ReturnService.ReturnedEvent`（还书完成后发布，携带 `readerId`）
- `AsyncConfig` 已配置 Bean `"libraryExecutor"`

---

## ③ Task

实现读者冻结检查（CASESPEC §4 UC-05）：

- 触发时机：还书完成后异步执行（通过 `@EventListener(ReturnService.ReturnedEvent.class)` + `@Async("libraryExecutor")`）
- 冻结判据：status=BORROWED 且 due_time 已过 `overdueDays` 天的记录数 >= `freezeThreshold`
- 动作：满足条件时，更新 reader.status = 'FROZEN' 并写一条 `FreezeAuditLog`
- 幂等保护：若 reader 已是 FROZEN，直接跳过，不重复写日志
- 不在本次范围内：主动触发冻结的管理员 API（留待后续迭代）

---

## ④ Shots

```java
// 参考 BorrowService 的风格（见 prompts/shots/uc01-borrow-service.java）：
// - @Transactional 在方法级别
// - 先读取校验，再执行写操作
// - 日志：warn 拒绝，info 成功；全部用 {} 占位符
```

---

## ⑤ Code（相关现有代码片段）

```java
// FreezeAuditLog.java（已有 DO，关键字段）
private Long readerId;
private String reason;
private Integer overdueCount;
private LocalDateTime gmtCreate;

// ReturnService.ReturnedEvent（已有内部类）
public Long getReaderId()

// RuleConfig.java（已有）
public int getOverdueDays()     // 默认 30
public int getFreezeThreshold() // 默认 3
```

---

## ⑥ Output

请只输出以下内容：
1. `ReaderService.java`（完整）

不要输出：Controller（无主动触发 API）、Mapper XML、测试代码。
