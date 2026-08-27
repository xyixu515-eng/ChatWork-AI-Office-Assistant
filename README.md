<div align="center">
  <h1>⚡ ChatWork</h1>
  <p><strong>AI 驱动的企业智能办公助手</strong></p>
  <p>用一句自然语言完成待办创建、审批提交与知识查询，让 AI 成为团队里的数字同事。</p>

  <p>
    <img src="https://img.shields.io/badge/Java-21-E76F00?style=flat-square" alt="Java 21">
    <img src="https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?style=flat-square" alt="Spring Boot 3.2">
    <img src="https://img.shields.io/badge/Spring%20AI%20Alibaba-Agent-20232A?style=flat-square" alt="Spring AI Alibaba">
    <img src="https://img.shields.io/badge/Qwen-Max-6F42C1?style=flat-square" alt="Qwen Max">
    <img src="https://img.shields.io/badge/MongoDB-6.0-47A248?style=flat-square" alt="MongoDB">
    <img src="https://img.shields.io/badge/Redis%20Stack-RediSearch-DC382D?style=flat-square" alt="Redis Stack">
    <img src="https://img.shields.io/badge/Vue-3-42B883?style=flat-square" alt="Vue 3">
    <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License">
  </p>
</div>

---

ChatWork 是一个集成到企业办公场景的 **Agent 平台**：用户在聊天窗口里说一句"帮我创建一个明天下午三点的会议待办，执行人是张三"，Agent 自动解析时间、定位执行人并调用业务工具完成操作；在群聊中 @ 它可以一键总结讨论纪要；询问公司制度时由 RAG 知识库检索增强作答。

## 项目预览

> 截图存放于 `docs/images/`（首次运行后按下方「本地运行」启动即可截取）。

| 登录 | 工作台 |
| --- | --- |
| ![登录](docs/images/login.png) | ![工作台](docs/images/dashboard.png) |

| AI 对话 | 群聊总结 |
| --- | --- |
| ![AI对话](docs/images/chat.png) | ![群聊总结](docs/images/group-chat.png) |

登录后，左侧导航提供待办、审批、部门、聊天、知识库等模块；右侧 AI 助手通过自然语言直达任意业务能力。

## 核心功能

企业办公场景对 AI 助手的核心诉求是：**听得懂人话、动得了业务、记得住上下文、答得准制度**。ChatWork 的设计围绕这四点展开。

### 🤖 Function Calling 工具调度

把业务能力封装成 Tool 交给大模型自主调度，没有硬编码的意图分发，复杂任务在一次对话中闭环。

- **七个业务工具** — 待办、审批（请假/补卡/外出）、知识库、时间解析、用户查询、聊天记录、文件管理，以 `@Tool` 注解声明并由 `ChatClient` 统一注册。
- **ReAct 推理循环** — 模型根据语义自主决策调用链路（如"感冒了请假两天"自动推断病假类型、解析起止时间、创建审批），每轮工具结果回填后继续推理直至生成回复。
- **双通道接入** — HTTP `/v1/chat` 与 WebSocket 双端口各自独立（8888 业务 API / 9000 长连接），AI 调用耗时不阻塞消息线程。

### ⚡ 工具调用合并优化

Agent 的多轮工具往返是延迟的主要来源。以"帮张三创建明天下午 3 点前完成的待办"为例，朴素实现需要 3 次串行 LLM 往返，ChatWork 将其压缩为 1 次。

- **提示词注入时间上下文** — System Prompt 注入当前时间戳、次日零点时间戳与换算公式（`明天00:00 + N*3600`），让模型直接口算出目标时间戳，省去 `parseTime` 调用。
- **工具内参数自转换** — `createTodo` 收到执行人后内部判断中文用户名并即时转换为 ID，省去独立的 `getUserIdByName` 往返。
- **效果** — 3 次 LLM 往返 → 1 次，单次响应约 3s → 约 1s。

```text
朴素链路: parseTime ──► getUserIdByName ──► createTodo   (3 次往返 ≈ 3s)
优化链路: 提示词直接算时间 + createTodo 内部转ID ──►      (1 次往返 ≈ 1s)
```

### 🧠 SummaryBuffer 摘要缓冲记忆

大模型无状态，全量历史又撑爆上下文窗口。摘要缓冲策略在"记住关键信息"和"控制 Token 成本"之间取得平衡。

- **自动摘要压缩** — 每次 `add` 后估算 Token（字符数 × 1.5 经验系数），超过阈值（默认 2000 字符，可配 `ai.memory.max-token-limit`）即调用 LLM 将全部历史增量合并为一份摘要，原始记录清空。
- **长短结合读取** — 取记忆时返回"摘要（SystemMessage 形态）+ 最近若干条原文"，久远信息看摘要、近期细节看原文。
- **优雅降级** — 摘要生成失败时自动截断保留最近 10 条，宁可丢弃远期细节也不中断会话。
- **实测收益** — 多轮长对话下记忆体积被压平在阈值附近，Token 消耗相比全量历史降低约 60%。

