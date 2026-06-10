/**
 * 统一 API 请求客户端。
 * 封装 fetch，提供统一的 baseURL、超时、traceId 透传和错误处理。
 */

/** API 基础地址，从环境变量读取，开发环境通过 Next.js rewrites 代理可留空 */
const BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "";

/** 请求超时时间（毫秒） */
const REQUEST_TIMEOUT_MS = 30_000;

/** traceId 请求头键名，与后端 TraceIdFilter 保持一致 */
const TRACE_ID_HEADER = "X-Trace-Id";

/**
 * 统一 API 错误类。
 * 包含 HTTP 状态码和服务端返回的错误信息。
 */
export class ApiError extends Error {
  /** HTTP 状态码 */
  status: number;
  /** 服务端错误码（如有） */
  code?: string;

  constructor(message: string, status: number, code?: string) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.code = code;
  }
}

/**
 * 生成简化的 traceId。
 * 使用 crypto.randomUUID()，不可用时回退到时间戳+随机数。
 */
function generateTraceId(): string {
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    return crypto.randomUUID();
  }
  // 回退：生成简化的 traceId
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

/**
 * 发送 HTTP 请求并返回解析后的 JSON 数据。
 * 自动附加 traceId 请求头，统一处理超时和错误。
 *
 * @param path - 请求路径（如 "/api/v1/system/info"）
 * @param options - fetch 选项
 * @returns 响应 JSON 数据
 * @throws ApiError 当请求失败、超时或服务端返回错误时
 */
export async function apiRequest<T>(
  path: string,
  options?: RequestInit
): Promise<T> {
  const url = `${BASE_URL}${path}`;
  const traceId = generateTraceId();

  // 创建 AbortController 用于超时控制
  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    const response = await fetch(url, {
      ...options,
      headers: {
        "Content-Type": "application/json",
        [TRACE_ID_HEADER]: traceId,
        ...options?.headers,
      },
      signal: controller.signal,
    });

    clearTimeout(timeoutId);

    // HTTP 非 2xx 状态码统一转为 ApiError
    if (!response.ok) {
      let errorMessage = `请求失败，状态码 ${response.status}`;
      let errorCode: string | undefined;

      try {
        const errorBody = await response.json();
        errorMessage = errorBody.message ?? errorMessage;
        errorCode = errorBody.code;
      } catch {
        // 响应体不是 JSON，使用默认错误消息
      }

      throw new ApiError(errorMessage, response.status, errorCode);
    }

    // 204 No Content
    if (response.status === 204) {
      return undefined as T;
    }

    return (await response.json()) as T;
  } catch (error) {
    clearTimeout(timeoutId);

    // AbortError 表示超时
    if (error instanceof DOMException && error.name === "AbortError") {
      throw new ApiError("请求超时", 408);
    }

    // 已经是 ApiError，直接抛出
    if (error instanceof ApiError) {
      throw error;
    }

    // 网络错误
    throw new ApiError(
      `网络请求失败: ${error instanceof Error ? error.message : "未知错误"}`,
      0
    );
  }
}
