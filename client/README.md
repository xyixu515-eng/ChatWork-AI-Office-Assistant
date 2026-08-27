# ChatWork Client

ChatWork 智能办公助手前端工作台，基于 Vue 3 + TypeScript + Element Plus。

## 技术栈

- **Vue 3**（Composition API）
- **TypeScript**
- **Vite 5**
- **Element Plus**
- **Pinia** / **Vue Router**
- **Axios** / WebSocket

## 快速启动

```bash
# Node.js ≥ 18
npm install
npm run dev      # 开发模式，默认端口 3000
npm run build    # 生产构建
```

开发模式下 Vite 自动将 `/v1` 请求代理到后端 `http://127.0.0.1:8888`；WebSocket 连接地址为 `ws://127.0.0.1:9000`。

## 功能页面

| 页面 | 说明 |
|---|---|
| 工作台 | 数据总览入口 |
| 待办事项 | 待办创建、流转与记录 |
| 审批管理 | 请假 / 补卡 / 外出审批的提交与处理 |
| 部门管理 | 组织架构维护 |
| 即时聊天 | 私聊 / 群聊，支持 @AI 智能总结 |
| 知识库 | 文档上传与 RAG 智能问答 |
