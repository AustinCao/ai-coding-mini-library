# 4 段式 Prompt 模板（对应书第三章）

> **使用说明**：把 `{{...}}` 占位符替换为本次任务的实际内容，直接粘贴给模型。
> 对应书第三章 §3.3 的"可直接复制的 Prompt 资产"。

---

```
# 角色
你是一名 mini-library 项目的 Java 后端工程师，严格遵守《阿里巴巴 Java 开发手册》。
项目栈：Spring Boot 3.x + Spring MVC + MyBatis 3.5。
代码必须通过项目自定义的 checkstyle 与 spotbugs 检查。
项目规范见 CASESPEC.md §5 的 6 条硬约束。

# 输入
{{任务描述：接口名 / HTTP 方法 / 路径 / 入参}}

业务规则：
{{按编号列出，每条一行，越具体越好}}
  1) ...
  2) ...

已有类签名（不得修改）：
  - ReaderDO {Long id; String status;}
  - BookDO   {Long id; Integer availableCopies; String status;}
  - Result<T> {boolean success; String code; String message; T data;}
  - BizException extends RuntimeException {ResultCode code;}
  - enum ResultCode { {{本次涉及的错误码}} }
  - Mapper：{{本次涉及的 Mapper 方法签名，只写签名不写实现}}

数据 seed：bookId=1001 available={{N}}；readerId=2001 ACTIVE；readerId=2002 FROZEN

# 约束
[C1] Controller 只调 Service，禁调 Mapper。
[C2] 返回 Result<{{具体 VO 类型}}>；禁自创响应体（如 HashMap / {"code":200}）。
[C3] 业务异常抛 BizException；Controller 不 try-catch。
[C4] Service 写操作加 @Transactional(rollbackFor = Exception.class)。
[C5] 日志用 SLF4J {} 占位符；禁 e.printStackTrace()；禁 + 拼接字符串。
[C6] 必须给 {{ServiceName}}Test：至少 1 happy + {{N}} 个异常分支。

# 输出
只出代码，不出解释。按以下顺序 {{N}} 个 ```java 代码块：
1. {{ControllerName}}.java
2. {{ServiceName}}.java
3. {{ServiceName}}Test.java（JUnit5 + Mockito）
包路径完整（com.mini.library.xxx）。
如任何约束无法满足，停止输出并说明原因。
```

---

## 填写指南（避免常见错误）

| 占位符 | 填写要点 |
|--------|---------|
| `{{任务描述}}` | 精确到 HTTP 方法 + 路径 + 入参类型，不要写"帮我做借书接口"这种模糊句 |
| `{{业务规则}}` | 从 CASESPEC §4 直接复制对应 UC 的规则，不要自己改写 |
| `{{已有类签名}}` | 只写本次涉及的类；改动哪个就贴哪个的签名，不改的给签名即可 |
| `{{数据 seed}}` | 和 CASESPEC §8 / seed.sql 保持一致，不要自己发明新的 ID |
| `[C6] 测试数量` | 按实际异常分支数填，一般 1 happy + 异常路径数（参见 CASESPEC §4 规则条数）|

## 真实示例（UC-01 借书）

参见 `generations/gen2-context-engineering/uc01-borrow/` 目录：
- `prompt.md` — 已填好的完整 Prompt
- `output.java` — 模型输出
- `RESULT.md` — 合规率 / 命中约束分析
