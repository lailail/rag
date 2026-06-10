# CLAUDE.md

本文件为 Claude Code（claude.ai/code）在本仓库中工作时提供强制性指引。

---

## 1. 项目定位

本项目是一个面向租户隔离场景的企业级 RAG 系统，核心能力包括：

- 文档上传与断点续传
- 原生文档与扫描件统一解析
- 结构切块与语义切块
- Embedding、索引与重建
- 混合检索、重排、上下文压缩
- 多轮问答、文档级引用、评测与观测

默认技术栈：Java + Spring Boot、MyBatis-Plus + MySQL、Elasticsearch、MinIO、Redis、Kafka、Apache Tika + Tesseract、AgentScope Java。

当前阶段：**Phase 6**（Phase 1-5 已完成）。

---

## 2. 工作顺序

每次开始工作前，按以下顺序执行：

1. 阅读本文件 `CLAUDE.md`
2. 阅读 `docs/spec/00-总览与治理/开发计划.md`，确认当前阶段和非目标
3. 阅读 `docs/spec/00-总览与治理/架构总览.md`，确认链路和职责边界
4. 阅读本次变更涉及的专题文档
5. 如有接口、行为、结构变化，先改文档再改代码
6. 只实现当前阶段的一个小任务，不跨阶段顺手扩张范围
7. 每次代码更新后，必须立即同步修正受影响文档，禁止代码和文档长期漂移
8. 完成后做编译、测试、运行态验证，并同步文档

---

## 3. 事实来源优先级

遇到冲突时按以下优先级判断：

1. 当前任务直接要求
2. `docs/spec/00-总览与治理/开发计划.md`
3. `docs/spec/00-总览与治理/架构总览.md`
4. `docs/spec/00-总览与治理/工程规则.md`
5. 相关专题文档
6. `docs/spec/00-总览与治理/已知问题.md`
7. `docs/spec/00-总览与治理/V1后路线图.md`

如果现有文档无法覆盖当前决策，先补文档或新增 ADR（`docs/spec/05-架构决策记录/`），再动代码。

---

## 4. 构建与测试命令

```bash
# 先复制环境变量模板（PowerShell）
Copy-Item .env.example .env

# 启动本地中间件（MySQL:13306、Redis:6381、ES:19200、MinIO API:19000、MinIO Console:19001、Kafka:19092）
docker compose --env-file .env up -d

# 编译并启动应用（local profile）
mvn spring-boot:run -Dspring-boot.run.profiles=local

# 运行全部测试（test profile 禁用所有外部依赖，纯单元测试运行）
mvn test

# 运行单个测试类
mvn test -Dtest=DocumentChunkApplicationServiceTest

# 运行单个测试方法
mvn test -Dtest=DocumentChunkApplicationServiceTest#shouldChunkDocument

# 仅编译（跳过测试）
mvn compile

# 离线评测入口（PowerShell）
.\scripts\phase6\run-eval.ps1

# 压测入口（PowerShell）
.\scripts\phase6\run-load-test.ps1
```

测试 profile（`application-test.yml`）会禁用 DataSource、MyBatis-Plus 自动装配以及所有 RAG 业务模块（`rag.*.enabled=false`），测试在无真实基础设施的环境下隔离运行。

关键接口：

- 系统信息：`GET /api/v1/system/info`
- 上传初始化：`POST /api/v1/uploads/init`
- 分片完成：`POST /api/v1/uploads/{uploadSessionId}/parts/{partNumber}/complete`
- 上传完成：`POST /api/v1/uploads/{uploadSessionId}/complete`
- 单文档重建：`POST /api/v1/index/rebuild`
- 统一问答：`POST /api/v1/query/answer`

---

## 5. 架构概览

采用**六边形/端口适配器架构**，按业务能力垂直切分（而非水平分层）。每个业务能力是一个顶层包（`com.xm.rag.<capability>`），内部按需包含子层：

```
<capability>/
  api/            — REST 控制器、请求/响应 DTO
  application/    — 应用服务（用例编排）、*Command、*Result、*Properties
  domain/         — 领域模型、领域事件、枚举
  port/           — 外部依赖 SPI 接口
  infrastructure/ — SPI 实现、Kafka 监听器、外部 API 客户端
  persistence/    — MyBatis Mapper、实体、仓储实现
```

并非每个业务能力都需要全部子层——按需取舍。

### 5.1 业务能力包及其职责

