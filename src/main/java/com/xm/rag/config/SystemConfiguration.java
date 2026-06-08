package com.xm.rag.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 系统级公共配置。
 */
@Configuration
@EnableScheduling
public class SystemConfiguration {

    /**
     * 提供统一时钟，便于测试和时间控制。
     *
     * @return 系统 UTC 时钟
     */
    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }
}
