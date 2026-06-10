/**
 * 系统信息接口响应 DTO。
 */

/** 系统信息响应 */
export interface SystemInfoResponse {
  /** 应用名称 */
  name?: string;
  /** 当前激活的 profile */
  profile?: string;
  /** 应用版本 */
  version?: string;
  /** 构建时间 */
  buildTime?: string;
}
