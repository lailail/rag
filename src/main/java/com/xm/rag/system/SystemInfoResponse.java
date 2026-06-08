package com.xm.rag.system;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 系统信息返回体。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SystemInfoResponse {

    /**
     * 应用名称。
     */
    private String name;

    /**
     * 当前生效环境。
     */
    private String profile;
}
