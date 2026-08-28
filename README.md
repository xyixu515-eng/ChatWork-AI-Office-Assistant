<div align="center">
  <h1>⚡ ChatWork</h1>
  <p><strong>AI 驱动的企业智能办公助手</strong></p>
  <p>用一句自然语言完成待办创建、审批提交与知识查询，让 AI 成为团队里的数字同事。</p>

  <p>
    <img src="https://img.shields.io/badge/Java-21-E76F00?style=flat-square" alt="Java 21">
    <img src="https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?style=flat-square" alt="Spring Boot 3.2">
    <img src="https://img.shields.io/badge/Spring%20AI-1.0.0--M6-20232A?style=flat-square" alt="Spring AI 1.0.0-M6">
    <img src="https://img.shields.io/badge/百炼-qwen3.8--max-6F42C1?style=flat-square" alt="百炼 qwen3.8-max">
    <img src="https://img.shields.io/badge/MongoDB-6.0-47A248?style=flat-square" alt="MongoDB">
    <img src="https://img.shields.io/badge/Redis%20Stack-RediSearch-DC382D?style=flat-square" alt="Redis Stack">
    <img src="https://img.shields.io/badge/Vue-3-42B883?style=flat-square" alt="Vue 3">
    <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License">
  </p>
</div>

---

ChatWork 是一个深度集成进企业办公场景的 **Agent 平台**：你在聊天窗口里说一句「明天上午 10:30 帮我创建一个待办，交给李员工，标题是对齐 Q3 研发周进度 OKR 排期」，Agent 会自己解析自然语言里的时间、定位执行人、调用业务工具完成落库；在研发周会群里 **@AI** 可以一键总结讨论纪要；问公司制度时由 RAG 知识库检索后给出带**引用脚注**的精准回答。

> **为什么做这个项目**：企业里 70% 的 OA 操作本质都是「填表单走流程」，LLM 可以把「操作入口」直接下沉到自然语言，无需学菜单、不用记编号。

## 项目预览

**🖥 登录页（极光渐变 · Hero 文案）**
[![登录页](docs/images/01-login.png)](docs/images/01-login.png)

**📊 工作台 · Dashboard（今日概览 + 快捷操作）**
[![工作台](docs/images/02-dashboard.png)](docs/images/02-dashboard.png)

**✅ 待办事项（5 条 Full 列表 · 状态胶囊）**
[![待办事项](docs/images/03-todo-list.png)](docs/images/03-todo-list.png)

**📝 审批管理 · 默认直达「待我审批」（4 条真实业务）**
[![审批管理](docs/images/04-approval-list.png)](docs/images/04-approval-list.png)

**👥 用户管理（7 位用户 Full 列表）**
[![用户管理](docs/images/05-user-dept.png)](docs/images/05-user-dept.png)

**🏢 部门树（4 节点卡片 · 公司总部 + 3 子部门）**
[![部门树](docs/images/09-department-tree.png)](docs/images/09-department-tree.png)

**🤖 AI 助手 · Function Calling 创建待办（3 秒闭环）**
[![FC 创建待办](docs/images/06-ai-create-todo.png)](docs/images/06-ai-create-todo.png)

**💬 研发周会群 · @AI 总结讨论（实时纪要）**
[![群聊总结](docs/images/07-group-chat-summary.png)](docs/images/07-group-chat-summary.png)

**📚 知识库 · AI 智能问答入口（初始态）**
[![知识库入口](docs/images/08-rag-knowledge.png)](docs/images/08-rag-knowledge.png)

> 以上截图均来自本地真实运行（JDK21 + MongoDB + Redis + 百炼 qwen3.8-max），以「张经理」主管视角演示，种子数据已内置，启动即可复现。

## 核心功能

ChatWork 的能力可以概括为四层：把 OA 工具挂给大模型 → 把工具调用链路压缩到一个回合 → 用缓冲记忆平衡上下文与成本 → 用企业 RAG 保证回答的准确性与可追溯。

### 1️⃣  Function Calling · 七类业务工具

把企业 OA 的「能力入口」直接挂给大模型，没有硬编码意图分发，复杂任务在一个对话回合闭环。

