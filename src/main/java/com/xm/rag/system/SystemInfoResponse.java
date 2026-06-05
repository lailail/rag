package com.xm.rag.system;

/**
 * 系统信息返回体。
 *
 * @param name 应用名称
 * @param profile 当前生效环境
 */
public record SystemInfoResponse(String name, String profile) {
}
