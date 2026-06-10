# RAG Project

## 1. 项目说明

这是一个面向租户隔离场景的企业级 RAG 工程骨架，当前已经覆盖以下主链路能力：

- 文档上传、分片完成、断点续传
- MinIO 存储与 Redis bitmap 分片状态管理
- Kafka 异步解析编排
- Tika + Tesseract 统一解析入口
- 结构切块、向量化、Elasticsearch 索引写入
- Query Rewrite、混合检索、RRF 融合、重排、上下文压缩
- AgentScope Java 会话编排、DeepSeek 问答、文档级引用返回
- Phase 6 离线评测 runner、压测 runner、traceId/MDC 观测链路

## 2. 环境要求

- JDK 17
- Maven 3.9+
- Node.js 18+（前端需要）
- pnpm（前端包管理器）
- Docker Desktop
- 本机可用的 Tesseract OCR
- 可访问的 DeepSeek 与阿里 DashScope 凭据

## 3. 本地中间件

先复制环境变量模板：

```powershell
Copy-Item .env.example .env
```

启动本地中间件：

```powershell
docker compose --env-file .env up -d
```

默认宿主机端口：

- MySQL：`13306`
- Redis：`6381`
- Elasticsearch：`19200`
- MinIO API：`19000`
- MinIO Console：`19001`
- Kafka：`19092`

## 4. 启动应用

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## 5. 关键接口

系统信息：

```text
GET /api/v1/system/info
```

上传链路：

```text
POST /api/v1/uploads/init
POST /api/v1/uploads/{uploadSessionId}/parts/{partNumber}/complete
POST /api/v1/uploads/{uploadSessionId}/complete
```

单文档重建：

```text
POST /api/v1/index/rebuild
```

统一问答：

```text
POST /api/v1/query/answer
```

示例请求：

```json
{
  "queryId": "query-001",
  "tenantId": "tenant-a",
  "kbId": "kb-policy",
  "sessionId": "session-001",
  "question": "制度A的审批人是谁？",
  "documentIds": ["doc-policy-a"],
  "fileNames": ["制度A说明.pdf"],
  "sectionPaths": ["第一章/审批职责"]
}
```

## 6. Phase 6 入口

离线评测数据集默认位置：

```text
data/eval/phase6-baseline/baseline-v1.json
```

运行离线评测：

```powershell
.\scripts\phase6\run-eval.ps1
```

运行压测：

```powershell
.\scripts\phase6\run-load-test.ps1
```

默认输出目录：

- 评测结果：`outputs/eval/<runId>/`
- 压测结果：`outputs/load-test/<runId>/`

## 7. 前端

前端工程位于 `frontend/` 目录，采用 Next.js 15 + React 19 + TypeScript + Ant Design 技术栈。

```powershell
# 进入前端目录
cd frontend

# 安装依赖
pnpm install

# 启动前端开发服务器（默认 http://localhost:3000）
pnpm dev

# 构建生产版本
pnpm build
```

前端开发服务器已配置 API 代理，`/api/*` 请求自动转发到后端 `http://localhost:8088`。需要先启动后端应用，再启动前端。

## 8. 当前阶段状态（后端）

已完成：

- `Phase 1` 工程骨架与规范落地
- `Phase 2` 上传、解析与异步编排
- `Phase 3` 切块、向量化、索引写入与单文档重建
- `Phase 4` 混合检索、重排与上下文压缩
- `Phase 5` 多轮问答与引用返回
- `Phase 6` 代码层评测、观测、压测入口与文档收口

当前仍需真实环境验证的部分：

- 使用真实 DeepSeek、Embedding、Elasticsearch 数据执行完整离线评测
- 在本地或测试环境沉淀真实小流量、中流量压测基线

## 9. 文档入口

优先阅读：

1. `CLAUDE.md`
2. `docs/spec/00-总览与治理/开发计划.md`
3. `docs/spec/00-总览与治理/架构总览.md`
4. 本次变更对应的专题文档