- **七个 `@Tool`**（Spring AI `org.springframework.ai.tool.annotation.Tool` 标准注解）：
  - `TodoTools` 待办 CRUD + 流转（create / finish / query）
  - `ApprovalTools` 请假 / 补卡 / 外出三类审批的创建与审批
  - `KnowledgeTools` 知识库文件上传 + 增量索引 + 检索增强问答
  - `TimeParserTool` 自然语言时间 → Unix 秒级时间戳转换
  - `UserQueryTool` 按中文名定位用户 ID
  - `ChatTools` 聊天记录按会话 ID / 时间范围拉取（群总结用）
  - `FileTools` 上传文件元数据管理
- **ReAct 推理循环** — 模型根据语义自决策链路（例「感冒了请两天病假」→ 自动推导病假类型 + 解析起止日期 + 创建审批 + 回复结果）
- **双通道接入** — HTTP `POST /v1/chat`（:8888）和 WebSocket `ws://:9000/ws` 独立并行，AI LLM 往返不阻塞消息推送线程

### 2️⃣ 工具合并优化 · 3 次往返 → 1 次（⏱ 3s → 1s）

创建待办的朴素链路要做三件事：parseTime → getUserIdByName → createTodo。ChatWork 用两招把它合并为单回合 LLM：

- **提示词注入时间上下文** — System Prompt 里注入当前 unix 时间戳、次日零点时间戳 + `明天 00:00 + N×3600` 换算公式，qwen3.8-max 直接口算 10:30 对应秒级，不再独立调时间工具
- **工具内部参数自转换** — `createTodo()` 收到执行人是中文名时内部即时查 `UserRepository`，不把「ID 翻译」暴露给 LLM

```text
朴素链路: parseTime ─► getUserIdByName ─► createTodo  (3 次 LLM round-trip ≈ 3s)
优化链路: Prompt口算时间 + createTodo内查ID ─►         (1 次 round-trip ≈ 1s)
```

### 3️⃣ SummaryBuffer 摘要缓冲记忆 · Token 开销 ↓ 60%

多轮长对话最容易踩爆上下文窗口，也最容易让 Agent 遗忘早期关键信息。摘要缓冲在「不忘」和「不贵」之间取平衡：

- **自动摘要压缩** — `add()` 后估算 Token，超过阈值 `ai.memory.max-token-limit = 2000` 即调 LLM 把全量历史合并为 1 段 SystemPrompt 级摘要，原始记录清空
- **长短结合读** — 取记忆时返回「摘要 + 最近 6 条原文」，久远信息看摘要、近期细节不丢
- **优雅降级** — 摘要生成失败时自动截断保留最近 10 条，不中断业务主流程
- **实测收益**：10+ 轮对话下记忆体积稳定压平在阈值附近，相比全量历史 Token 消耗降低 **≈ 60%**

### 4️⃣ RediSearch 向量 RAG · 回答带引用脚注

只有企业内部文档才有答案的问题（旷工几天算自动离职？年假提前几天申请？），RAG 链路保证回答**准确且可追溯**：

- **文档处理链**：PDFBox / Tika 提取文本 → **500 字符滑窗 + 重叠 50 字符**（防止跨 chunk 语义断裂）
- **向量化**：百炼 `qwen3.7-text-embedding` 模型生成 **1024 维 float** 向量
- **索引**：启动时 `@PostConstruct` 自动 `FT.CREATE` 建 RediSearch FLAT 索引（COSINE 相似度）；启动失败自动跳过降级为纯语义回答
- **召回增强**：提问也走 embedding → `FT.SEARCH … KNN 3` 取 Top-3 相关 chunk 作为上下文，System Prompt 强制要求 **答案锚定文档内容 + 末尾附【引用x】文件名脚注**

### 5️⃣ 多会话隔离 · 三层保险（Conversation / Thread / WS）

同一 JVM 内多个用户并发对话，任何串扰都是事故。ChatWork 用三层结构兜底：