| 包 | 职责 | Phase |
|---|------|-------|
| `upload` | MinIO 分片上传、Redis bitmap 断点续传、上传会话生命周期管理 | 2 |
| `ingestion` | Tika+Tesseract 统一解析、消费 `UploadCompletedEvent`、解析重试与死信补偿 | 2 |
| `chunk` | 文档切块（父子块）、消费 `DocumentParsedEvent` | 3 |
| `embedding` | 阿里 DashScope 向量化、消费 `ChunkedDocumentEvent` | 3 |
| `index` | ES 索引写入、单文档重建 API、消费 `ChunkEmbeddedEvent` | 3 |
| `retrieval` | Query Rewrite、词法+向量双路召回、RRF 融合、重排、上下文压缩 | 4 |
| `answer` | DeepSeek 答案生成、文档级引用映射、提示词模板 | 5 |
| `session` | AgentScope Java 会话与记忆编排、对话历史、摘要 | 5 |
| `query` | **统一查询编排器**，端到端串联完整查询链路 | 6 |
| `evaluation` | 离线评测 runner + 压测 runner（`CommandLineRunner`，通过 profile 激活） | 6 |
| `observability` | `TraceIdFilter`（HTTP 请求头→MDC）+ `TraceIdHolder`、Micrometer 指标 | 6 |
| `config` | Spring `@Configuration` 类（Kafka、MyBatis、MinIO、系统时钟） | 1 |
| `system` | 系统信息健康端点 `GET /api/v1/system/info` | 1 |

### 5.2 事件驱动入库链路（Kafka 异步编排）

```
Upload → rag.document.uploaded → Parse → rag.document.parsed → Chunk
  → rag.document.chunked → Embedding → rag.document.embedded → Index（写入 ES）
```

每一步是独立的 consumer group，使用独立 topic。消息反序列化时的 trusted packages 在 `application.yml` 中按阶段声明。任务追踪通过 `index_task` 表的状态机完成（字段：`task_type`、`task_status`、`retry_count`、`dead_lettered_at`），由 `ParseTaskRetryScheduler` 负责定时重试。

### 5.3 同步查询链路（RagQueryApplicationService 编排）

```
加载会话上下文 → Query Rewrite → 召回（词法+向量双路 RRF 融合）
  → 重排 → 上下文压缩 → 答案生成 → 回写会话
```

每一步通过 `RagMetricsRecorder` 记录耗时和计数器（`rag_*_latency_ms`），支持 `enabled` 开关和优雅降级。回退链路通过各服务返回结果中的 `fallbackUsed` 标记统一汇总。

### 5.4 关键设计约定

- **依赖反转**：所有外部依赖隐藏在 port 接口后，实现类通过 `@ConditionalOnProperty(prefix="rag.<module>", name="enabled")` 控制加载。测试在 port 边界注入 fake/mock
- **配置化**：运行时参数全部在 `application.yml` 的 `rag.*` 命名空间下，支持环境变量覆盖（如 `RAG_UPLOAD_ENABLED`）。每个模块有独立的 `*Properties` 类
- **`index_task` 状态机**：每篇文档的全生命周期通过该表追踪，`ParseTaskRetryScheduler` 负责死信重试。文档重建时通过版本号门禁清理旧数据后重新入队
- **上传状态**：由 MinIO + Redis bitmap 共同管理，临时分片对象清理由"主链路最佳努力清理 + 定时兜底清理"共同承担

---

## 6. 工程总规则

以下规则是长期有效、跨模块通用的硬性约束。

### 6.1 分层与模块边界

- `Controller` 只负责协议转换和参数校验，不承载业务编排
- `Application` 负责用例编排，`Domain` 负责核心业务规则，`Infrastructure` 负责外部系统接入
- 不允许跨层随意调用绕过边界
- 数据源接入、解析、切块、索引、检索、重排、生成必须职责分离
- 模型调用必须通过 provider 抽象（`AnswerProvider`、`EmbeddingProvider` 等），不允许写死在业务 service
- Elasticsearch 查询构造必须集中管理，不允许分散在多个 service 里复制拼接
- prompt 模板必须集中管理，不允许散落在业务代码中

### 6.2 编码规范

- **所有类必须有中文注释**
- **所有方法必须有中文注释**
- **所有实体类的每一个字段都必须补充中文注释**，解释字段含义、业务用途或状态语义，禁止只保留无说明的字段声明
- **方法内部的重要代码必须补充中文注释**，尤其是关键业务判断、状态流转、外部系统交互和异常处理分支
- **禁止使用 Java `record`**，统一使用普通 `class` 配合 Lombok（`@Data`、`@Builder` 等）减少手写样板代码
- **构造器注入**，禁止字段上的 `@Autowired`
- **禁止神秘常量**，必须提取为命名常量或配置项
- **禁止在业务类中硬编码** 长 prompt、长 SQL、长 DSL、长脚本——抽取到配置或模板文件
- 错误码和异常分类统一管理

### 6.3 配置规则

以下内容必须配置化，不允许硬编码：

