# ai-coding-mini-library

> 《AI Coding 工程化》配套实验仓库

这个仓库是书里 `mini-library` 案例的完整代码存档。同一个图书馆系统，我们用 Prompt / Context / Harness 三个阶段分别去做，把三种方式的提问过程、产出代码和合规对比都放在这里，方便对照着书来看。

代码和评测脚本都是我们在摸索过程中写下来的，不一定是最佳实践，欢迎批评和建议。

---

## 快速找到你想要的

| 你想做的事 | 去哪里 |
|---|---|
| 看可跑的 Java 代码 | `app/` → `mvn test` |
| 对比三阶段写法的差距 | `generations/` → 读各代 README |
| 复现评测，看合规率 | `eval/` → `python eval/scripts/run_eval.py --provider mock` |
| 跑完整 Harness 循环 | `python harness/runtime/runner.py --all --provider mock` |
| 一键夜跑（Java + 语义断言）| `bash scripts/nightly.sh` |

---

## 快速开始（5 分钟 · 完全离线）

```bash
# 1. 克隆
git clone https://github.com/AustinCao/ai-coding-mini-library.git
cd ai-coding-mini-library

# 2. Java 单测（Mockito 层，无需 Docker）
cd app && mvn test && cd ..
# → Tests run: 21, Failures: 0

# 3. mock 评测（无需 API Key）
pip install -r eval/scripts/requirements.txt
python eval/scripts/run_eval.py --provider mock
# → 1/1 PASS

# 4. Harness 循环（mock，无需 API Key）
python harness/runtime/runner.py --all --provider mock

# 5. 一键夜跑
bash scripts/nightly.sh
```

## 接入真实 API（Qwen / OpenAI / DeepSeek …）

```bash
cp .env.example .env
# 填写 LLM_PROVIDER / LLM_BASE_URL / LLM_API_KEY / LLM_MODEL
python eval/scripts/run_eval.py
```

---

## 仓库结构

```
.
├─ app/            Java 17 + Spring Boot 完整实现（5 个用例，21 个单测）
├─ generations/    三阶段写法同题对照（gen1 / gen2 / gen3）
├─ prompts/        Prompt 资产库（system / project / shots / 模板）
├─ harness/        最小五要素可运行实现（书第八章）
├─ eval/           黄金用例集 + 语义断言评测脚本
├─ scripts/        nightly.sh 夜跑管线 + crontab 示例
├─ CASESPEC.md     从书仓库同步的案例规格（以书为准，勿直接修改）
└─ BOOK.md         章节 ↔ 目录对应索引
```

---

## 技术栈

| 层 | 选型 |
|---|---|
| 语言 | Java 17 |
| 框架 | Spring Boot 3.2.x |
| ORM | MyBatis（XML mapper） |
| 数据库 | MySQL 8.x（集成测试用 Testcontainers） |
| 构建 | Maven |
| 单测 | JUnit 5 + Mockito |
| 规范 | 阿里《Java 开发手册》泰山版 |
| 评测脚本 | Python 3.11+ |

与书 `CASESPEC.md §2` 固定技术栈保持一致。

---

## 配套书籍

[ai-coding-book](https://github.com/AustinCao/ai-coding-book) — 书的规格文件与 PDF / ePub 下载

---

## License

MIT — 详见 [`LICENSE`](./LICENSE)
