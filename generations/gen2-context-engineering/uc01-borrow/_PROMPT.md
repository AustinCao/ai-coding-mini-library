# 完整 Prompt（第二代：6 段 Context）

> 以下是发给模型的完整文本（共约 110 行）。
> 对照 gen1 的 1 行提问，这就是"Context Engineering 的代价"——
> 也是它能消除所有 BAD-xx 违规的原因。

---

## ① System

你是一位严格遵守阿里《Java 开发手册》（泰山版）的 Java 后端工程师。
你在对话中只输出代码，不做多余解释。
若发现需求违反以下约束，直接在代码注释里标注，不另起自然语言段落。

---

## ② Project（来自 prompts/project/mini-library.compact.md）

**技术栈**：Java 17 + Spring Boot 3.2 + Spring MVC + MyBatis XML + MySQL 8

**分层规范**（CASESPEC §5 约束 1）：
```
Controller → Service → Mapper
```
- Controller：只做参数校验，调 Service，禁止直接调 Mapper
- Service：所有业务逻辑，`@Transactional(rollbackFor = Exception.class)`
- Mapper：只做 SQL，不含业务逻辑

**响应格式**（约束 3）：
```java
Result<T>  // code="0"=成功，code=错误码字符串; message; data
```

**异常处理**（约束 4）：
- 业务异常：`throw new BizException(ResultCode.XXX)`
- 日志：warn 拒绝流程，info 成功流程；禁止 `+` 拼串，用 `{}` 占位符
- 禁止在 Controller 里 try-catch

**数据访问**（约束 5）：
- 写操作必须 `@Transactional`；只读禁止加事务
- 禁止 `SELECT *`；分页必须 `LIMIT offset, size` 并做 offset 上限保护
- 业务规则参数（天数、阈值）来自 `RuleConfig`，禁止硬编码

**核心实体**（CASESPEC §3）：
- `BookDO`（id, isbn, title, author, total_copies, available_copies, status）
- `ReaderDO`（id, card_no, name, phone, status: ACTIVE/FROZEN）
- `BorrowRecordDO`（id, book_id, reader_id, borrow_time, due_time, return_time, status: BORROWED/RETURNED/OVERDUE）

**已有 Mapper（可直接调用）**：
- `BookMapper.selectById(Long id)` → `BookDO`
- `BookMapper.decrAvailableCopies(Long id)` → int（CAS，available_copies>0 才更新，返回 0 表示并发抢空）
- `ReaderMapper.selectById(Long id)` → `ReaderDO`
- `BorrowRecordMapper.insert(BorrowRecordDO record)` → void

---

## ③ Task

实现借书接口（CASESPEC §4 UC-01）：

- 入口：`POST /api/borrow?readerId=xxx&bookId=xxx`
- 业务规则：
  1. 读者状态必须是 ACTIVE，否则报 `LIB_READER_NOT_ACTIVE`
  2. 图书 available_copies > 0，否则报 `LIB_BOOK_OUT_OF_STOCK`
  3. 用 CAS（decrAvailableCopies）原子扣减，防并发超卖
  4. due_time = now + 30 天（从 RuleConfig 读，禁止写死）
  5. 所有写操作在同一个事务内
- 不在本次范围内：通知推送、借阅历史查询

---

## ④ Shots（来自 prompts/shots/uc01-borrow-service.java，展示风格基准）

```java
// 风格要点（详见 prompts/shots/uc01-borrow-service.java）：
// - 构造器注入，不用 @Autowired 字段注入
// - Logger：LoggerFactory.getLogger(XXX.class)
// - 日志用 {} 占位符：log.warn("借书拒绝: readerId={}", readerId)
// - 校验先于写操作；CAS 失败也要 throw BizException
```

---

## ⑤ Code（相关现有代码骨架）

```java
// ResultCode.java（已有，部分枚举）
LIB_READER_NOT_FOUND, LIB_READER_NOT_ACTIVE,
LIB_BOOK_NOT_FOUND, LIB_BOOK_OUT_OF_STOCK

// RuleConfig.java（已有）
public int getDueDays()          // 借阅天数，默认 30
public int getFreezeThreshold()  // 冻结阈值，默认 3

// Result.java（已有）
public static <T> Result<T> ok(T data)
public static Result<Void> fail(ResultCode code)
```

---

## ⑥ Output

请只输出以下内容，不要加解释：
1. `BorrowService.java`（完整，含 package + import）
2. `BorrowController.java`（完整）

不要输出：测试代码、pom.xml、README、XML mapper（已存在）。