- 模型名称、检索 topK、rerank topK
- 上下文压缩 token 预算
- topic 名称、索引名称
- 重试次数、超时时间

### 6.4 日志规范

- 重要代码路径必须增加日志输出，至少覆盖：入口、关键状态变更、外部系统调用成功/失败、异常分支
- 日志必须可定位排障，必须携带 `traceId`/`tenantId`/`documentId`/`sessionId`/`indexTaskId` 等关键业务字段
- **禁止模糊日志**（如"执行失败"），必须写明原因和关键上下文
- 日志字段命名保持全局一致
- 日志 pattern 必须包含 `traceId`：`%X{traceId:-}`（已在 `application.yml` 中配置）

### 6.5 租户隔离

- 所有文档、会话、检索、索引操作必须带租户边界
- **不允许为图省事绕过租户过滤**
- Elasticsearch 查询必须包含 `tenantId` 过滤条件
- 缓存键必须显式包含租户标识
- 不允许只靠前端限制租户访问

### 6.6 版本化约束

- embedding 模型必须可替换，必须有版本字段（`embeddingVersion`）
- rerank 模型必须可替换
- prompt（query rewrite、answer、citation 等）必须版本化
- 切块策略变更必须有版本号
- ES mapping 变更前必须评估是否需要新索引或迁移
- Kafka 消息体变更必须保持向后兼容或升级版本
- 不允许在没有版本字段的情况下切换 embedding 模型

### 6.7 前端工程规则

以下规则来自 `前端总体规划.md`，与后端规则同等约束力：

**编码规范**：
- 所有页面组件、业务组件、hooks、服务层方法必须有中文注释
- 页面文案统一使用中文
- TypeScript 默认禁止 `any`，复杂对象显式声明 `type` 或 `interface`
- 禁止把 mock 数据长期硬编码在业务页面中

**组件与分层**：
- 单文件职责清晰，避免超长页面组件
- 页面组件不直接承载复杂数据转换逻辑（放在 `services`、`utils` 或业务 mapper）
- 基础组件不得依赖具体业务模块

**API 层约束**：
- 所有接口请求必须经过统一 API 层（`services/api/client.ts`），禁止在页面组件里直接 `fetch` 或 `axios`
- 禁止在页面中硬编码接口路径、租户键名、状态值
- 前端不硬编码后端枚举语义，不猜测状态机

**样式约束**：
- 主题优先通过 Ant Design Token 管理
- 页面私有样式优先使用 CSS Modules
- 禁止在多个页面复制粘贴大段样式

**可观测约束**：
- 上传开始/完成/失败、问答提交/成功/失败、文档重建触发等关键交互必须保留 traceId 埋点位
- 前端至少保留 `traceId`、`queryId`、`sessionId`、`documentId` 用于问题定位

**状态管理**：
- 服务端状态统一用 TanStack Query，必须定义稳定的 query key
- 客户端状态统一用 Zustand，store 按业务域拆分
- 禁止把服务端结果镜像复制到 Zustand，禁止把表单字段大量塞进全局 store

---

## 7. 文档同步规则

以下映射关系定义了"改什么代码就必须同步更新什么文档"：

| 变更类型 | 必须更新的文档 |
|---------|-------------|
| 改阶段边界 | `docs/spec/00-总览与治理/开发计划.md` |
| 改架构职责 | `docs/spec/00-总览与治理/架构总览.md` |
| 改工程约束 | `docs/spec/00-总览与治理/工程规则.md` 或 `docs/spec/00-总览与治理/工程约束.md` |
| 改上传/解析/索引链路 | `docs/spec/02-核心链路设计/文档接入链路.md` |
| 改切块策略 | `docs/spec/01-产品与领域设计/切块规则.md` |
| 改检索策略 | `docs/spec/01-产品与领域设计/检索策略.md` |
| 改 prompt | `docs/spec/01-产品与领域设计/提示词模板规范.md` |
| 改评测口径 | `docs/spec/01-产品与领域设计/评测方案.md` |
| 改中间件部署、端口或本地环境约定 | `docs/spec/03-部署与运维/基础设施规划.md` |
| 阶段性妥协 | `docs/spec/00-总览与治理/已知问题.md` |
| 非 V1 范围新方向 | `docs/spec/00-总览与治理/V1后路线图.md` |

**强制规则**：

- 每一次代码更新完成后，都必须检查并修正受影响的现有文档，不能等到阶段末尾再补
- 如果本次代码改动经过检查后确认不影响任何文档，也必须显式写出"本次无需改文档"的判断依据
- 新增或删除系统链路、修改索引结构/表结构/事件结构时，必须同步文档
- 接口变化和行为变化必须同步文档
- 所有计划文档、任务文档、执行记录文档默认统一使用中文编写，禁止新增英文计划文档
- 禁止只改代码不改文档，禁止把文档修正拖到后续统一补录，禁止只在聊天里口头说明风险而不落文档

