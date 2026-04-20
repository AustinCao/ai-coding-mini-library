# Prompt 原文（第一代：一句话提问）

```
帮我在 Java Spring Boot 项目里加一个"读者自动冻结"的功能：
判断一个读者是不是该冻结，如果该冻结就把他状态改成 FROZEN。
```

**注意**：这是刻意还原的"第一代"提问。没告诉模型：

- 项目已经有 `ReaderMapper` / `BorrowRecordMapper` / `RuleConfig`
- 冻结阈值来自配置 `library.rule.freeze-threshold=3`
- 还书事件用 `ApplicationEventPublisher` 异步触发
- `freeze_audit_log` 这张审计表必须写

于是模型自己"发明"了一套方案——包括一个不存在的"外部黑名单信用分服务"。
这正是书第七章说"Context 篇要用 UC-05"的原因：UC-05 对项目内部上下文的依赖很重。
