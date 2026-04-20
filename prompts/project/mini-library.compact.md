# mini-library 项目压缩上下文

> 这是供「第二代 Context Engineering」使用的项目级上下文片段（6 段 Context 中的 **② Project**）。
> 保持简洁：只写 AI 需要知道、但不会在 Task/Code 段重复的稳定事实。

## 技术栈

- Java 17 + Spring Boot 3.2 + Spring MVC + MyBatis（XML mapper）
- MySQL 8；ORM 禁止 JPA / Hibernate，必须用 MyBatis XML
- 阿里 Java 开发规范（字段 `gmtCreate` / `gmtModified`，Service 层加 `@Transactional`）
- 测试：JUnit 5 + Mockito（默认）/ Testcontainers（集成，tag=integration）

## 分层规范（CASESPEC §5 约束 1）

```
Controller  →  Service  →  Mapper
```

- Controller：只做参数校验和调用 Service，禁止直接调用 Mapper
- Service：所有业务逻辑，`@Transactional(rollbackFor = Exception.class)`
- Mapper：只做 SQL，不含业务逻辑

## 响应格式（约束 3）

```java
Result<T>  // code: "0"=成功, 其他=错误码字符串; message; data
```

## 异常处理（约束 4）

- 业务异常：`throw new BizException(ResultCode.XXX)`
- Controller 层禁止 try-catch；由 `GlobalExceptionHandler` 统一处理
- 日志：warn 超期，info 正常流程

## 核心实体（CASESPEC §3）

| 表 | Java 类 | 关键字段 |
|----|---------|---------|
| book | BookDO | id, isbn, title, author, total_copies, available_copies, status |
| reader | ReaderDO | id, name, email, status (ACTIVE/FROZEN) |
| borrow_record | BorrowRecordDO | id, book_id, reader_id, borrow_time, due_time, return_time, status (BORROWED/RETURNED/OVERDUE) |
| freeze_audit_log | FreezeAuditLog | id, reader_id, reason, overdue_count, gmt_create |

## 业务规则来源

规则参数（超期天数=30、冻结阈值=3、续借天数=15）从 `RuleConfig` 读取，禁止在 Service 层硬编码数字。

## Seed 数据（CASESPEC §8）

- bookId: 1001（Java 编程思想, available_copies=3）, 1002（Spring Boot 实战, 2）, 1003（代码大全, 1）
- readerId: 2001（ACTIVE）, 2002（ACTIVE）
