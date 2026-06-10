# RAG Project

## 1. 项目说明

这是一个面向企业知识库场景的 RAG 项目骨架，当前已经完成上传、解析、切块、向量化、Elasticsearch 索引写入、混合检索、重排、上下文压缩、多轮会话问答、引用返回，以及单文档重建入口的最小闭环。

当前已落地能力：

- Spring Boot 工程骨架
- MySQL / Redis / Elasticsearch / Kafka / MinIO 本地接线
- 分片上传、断点续传、对象合并
- 上传完成后的临时对象清理
- Kafka 上传完成事件
- Tika / Tesseract 统一解析入口与解析结果落库
- 结构优先切块第一版
- 阿里 `text-embedding-v4` 向量化接入
- `rag.document.embedded -> Elasticsearch` 索引写入
- Query Rewrite、混合检索、RRF 融合、候选整形、上下文压缩
- AgentScope Java 会话骨架、最近消息装载、摘要刷新与回退
- DeepSeek 问答生成、文档级与块级引用返回、无答案回退
- 单文档重建入口 `POST /api/v1/index/rebuild`

## 2. 环境要求

- JDK 17
- Maven 3.9+
- Docker Desktop 或兼容 Docker 的运行环境
- Tesseract OCR

## 3. 启动本地中间件

复制环境变量模板：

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

系统信息接口：

```text
GET http://localhost:8080/api/v1/system/info
```

上传接口：

```text
POST /api/v1/uploads/init
POST /api/v1/uploads/{uploadSessionId}/parts/{partNumber}/complete
POST /api/v1/uploads/{uploadSessionId}/complete
```

单文档重建接口：

```text
POST /api/v1/index/rebuild
```

请求体示例：

```json
{
  "tenantId": "tenant-a",
  "kbId": "kb-a",
  "documentId": "doc-1",
  "targetChunkStrategyVersion": "chunk-v1",
  "targetEmbeddingVersion": "embedding-v1",
  "targetIndexVersion": "index-v1",
  "force": true,
  "reason": "手动重建当前文档索引"
}
```

## 6. 关键配置项

- `spring.datasource.*`
- `spring.data.redis.*`
- `spring.elasticsearch.uris`
- `spring.kafka.*`
- `rag.upload.*`
- `rag.parse.*`
- `rag.chunk.*`
- `rag.embedding.*`
- `rag.index.*`
- `rag.storage.minio.*`
- `rag.retrieval.*`
- `rag.session.*`
- `rag.answer.*`

关键开关：

- `RAG_UPLOAD_ENABLED=true`
- `RAG_PARSE_ENABLED=true`
- `RAG_CHUNK_ENABLED=true`
- `RAG_EMBEDDING_ENABLED=true`
- `RAG_INDEX_ENABLED=true`
- `RAG_EMBEDDING_MODEL=text-embedding-v4`
- `RAG_INDEX_CHUNK_INDEX_NAME=rag-chunk-index`
- `RAG_INDEX_VERSION=index-v1`

## 7. 当前阶段状态

当前已完成：

- `Phase 1`：工程骨架与规范落地
- `Phase 2`：上传、解析与异步编排
- `Phase 3`：切块、向量化、索引写入与单文档重建闭环
- `Phase 4`：Query Rewrite、混合检索、RRF 融合、重排、上下文压缩与阶段验收
- `Phase 5`：已完成，会话编排、问答生成、引用返回与回退策略已打通

当前未完成：

- 评测与观测体系
