/**
 * 系统信息相关 API 请求函数。
 */

import { apiRequest } from "./client";
import type { SystemInfoResponse } from "../dto/system";

/**
 * 获取系统信息。
 * 对应后端接口 GET /api/v1/system/info。
 *
 * @returns 系统信息响应
 */
export async function getSystemInfo(): Promise<SystemInfoResponse> {
  return apiRequest<SystemInfoResponse>("/api/v1/system/info");
}
