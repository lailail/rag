/**
 * 问答相关接口 DTO 类型定义。
 */

/** 统一问答请求 */
export interface AnswerQueryRequest {
  /** 查询唯一标识（前端生成 UUID） */
  queryId: string;
  /** 租户标识 */
  tenantId: string;
  /** 知识库标识 */
  kbId: string;
  /** 会话标识 */
  sessionId: string;
  /** 用户问题 */
  question: string;
  /** 显式限定的文档标识列表 */
  documentIds?: string[];
  /** 显式限定的文件名列表 */
  fileNames?: string[];
  /** 显式限定的章节路径列表 */
  sectionPaths?: string[];
}

/** 单条引用信息 */
export interface AnswerCitation {
  /** 引用来源文档标识 */
  documentId: string;
  /** 引用来源文件名 */
  fileName: string;
  /** 命中的原始块标识列表 */
  chunkIds: string[];
  /** 命中的章节路径列表 */
  sectionPaths: string[];
  /** 用于展示的引用片段摘要 */
  snippet: string;
}

/** 统一问答响应 */
export interface AnswerQueryResponse {
  /** 查询唯一标识 */
  queryId: string;
  /** 链路追踪标识 */
  traceId: string;
  /** 答案正文 */
  answerText: string;
  /** 是否为无答案结果 */
  noAnswer: boolean;
  /** 是否发生了回退 */
  fallbackUsed: boolean;
  /** 引用结果列表 */
  citations: AnswerCitation[];
  /** 全链路耗时（毫秒） */
  totalLatencyMs: number;
}
