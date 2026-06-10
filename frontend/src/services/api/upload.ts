/**
 * 文档上传相关 API 请求函数。
 */

import { apiRequest } from "./client";
import type {
  InitUploadSessionRequest,
  InitUploadSessionResponse,
  MarkPartCompletedResponse,
  CompleteUploadResponse,
} from "../dto/upload";

/**
 * 初始化上传会话。
 * 对应后端接口 POST /api/v1/uploads/init。
 *
 * @param request 上传会话参数
 * @returns 会话信息（含 uploadSessionId 和各分片预签名 URL）
 */
export async function initUploadSession(
  request: InitUploadSessionRequest
): Promise<InitUploadSessionResponse> {
  return apiRequest<InitUploadSessionResponse>("/api/v1/uploads/init", {
    method: "POST",
    body: JSON.stringify(request),
  });
}

/**
 * 标记指定分片已完成上传。
 * 对应后端接口 POST /api/v1/uploads/{uploadSessionId}/parts/{partNumber}/complete。
 *
 * @param uploadSessionId 上传会话 ID
 * @param partNumber 分片号
 * @param etag 分片对象 ETag
 * @returns 分片完成状态
 */
export async function markPartCompleted(
  uploadSessionId: string,
  partNumber: number,
  etag: string
): Promise<MarkPartCompletedResponse> {
  return apiRequest<MarkPartCompletedResponse>(
    `/api/v1/uploads/${uploadSessionId}/parts/${partNumber}/complete`,
    {
      method: "POST",
      body: JSON.stringify({ etag }),
    }
  );
}

/**
 * 完成上传会话。
 * 对应后端接口 POST /api/v1/uploads/{uploadSessionId}/complete。
 *
 * @param uploadSessionId 上传会话 ID
 * @returns 完成结果（含 documentId 和 indexTaskId）
 */
export async function completeUpload(
  uploadSessionId: string
): Promise<CompleteUploadResponse> {
  return apiRequest<CompleteUploadResponse>(
    `/api/v1/uploads/${uploadSessionId}/complete`,
    {
      method: "POST",
    }
  );
}

/**
 * 将分片数据直接上传到 MinIO 预签名 URL。
 * 不使用 apiRequest（直接 PUT 到 MinIO，不走后端 API）。
 *
 * @param uploadUrl MinIO 预签名上传地址
 * @param blob 分片二进制数据
 * @returns 响应头中的 ETag
 */
export async function uploadPartToUrl(
  uploadUrl: string,
  blob: Blob
): Promise<string> {
  const response = await fetch(uploadUrl, {
    method: "PUT",
    body: blob,
    headers: {
      "Content-Type": "application/octet-stream",
    },
  });

  if (!response.ok) {
    throw new Error(`分片上传失败，状态码 ${response.status}`);
  }

  // MinIO 返回的 ETag 在响应头中，去除首尾引号
  const etag = response.headers.get("ETag") ?? "";
  return etag.replace(/^"|"$/g, "");
}
