# RAG Project

## 1. 项目说明

这是一个面向企业知识库场景的 RAG 项目骨架，当前阶段重点是：

- Spring Boot 工程初始化
- 基础中间件本地开发接入
- 配置化连接 MySQL、Redis、Elasticsearch、Kafka、MinIO
- 为后续上传、解析、切块、检索和问答链路预留统一入口

## 2. 环境要求

- JDK 17
- Maven 3.9+
- Docker Desktop 或兼容 Docker 的运行环境

## 3. 启动本地中间件

复制环境变量模板后，按需修改密码或端口：

```powershell
Copy-Item .env.example .env
```

启动本地中间件：

```powershell
docker compose --env-file .env.example up -d
```

默认宿主机端口：

- MySQL: `13306`
- Redis: `6380`
- Elasticsearch: `19200`
- MinIO API: `19000`
- MinIO Console: `19001`
- Kafka: `19092`

Phase 2 上传模块默认开启，也可以通过环境变量关闭：

- `RAG_UPLOAD_ENABLED=true`
- `test` profile 会自动关闭上传链路，避免在无 MySQL / MyBatis 上下文的测试里误装配上传 Bean

## 4. 启动应用

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## 5. 验证接口

应用启动后，可以访问：

```text
GET http://localhost:8080/api/v1/system/info
```

预期返回：

```json
{
  "name": "rag",
  "profile": "local"
}
```

Phase 2 上传接口草案：

```text
POST /api/v1/uploads/init
POST /api/v1/uploads/{uploadSessionId}/parts/{partNumber}/complete
POST /api/v1/uploads/{uploadSessionId}/complete
```

说明：

- `init` 返回上传会话、分片数量和每个临时分片对象的预签名上传地址
- `parts/{partNumber}/complete` 用于标记某个分片已上传完成，并更新 Redis bitmap
- `complete` 会校验位图状态、触发 MinIO `composeObject` 生成最终对象、创建文档与索引任务骨架并发送 Kafka 事件

## 6. 当前骨架已接入的配置项

- `spring.datasource.*`
- `spring.data.redis.*`
- `spring.elasticsearch.uris`
- `spring.kafka.bootstrap-servers`
- `rag.upload.*`
- `rag.storage.minio.*`

## 7. 当前阶段说明

当前代码已经完成：

- 基础工程骨架和中间件配置接线
- MinIO 客户端装配
- 最小系统信息接口

当前正在推进的 Phase 2 能力：

- 上传会话初始化
- Redis bitmap 断点续传状态
- 临时分片对象上传与最终对象合并
- Kafka 上传完成事件骨架

下面这些能力还没有进入实现阶段：

- Tika / OCR 文档解析
- 结构切块与语义切块
- 混合检索、重排、上下文压缩
- DeepSeek 问答和引用返回

这些内容会按 `docs/spec/plan.md` 的阶段计划逐步落地。
