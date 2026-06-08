# RAG Project

## 1. 项目说明

这是一个面向企业知识库场景的 RAG 项目骨架，当前已经完成上传与解析主链路，并为后续切块、索引、检索、重排和问答能力预留稳定入口。

当前已落地能力：

- Spring Boot 工程骨架
- MySQL / Redis / Elasticsearch / Kafka / MinIO 本地接线
- 分片上传、断点续传、对象合并
- 上传完成后的临时分片对象清理
- 过期上传会话兜底清理
- Kafka 上传完成事件
- Tika / Tesseract 解析入口与解析结果落库骨架
- 解析失败原因落库与重试 / 死信状态骨架
- 到期重试任务自动调度
- 死信任务补偿执行入口
- `chunk` 任务骨架与文档解析完成事件骨架

## 2. 环境要求

- JDK 17
- Maven 3.9+
- Docker Desktop 或兼容 Docker 的运行环境
- Tesseract OCR

说明：

- Redis、Kafka、MySQL、Elasticsearch、MinIO 走 Docker
- Tesseract 是应用运行时二进制，需要本机安装并加入 `PATH`，或通过 `RAG_PARSE_TESSERACT_PATH` 指定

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

- MySQL: `13306`
- Redis: `6381`
- Elasticsearch: `19200`
- MinIO API: `19000`
- MinIO Console: `19001`
- Kafka: `19092`

## 4. 启动应用

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

说明：

- `local` profile 会连接当前 Docker 暴露端口
- `local` profile 会执行幂等的 MySQL 表结构初始化脚本
- 当前表结构脚本位置：`src/main/resources/db/schema/mysql/V1__phase2_schema.sql`

## 5. 验证接口

系统信息接口：

```text
GET http://localhost:8080/api/v1/system/info
```

期望返回：

```json
{
  "name": "rag",
  "profile": "local"
}
```

上传接口：

```text
POST /api/v1/uploads/init
POST /api/v1/uploads/{uploadSessionId}/parts/{partNumber}/complete
POST /api/v1/uploads/{uploadSessionId}/complete
```

说明：

- `init` 返回上传会话、分片数量和每个临时分片对象的预签名上传地址
- `parts/{partNumber}/complete` 用于标记某个分片已上传完成，并更新 Redis bitmap
- `complete` 会校验分片状态、触发 `composeObject` 生成最终对象、创建文档与解析任务骨架、发送 Kafka 事件，并做一次临时分片对象最佳努力清理

## 6. 关键配置项

- `spring.datasource.*`
- `spring.data.redis.*`
- `spring.elasticsearch.uris`
- `spring.kafka.*`
- `rag.upload.*`
- `rag.parse.*`
- `rag.chunk.*`
- `rag.storage.minio.*`

关键开关：

- `RAG_UPLOAD_ENABLED=true`
- `RAG_UPLOAD_CLEANUP_ENABLED=true`
- `RAG_PARSE_ENABLED=true`
- `RAG_PARSE_OCR_ENABLED=true`
- `RAG_PARSE_TESSERACT_LANGUAGE=eng+chi_sim`
- `RAG_PARSE_TESSERACT_PATH=`
- `RAG_PARSE_MAX_RETRY_COUNT=3`
- `RAG_PARSE_RETRY_BACKOFF_SECONDS=300`
- `RAG_PARSE_RETRY_SCHEDULER_ENABLED=true`
- `RAG_CHUNK_ENABLED=true`

测试边界：

- `test` profile 默认关闭上传链路与解析链路，避免在无 MySQL / MyBatis 上下文的测试里误装配业务 Bean

## 7. 当前阶段说明

当前已完成 `Phase 2`：

- 上传会话初始化
- Redis bitmap 断点续传状态
- MinIO 临时分片对象上传与最终对象合并
- MySQL Phase 2 基础表结构初始化
- Kafka 上传完成事件发布与消费
- MinIO 下载最终对象
- Tika / Tesseract 统一解析
- `document_parse_result` 解析结果落库骨架
- 解析失败原因落库与重试 / 死信状态骨架
- 临时分片对象立即清理与兜底清理
- 解析失败任务自动重试调度
- 死信补偿执行入口
- `chunk` 任务骨架与文档解析完成事件骨架

当前尚未进入完整实现阶段的核心能力：

- 结构切块与语义切块
- Embedding 生成与 ES 索引写入
- 混合检索、重排、上下文压缩
- DeepSeek 问答与引用返回

后续推进以 `docs/spec/plan.md` 为准。