### 🔍 RediSearch 向量检索知识库（RAG）

让 AI 准确回答"年假怎么算、报销流程是什么"这类只有企业内部文档才有答案的问题，同时抑制模型幻觉。

- **文档处理链** — PDFBox 提取文本 → 500 字符滑动窗口切块、相邻块重叠 50 字符保证跨块语义连续。
- **向量化与存储** — DashScope `text-embedding-v3` 生成 1024 维向量，写入 Redis Hash；启动时 `@PostConstruct` 通过 `FT.CREATE` 自动建索引（FLAT + COSINE）。
- **KNN 检索增强** — 提问同样向量化后执行 `FT.SEARCH` KNN 检索 Top-3 相关块作为上下文，回答强制锚定文档内容；向量二进制采用小端序转换兼容 RediSearch 协议，结果解析兼容 RESP2/RESP3 双协议。
- **覆盖更新** — 同源文档先删后写，杜绝过期内容污染检索结果。

### 🔐 多会话隔离与安全

同一进程内多个用户并发对话，任何串扰都是事故。ChatWork 用三层结构保证隔离与安全。

- **MultiSessionChatMemory** — `ConcurrentHashMap<conversationId, ChatMemory>` 按会话懒加载独立记忆实例，`computeIfAbsent` 保证并发原子性；
- **ThreadLocal 上下文透传** — 工具方法脱离 HTTP 线程执行、无法读取 SecurityContext，调用前置入 userId / 会话上下文、finally 强制清理，防止线程池复用导致的数据串号；
- **认证链路** — JWT HS256 + Spring Security 无状态认证；WebSocket 握手拦截器校验 Token 后方可建立连接，消息级强制覆盖发送者 ID 防伪造，双向 `ConcurrentHashMap` 连接映射支持单点登录踢出。

### 💬 实时协作与群聊总结

- **私聊/群聊消息实时推送** — WebSocket 全双工通信，异步持久化与推送并行；
- **@AI 总结群消息** — Agent 拉取时间范围内聊天记录、自动关联发送者姓名后交给大模型提炼待办与审批事项，群里每位成员均可触发并获得一致结论。

## 系统架构

```mermaid
flowchart LR
    subgraph Client["客户端"]
        Web["Vue 3 SPA"]
    end
    subgraph Server["Spring Boot 单体 · 双端口"]
        HTTP["REST API :8888<br/>JwtAuthenticationFilter"]
        WS["WebSocket :9000<br/>HandshakeInterceptor"]
        SVC["Service 层"]
        AGENT["AgentService<br/>SystemPrompt + ThreadLocal"]
        CC["ChatClient"]
        MEM["MultiSessionChatMemory"]
        SBM["SummaryBufferChatMemory"]
        TOOLS["7 × @Tool 工具集"]
        RAG["PDFProcessor<br/>VectorStoreService"]
    end
    subgraph Infra["基础设施"]
        LLM[("通义千问 qwen-max")]
        EMB[("text-embedding-v3")]
        MG[("MongoDB")]
        RD[("Redis Stack<br/>RediSearch")]
    end

    Web -->|"HTTP"| HTTP
    Web <-->|"WS 长连接"| WS
    HTTP --> SVC --> MG
    WS --> SVC
    HTTP --> AGENT --> CC
    CC <--> MEM --> SBM
    CC <--> LLM
    CC --> TOOLS
    TOOLS --> SVC
    TOOLS --> RAG
    RAG --> EMB
    RAG --> RD
```

一次典型任务（自然语言创建病假审批）的调度时序：

```mermaid
sequenceDiagram
    autonumber
    actor U as 用户
    participant C as ChatController
    participant A as AgentService
    participant M as MessageChatMemoryAdvisor
    participant S as SummaryBufferChatMemory
    participant L as qwen-max
    participant T as ApprovalTools

    U->>C: POST /v1/chat "我感冒了，请明天和后天两天病假"
    C->>A: chat(userId, content)
    A->>M: param(chat_memory_conversation_id = userId)
    M->>S: 加载 摘要 + 近期对话
    S-->>M: 压缩后的记忆
    A->>L: system(时间上下文+工具清单) + user
    Note over A,L: 时间戳已在提示词中直接换算<br/>无需 parseTime 往返
    L->>T: function_call: createLeaveApproval(病假, 起, 止)
    T-->>L: "请假审批创建成功！"
    L-->>A: 自然语言答复
    M->>S: 回存本轮对话（超限自动摘要）
    A-->>U: 审批创建结果
```

## 技术栈