- **`MultiSessionChatMemory`** — `ConcurrentHashMap<conversationId, ChatMemory>` 按会话懒加载独立记忆实例，`computeIfAbsent` 保证并发原子性；不同用户/不同群聊的上下文完全独立
- **`ThreadLocal` 上下文透传** — 工具方法是被 ChatClient 的 worker 线程回调的，拿不到 Spring Security 的 `SecurityContextHolder`，所以在调用前置入 `{ userId, conversationId, userName }` 的 ThreadLocal、`finally` 里强制 remove，防止线程池复用导致数据串号
- **JWT 无状态认证 + WS 握手拦截器** — HTTP 接口都挂 `Authorization: Bearer <token>`；WebSocket `HandshakeInterceptor` 拿 query `?token=` 先验通过才建连接；消息级再覆盖一次 `sendId = 解析出的 userId`，防止客户端伪造

### 6️⃣ 群聊 @AI 总结 · 实时协作

- **私聊 / 群聊双模式** — WebSocket 全双工通信，消息持久化（Mongo `chat_log` collection）和推送是异步的，吞吐互不阻塞
- **@AI 群总结** — Agent 拿当前会话 ID 调 `ChatLogRepository` 拉 30 分钟内群消息 → 内部把 `sendId` 映射成中文名 → 喂给 qwen3.8-max 提炼成「📌 技术点 / 📌 待办 / 📌 通知」结构，任何人触发均得到相同结果（按时间确定性排序）

## 系统流程

```mermaid
flowchart LR
    subgraph Client["前端 (Vue 3 SPA :3000)"]
        Web["Vue 3 / Element Plus / Pinia"]
    end

    subgraph Server["Spring Boot 3.2 单体双端口"]
        HTTP["REST API :8888\nJwtAuthFilter"]
        WS["WebSocket :9000\nHandshakeInterceptor"]
        SVC["Service 层: Todo Approval Dep User Group Chat"]
        AGENT["AgentService\nSystemPrompt + ThreadLocal"]
        CC["ChatClient Spring AI M6"]
        MEM["MultiSessionChatMemory\nConcurrentHashMap"]
        SBM["SummaryBufferChatMemory\n摘要压缩"]
        TOOLS["7 类 @Tool 工具集"]
        RAG["PDFProcessor VectorStoreService RAG"]
    end

    subgraph Infra["基础设施"]
        direction LR
        LLM[("百炼 qwen3.8-max\ncompatible-mode")]
        EMB[("百炼 qwen3.7-text-embedding")]
        MG[("MongoDB 6.x\nchatwork")]
        RD[("Redis Stack 6379\nRediSearch KNN")]
    end

    Web -- "REST /v1" --> HTTP
    Web -- "WS /ws token" --> WS
    HTTP --> SVC --> MG
    WS --> SVC
    HTTP --> AGENT --> CC
    CC -- "Memory Advisor" --> MEM --> SBM
    CC -- "LLM 请求" --> LLM
    LLM -- "LLM 响应" --> CC
    CC --> TOOLS
    TOOLS --> SVC
    TOOLS --> RAG
    RAG -- "embedding" --> EMB
    RAG -- "FT.SEARCH KNN" --> RD
```

### 典型时序：自然语言创建待办

```mermaid
sequenceDiagram
    autonumber
    actor U as Zhang
    participant C as ChatController /v1/chat
    participant A as AgentService
    participant M as MemoryAdvisor
    participant S as SummaryBuffer
    participant L as qwen3.8-max
    participant T as TodoTools createTodo
    participant MG as MongoDB todo

    U->>C: POST tomorrow 10:30 todo for Li
    C->>A: chat userId content
    A->>M: param convId zhangId
    M->>S: load summary + recent
    S-->>M: compressed memory
    A->>L: system + user prompt
    Note over A,L: Prompt injects current time, 10:30 resolved inline without extra tool
    L->>T: function_call createTodo
    T->>T: resolve user by name to id
    T->>MG: todoRepository.save
    MG-->>T: return todoId
    T-->>L: success payload
    L-->>A: Markdown reply
    M->>S: store round (auto summarize if over limit)
    A-->>U: 200 content
```

## 技术栈

