/**
 * 问答相关 API 请求函数。
 */

import { apiRequest } from "./client";
import type { AnswerQueryRequest, AnswerQueryResponse } from "../dto/query";

/**
 * 提交问题并获取答案。
 * 对应后端接口 POST /api/v1/query/answer。
 *
 * @param request 问答请求参数
 * @returns 问答响应（含答案、引用和 traceId）
 */
export async function submitQuestion(
  request: AnswerQueryRequest
): Promise<AnswerQueryResponse> {
  return apiRequest<AnswerQueryResponse>("/api/v1/query/answer", {
    method: "POST",
    body: JSON.stringify(request),
  });
}
