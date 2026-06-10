/**
 * 上传相关接口 DTO 类型定义。
 */

/** 单分片上传描述 */
export interface PartUploadDescriptor {
  /** 分片号（从 1 开始） */
  partNumber: number;
  /** MinIO 临时对象键 */
  objectKey: string;
  /** MinIO 预签名上传 URL */
  uploadUrl: string;
}

/** 初始化上传会话请求 */
export interface InitUploadSessionRequest {
  /** 租户 ID */
  tenantId: string;
  /** 知识库 ID */
  kbId: string;
  /** 文件名 */
  fileName: string;
  /** MIME 类型 */
  contentType: string;
  /** 文件总大小（字节） */
  fileSize: number;
  /** 请求的分片大小（字节），可选 */
  requestedPartSize?: number;
}

/** 初始化上传会话响应 */
export interface InitUploadSessionResponse {
  /** 上传会话 ID */
  uploadSessionId: string;
  /** MinIO 桶名 */
  bucket: string;
  /** 分片大小（字节） */
  partSize: number;
  /** 总分片数 */
  partCount: number;
  /** 会话过期时间 */
  expiresAt: string;
  /** 各分片上传描述 */
  parts: PartUploadDescriptor[];
}

/** 标记分片完成响应 */
export interface MarkPartCompletedResponse {
  /** 上传会话 ID */
  uploadSessionId: string;
  /** 已完成分片数 */
  uploadedPartCount: number;
  /** 总分片数 */
  partCount: number;
  /** 是否全部完成 */
  completed: boolean;
}

/** 完成上传会话响应 */
export interface CompleteUploadResponse {
  /** 上传会话 ID */
  uploadSessionId: string;
  /** 文档 ID */
  documentId: string;
  /** 索引任务 ID */
  indexTaskId: string;
  /** 最终对象存储键 */
  finalObjectKey: string;
}