| 层 | 技术 | 用途 |
| :--- | :--- | :--- |
| 前端 | Vue 3、TypeScript、Vite 5、Element Plus、Pinia、Vue Router 4 | 工作台 / 聊天 / 知识库界面，`/v1` 自动代理后端 |
| 应用框架 | JDK 21、Spring Boot 3.2、Spring Security 6 | REST 服务、JWT HS256 无状态鉴权 |
| AI 编排 | **Spring AI 1.0.0-M6 OpenAI Starter** + `@Tool` 标准注解 + Advisor 模式 | Agent 调度、记忆管理、7 类工具统一注册 |
| 模型服务（生产已验证） | 百炼 qwen3.8-max（对话/FC）、百炼 qwen3.7-text-embedding（RAG 向量） | 2026-08 起从 DashScope 旧控制台迁移至**百炼 compatible-mode** |
| 实时通信 | Spring WebSocket + 自定义 HandshakeInterceptor + JWT | 私聊 / 群聊实时推送 |
| 业务数据 | Spring Data MongoDB 6（派生查询 + Pageable） | User / Todo / Approval / ChatLog / Group / GroupMember / Department |
| 检索层 | Redis Stack 7.2（RediSearch 模块） + Lettuce 原生命令 | 向量索引 `FT.CREATE` / KNN Top-3 检索 |
| 文档处理 | Apache PDFBox 2.x | PDF 文字提取 + 滑窗分块（Markdown/TXT 直读） |

## 本地运行

### 环境要求

