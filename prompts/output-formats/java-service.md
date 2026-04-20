# 输出格式规范：Java Service 实现

> 粘贴进 6 段 Context 的 ⑥ Output 段；根据任务删减不需要的条目。

## 必须输出

1. **Service 类**（完整实现，包含 package 声明和所有 import）
2. **Controller 类**（完整实现）
3. 若需要新 Mapper 方法：
   - Java 接口方法签名（含 `@Param` 注解）
   - 对应的 MyBatis XML 片段（`<select>` 或 `<update>` 节点）

## 禁止输出

- 解释性文字（"这里我选择了……因为……"）
- 测试代码（由开发者补充）
- `pom.xml` / `application.yml` 修改（除非任务明确要求）
- 重复输出已存在且未改动的类

## 代码风格要求

- `package` 声明：`com.mini.library.{service|controller|mapper}`
- 构造器注入，不用 `@Autowired` 字段注入
- Logger：`private static final Logger log = LoggerFactory.getLogger(XXX.class);`
- 方法体顺序：参数校验 → 读数据 → 写数据 → 记录日志 → 返回结果
- 异常：`throw new BizException(ResultCode.XXX)` 不 catch 吞掉
- 不在代码里加"// Step 1 / // Step 2"式标记性注释
