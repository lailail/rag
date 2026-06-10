package com.xm.rag.query.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 统一查询链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.query")
public class QueryProperties {

    /**
     * 是否启用统一查询链路。
     */
    private boolean enabled = true;
}
