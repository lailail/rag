package com.xm.rag.system;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统信息接口。
 */
@RestController
@RequestMapping("/api/v1/system")
public class SystemInfoController {

    /**
     * 应用名称。
     */
    private final String applicationName;

    /**
     * Spring 环境对象。
     */
    private final Environment environment;

    /**
     * 构造控制器。
     *
     * @param applicationName 应用名称
     * @param environment Spring 环境
     */
    public SystemInfoController(@Value("${spring.application.name:rag}") String applicationName,
                                Environment environment) {
        this.applicationName = applicationName;
        this.environment = environment;
    }

    /**
     * 返回当前系统基础信息。
     *
     * @return 系统信息
     */
    @GetMapping("/info")
    public SystemInfoResponse getSystemInfo() {
        String profile = Arrays.stream(environment.getActiveProfiles())
            .findFirst()
            .orElse("default");
        if (profile.contains(",")) {
            profile = Arrays.stream(profile.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.joining(","));
        }
        return new SystemInfoResponse(applicationName, profile);
    }
}
