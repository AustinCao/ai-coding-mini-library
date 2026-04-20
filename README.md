# ai-coding-mini-library

> 《AI Coding 工程化》配套实验仓库  
> 同一个图书馆项目，在 **Prompt → Context → Harness** 三代工作方式下的同题对照、真实可跑代码与评测脚本。

---

## 三条主动线

| 你想做的事 | 去哪里 |
|---|---|
| 看代码，想直接跑 | `app/` → `mvn test` |
| 看三代写法的差距 | `generations/` → 读各代 README |
| 复现评测，看合规率 | `eval/` → `python eval/scripts/run_eval.py --provider mock` |
| 跑完整 Harness 循环 | `python harness/runtime/runner.py --all --provider mock` |
| 一键夜跑（含 Java + 语义断言）| `bash scripts/nightly.sh` |

---

## 快速开始（5 分钟 · 完全离线）

```bash
# 1. 克隆
git clone https://github.com/YOUR_ORG/ai-coding-mini-library.git
cd ai-coding-mini-library

# 2. 编译 + 单测（Mockito 层，无需 Docker）
cd app && mvn test && cd ..
# → Tests run: 21, Failures: 0 ✅

# 3. 跑 mock 评测（无需 API Key）
pip install -r eval/scripts/requirements.txt
python eval/scripts/run_eval.py --provider mock
# → 1/1 PASS ✅

# 4. 跑完整 Harness 循环（mock，无需 API Key）
python harness/runtime/runner.py --all --provider mock
# → 通过率: 1/1 (100%) ✅

# 5. 一键夜跑（Java 单测 + 语义断言 + 报告）
bash scripts/nightly.sh
# → 报告输出到 eval/out/report-<date>.md ✅
```

## 切换真实 API（Qwen / OpenAI / DeepSeek …）

```bash
# 以 Qwen 为例（其他服务只需换 BASE_URL + MODEL）
vim .env
#   LLM_PROVIDER=openai_compatible
#   LLM_BASE_URL=https://dashscope.aliyuncs.com/compatible-mode/v1
#   LLM_API_KEY=sk-xxxxxxxx
#   LLM_MODEL=qwen-plus

python eval/scripts/run_eval.py
```

详细说明见 `docs/switch-to-real-api.md`。

---

## 仓库结构

```
.
├─ app/                   真实可跑的 Spring Boot 项目（第三代产物）
├─ generations/           三代同题对照（gen1 / gen2 / gen3）
├─ prompts/               可复用 Prompt 资产库
├─ harness/               第八章 Harness 五要素
├─ eval/                  第十章黄金集 + 评测脚本
├─ ci/                    第九章 CI 缰绳（checkstyle / spotbugs / Review Agent）
├─ scripts/               夜跑回归 / 5 角色编排 / token 账单
├─ docs/                  与书章节配套的实操说明
├─ CASESPEC.md            从书仓库同步（以书为准，勿直接修改）
└─ BOOK.md                章节 ↔ 目录对应索引
```

---

## 与书的对应关系

见 [`BOOK.md`](./BOOK.md)。每一行对应书里某章的关键内容，标注了可在本仓库复现的动作。

---

## 技术栈

| 层 | 选型 |
|---|---|
| 语言 | Java 17 |
| 框架 | Spring Boot 3.2.x |
| ORM | MyBatis（XML mapper） |
| 数据库 | MySQL 8.x（测试用 Testcontainers） |
| 构建 | Maven |
| 单测 | JUnit5 + Mockito |
| 规范 | 阿里《Java 开发手册》泰山版 |
| 评测脚本 | Python 3.11+ |

与书 `CASESPEC.md §2` 固定技术栈保持一致。

---

## License

MIT — 详见 [`LICENSE`](./LICENSE)