| 层次 | 技术 | 用途 |
|---|---|---|
| 前端 | Vue 3、TypeScript、Vite、Element Plus、Pinia | 工作台、聊天、知识库界面 |
| 应用框架 | Java 21、Spring Boot 3.2、Spring Security | REST 服务、JWT 无状态认证 |
| AI 编排 | Spring AI Alibaba、Function Calling、Advisor | Agent 调度、记忆管理 |
| 模型服务 | 通义千问 qwen-max、text-embedding-v3 | 对话推理、文本向量化 |
| 实时通信 | Spring WebSocket、JWT 握手拦截器 | 私聊/群聊消息通道 |
| 数据层 | MongoDB | 用户、待办、审批、聊天记录 |
| 检索层 | Redis Stack（RediSearch）、Lettuce 原生命令 | 向量索引与 KNN 检索 |
| 文档处理 | Apache PDFBox | PDF 解析与滑窗分块 |

## 本地运行

### 环境要求

| 组件 | 要求 | 说明 |
|---|---|---|
| JDK | 21 | 后端运行环境 |
| Node.js | ≥ 18 | 前端构建环境 |
| MongoDB | 6.x | 业务数据存储 |
| Redis Stack | 最新版 | 缓存 + RediSearch 向量模块（标准 Redis 不含 FT.\* 命令）|
| 通义千问 API Key | 必需 | 在 [阿里云百炼](https://bailian.console.aliyun.com/) 申请 |

中间件可用 Docker 一键启动：

```bash
docker run -d --name mongodb -p 27017:27017 mongo:6
docker run -d --name redis-stack -p 6379:6379 redis/redis-stack:latest
```

### 1. 配置密钥

所有敏感配置均使用环境变量占位符，仓库中不含真实密钥。选择任一方式注入：

```bash
# 方式一：环境变量
export DASHSCOPE_API_KEY=sk-your-key       # Linux/macOS
set DASHSCOPE_API_KEY=sk-your-key          # Windows

# 方式二：本地私有配置文件（已被 .gitignore 忽略）
cp src/main/resources/application.yml src/main/resources/application-local.yml
# 编辑 application-local.yml，填入 api-key 与 jwt.secret，
# 该文件会被 spring.config.import 自动加载并覆盖占位符
```

| 环境变量 | 说明 |
|---|---|
| `DASHSCOPE_API_KEY` | 通义千问 API Key（必填）|
| `JWT_SECRET` | JWT 签名密钥，生产必须替换为强随机值 |
| `APP_ADMIN_PASSWORD` | 初始管理员密码 |

### 2. 启动后端

```bash
mvn spring-boot:run
# 或打包运行
mvn clean package -DskipTests
java -jar target/chatwork-server-1.0.0.jar
```

后端监听 `http://localhost:8888`（API）与 `ws://localhost:9000/ws`（WebSocket）。

### 3. 启动前端

```bash
cd client
npm install
npm run dev
```

浏览器访问 `http://localhost:3000`（开发服务器自动代理 `/v1` 到后端 8888），使用管理员账号登录。

## API 一览

| 模块 | 方法与路径 | 说明 |
|---|---|---|
| 认证 | `POST /v1/user/login` | 登录获取 JWT Token |
| 用户 | `GET /v1/user/list`、`POST /v1/user/password` 等 | 用户管理与改密 |
| 待办 | `POST /v1/todo`、`GET /v1/todo/list`、`POST /v1/todo/finish` | 待办 CRUD 与流转 |
| 审批 | `POST /v1/approval`、`PUT /v1/approval/dispose`、`GET /v1/approval/list` | 请假/补卡/外出审批 |
| 智能对话 | `POST /v1/chat` | Agent 入口（prompts/relationId/时间范围）|
| 群组 | `POST /v1/group/create`、`POST /v1/group/members/add` | 群组管理 |
| 部门 | `GET /v1/dep/soa` | 部门树 |
| 文件 | `POST /v1/upload/file` | 上传（供知识库更新）|
| 知识库诊断 | `GET /api/knowledge/diag/status` | 向量库状态检查 |
| 记忆调试 | `GET /api/debug/memory/sessions` | 查看多会话记忆明细 |

除登录与 WebSocket 握手外，其余接口均需携带 `Authorization: Bearer <token>`。

## 目录结构

```
ChatWork
├── client/                        # Vue 3 前端工作台
├── src/main/java/com/aiwork/helper   # Spring Boot 服务端
│   ├── ai/
│   │   ├── agent/                 # AgentService：SystemPrompt 构建、上下文注入
│   │   ├── config/                # ChatClient / Memory 配置
│   │   ├── knowledge/             # PDFProcessor、VectorStoreService（RAG）
│   │   ├── memory/                # MultiSessionChatMemory、SummaryBufferChatMemory
│   │   └── tools/                 # 7 个 @Tool 业务工具
│   ├── controller/                # REST 接入层（双端口之 8888）
│   ├── websocket/                 # WebSocket 处理器（双端口之 9000）
│   ├── security/                  # JWT 过滤器、TokenProvider、SecurityConfig
│   ├── service/                   # 业务服务层
│   └── repository/                # MongoDB 数据访问
└── docs/images                    # README 截图
```

## License

本项目基于 [MIT License](LICENSE) 开源。

## 关于

本项目为个人独立设计与实现的工程实践，持续迭代优化中。