| 组件 | 要求 | 备注 |
| :--- | :--- | :--- |
| JDK | **21**（必须） | 本项目使用虚拟线程 + Spring Boot 3.2，JDK17 会启动失败 |
| Node.js | ≥ 18（推荐 20 LTS） | 前端 Vite / npm run build |
| MongoDB | 6.x | `127.0.0.1:27017`，数据库名 `chatwork`（自动创建）|
| Redis | Redis Stack（推荐）或标准 Redis 6+ | 标准 Redis **缺 RediSearch 时知识库向量索引会跳过**，RAG 降级为语义回答无脚注 |
| 百炼 API Key | **必需** | 在 [百炼控制台](https://bailian.console.aliyun.com/) 申请开通 qwen3.8-max 与 qwen3.7-text-embedding 两个模型 |

中间件一键拉起（Docker）：
```bash
docker run -d --name mongodb -p 27017:27017 mongo:6
docker run -d --name redis-stack -p 6379:6379 redis/redis-stack:latest
```

### 1. 写入敏感配置（已 gitignore，永不入库）

```powershell
# 在项目根执行（Windows PowerShell）：
Copy-Item src\main\resources\application.yml src\main\resources\application-local.yml
```

然后编辑 `application-local.yml`，**保留 spring.config.import 行，覆盖底下的值**：
```yaml
dashscope:
  api-key: sk-ws-【你的百炼 key，来自 bailian.console.aliyun.com】
  base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
  chat-model: qwen3.8-max
  embedding-model: qwen3.7-text-embedding

spring:
  ai:
    openai:
      api-key: ${dashscope.api-key}
      base-url: https://dashscope.aliyuncs.com/compatible-mode   # ⚠️ 不带 /v1，Starter 会自动再拼 /v1/chat/completions
      chat:
        options:
          model: ${dashscope.chat-model}

jwt:
  secret: 【≥ 32 位的强随机字符串，生产必须替换】
```

> ⚠️ **百炼迁移注意**：DashScope 旧控制台已于 2026-08-01 下线，新 Key / 新模型开通**必须走百炼控制台 `bailian.console.aliyun.com`**，`base-url` 必须使用 compatible-mode。

### 2. 启动后端

```powershell
# 指向 JDK21；确保 java -version 输出 21
$env:JAVA_HOME = "D:\idea\jdk\jdk21"
mvn spring-boot:run -Dstart-class=com.aiwork.helper.AIWorkHelperApplication
```

后端启动后会自动执行 `DemoDataInitializer` 幂等种子：**6 个演示用户 / 4 个部门 / 6 个待办 / 5 个审批 / 1 个研发周会群 + 4 群成员**。

监听端口：
- `http://localhost:8888` — REST API（JWT 鉴权）
- `ws://localhost:9000/ws?token=<jwt>` — WebSocket 聊天长连接

### 3. 启动前端

```bash
cd client
npm install        # 仅首次
npm run dev        # http://localhost:3000（Vite 自动代理 /v1 → :8888）
```

### 4. 演示账号（全部密码：`123456` · BCrypt）

| 用户名 | 角色 | 推荐截图用 |
| :--- | :--- | :--- |
| `root` | 超级管理员 | 部门管理 / 用户管理 |
| `张经理` | 技术研发部主管 | Dashboard / 待办 / 审批 / 聊天 / 研发周会群 |
| 李员工 / 王员工 / 赵员工 / 周员工 / 吴员工 | 各部门员工 | 自由测试 |

### 常见问题

| 现象 | 处理方式 |
| :--- | :--- |
| 后端启动报百炼 401 Invalid | Key 来自下线的 DashScope 旧控制台；到百炼控制台重新申请后更新 `application-local.yml` |
| 百炼 API 返回 400 URL 错误 | `spring.ai.openai.base-url` 末尾多了 `/v1`，要截止到 `/compatible-mode` |
| 部门树只显示 1 层 | DemoDataInitializer 幂等种子未触发；清空 `chatwork` 数据库后重启后端 |
| 聊天侧栏不显示「研发周会群」| 确认 `张经理 / 123456` 登录；root 账号视角下侧栏默认不注入群会话 |
| Maven 提示 `maven-default-http-blocker` | 使用本机可用的 Maven settings，或在命令前加 `-s <path-to-settings.xml>` |

## 📡 API 一览

| 模块 | 方法 & 路径 | 说明 |
| :--- | :--- | :--- |
| 认证 | `POST /v1/user/login` | 用户名密码 → JWT Token，body: `{ name, password }` |
| 用户 | `GET /v1/user/{id}` / `GET /v1/user/list` / `POST /v1/user` / `PUT /v1/user` / `DELETE /v1/user/{id}` / `POST /v1/user/password` | 用户 CRUD + 改密 |
| 待办 | `POST /v1/todo` / `GET /v1/todo/list` / `POST /v1/todo/finish` / `POST /v1/todo/record` | 待办 CRUD · 多执行人 · 流转记录 |
| 审批 | `POST /v1/approval` / `GET /v1/approval/{id}` / `GET /v1/approval/page` / `PUT /v1/approval/dispose` | 请假/补卡/外出三类审批 + 分页 |
| 部门 | `GET /v1/department/soa` / `POST /v1/department` / `POST /v1/department/user` | 部门树 + 部门-用户关联管理 |
| 智能对话 | `POST /v1/chat` | Agent 入口：自然语言驱动全部 7 类工具 |
| 群组 | `POST /v1/group/create` / `GET /v1/group/mine` / `GET /v1/group/{id}/members` / `POST /v1/group/members/add` | 群聊创建 · 已加入群列表 · 成员管理 |
| 文件 | `POST /v1/upload/file` / `POST /v1/upload/multiplefiles` | 知识库文件上传 |
| 知识库诊断 | `GET /v1/knowledge/diag/status` / `GET /v1/knowledge/diag/search?q=<query>` | 向量索引健康检查 + 召回测试 |

除登录、WebSocket 握手外，其余接口均需 `Authorization: Bearer <token>`。

## 目录结构

```text
ChatWork-AI-Office-Assistant
├── client/              # Vue 3 前端工作台
├── src/                 # Spring Boot 后端（AI/业务/实体/仓储/接口）
├── docs/images/         # README 截图（01-login ~ 09-department-tree）
├── pom.xml              # Spring Boot 3.2 + Spring AI M6 + PDFBox / JJWT / Mongo / Spring Security
└── 员工考勤制度.md      # 企业知识库 RAG 用文档（7 章完整版员工考勤制度）
```

## License

本项目基于 [MIT License](LICENSE) 开源。欢迎 ⭐ Star / Fork，商业使用请保留许可证声明。