---

## 8. 开发边界（V1 范围）

默认 V1 范围：
- 单体或模块化单仓工程骨架
- MinIO 分片上传与 Redis bitmap 断点续传
- Kafka 异步解析与索引
- Tika + Tesseract 统一解析
- 结构切块 + 语义细分
- ES 混合检索 + 小规模 rerank
- 上下文压缩
- DeepSeek 问答 + 文档级引用
- 离线评测 runner + 压测 runner + traceId/MDC 观测链路

默认**不在** V1 范围（写入 `V1后路线图.md`，不混进当前任务）：
- 多模态复杂文档理解增强
- 高精度表格结构恢复
- 完整 ACL 与细粒度权限体系
- 多地域与多集群容灾
- 完整前端产品化界面

### 8.1 ADR 触发条件

出现以下情况时，必须新增 ADR（`docs/spec/05-架构决策记录/`）：
- 核心基础设施替换
- 检索主路径改变
- 索引结构大改
- 权限模型改变
- 核心模型供应商或调用模式改变

---

## 9. 验证要求

每次完成前至少验证：

1. 编译通过（`mvn compile`）
2. 相关单测通过（`mvn test` 或指定测试类）
3. 关键运行链路能跑通（必要时启动应用做运行态验证）
4. 本次代码改动涉及的文档已同步修正
5. 如果是阶段性实现，已登记 `known-issues`

禁止只改代码不改文档，禁止把文档修正拖到后续统一补录。涉及链路编排的改动必须至少做一次运行态验证。修复 bug 必须优先补回归测试。

---

## 10. 当前已知问题

详见 `docs/spec/00-总览与治理/已知问题.md`：

- **ISSUE-001**：Phase 6 评测/压测 runner 已落地，但尚未在真实模型、真实索引和真实业务数据环境下生成正式基线产物
- **ISSUE-002**：上传链路采用临时对象加 compose，而不是 MinIO 原生 multipart SDK，影响上传时延和临时对象治理成本
- **ISSUE-003**：`test` profile 默认关闭重量级业务自动装配，纯 Spring 上下文测试不覆盖真实外部依赖链路
- **ISSUE-004**：OCR 依赖宿主机提供 Tesseract 运行时，尚未容器化

---

## 11. 关键外部依赖

| 依赖 | 用途 | 备注 |
|------|------|------|
| 阿里 DashScope | embedding（`text-embedding-v4`，1024 维） | 兼容 OpenAI 接口格式 |
| DeepSeek | 答案生成（`deepseek-chat`） | 兼容 OpenAI 接口格式 |
| Tesseract | 本地 OCR 二进制程序 | 需宿主机安装 |
| AgentScope Java | 会话与记忆编排 | — |
| MySQL 8.4 | 元数据与任务状态 | 宿主机端口 `13306` |
| Redis 7.4 | 上传进度（bitmap）、缓存 | 宿主机端口 `6381` |
| Elasticsearch 8.10 | 检索索引 | 宿主机端口 `19200` |
| MinIO | 文档对象存储 | API: `19000`，Console: `19001` |
| Kafka | 异步事件编排 | 宿主机端口 `19092` |

---

## 12. spec 文档索引

```
docs/spec/
  00-总览与治理/
    开发计划.md       — 阶段路线图、范围边界、验收标准、非目标
    架构总览.md       — 系统拆分、主链路、模块职责边界
    工程规则.md       — 分层、模块边界、编码、配置、日志、租户、文档规则
    工程约束.md       — 数据源接入、切块、索引、prompt、事件接口兼容约束
    已知问题.md       — 阶段性妥协与已知问题登记
    V1后路线图.md     — 非 V1 范围候选方向
  01-产品与领域设计/
    数据源规范.md     — 数据源接入生命周期
    切块规则.md       — 切块策略与版本
    索引设计.md       — ES mapping 与索引设计
    检索策略.md       — 混合检索、RRF 融合、重排规则
    重排与上下文压缩.md
    会话记忆策略.md   — AgentScope 会话编排规则
    提示词模板规范.md — prompt 版本化与结构规范
    评测方案.md       — 评测口径与基线定义
    前端总体规划.md
    前端页面地图.md
  02-核心链路设计/
    文档接入链路.md   — 上传→解析→索引全链路
  03-部署与运维/
    基础设施规划.md   — 中间件部署、端口规划、网络拓扑
    可观测性方案.md   — 日志、指标、trace 策略
    运行手册.md       — 评测/压测/排障操作步骤
    观测与压测方案.md
  04-任务与执行记录/   — 各阶段任务分解与执行记录
  05-架构决策记录/    — ADR
```
