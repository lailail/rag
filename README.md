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

## 6. 当前骨架已接入的配置项

- `spring.datasource.*`
- `spring.data.redis.*`
- `spring.elasticsearch.uris`
- `spring.kafka.bootstrap-servers`
- `rag.storage.minio.*`

## 7. 当前阶段说明

当前代码只完成了基础工程骨架和配置接线，下面这些能力还没有进入实现阶段：

- 文档上传与断点续传
- Kafka 索引任务编排
- Tika / OCR 文档解析
- 结构切块与语义切块
- 混合检索、重排、上下文压缩
- DeepSeek 问答和引用返回

这些内容会按 `docs/spec/plan.md` 的阶段计划逐步落地。
