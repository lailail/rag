package com.xm.rag;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * 应用最小冒烟测试，确保 Spring Boot 上下文可以启动。
 */
@SpringBootTest
@ActiveProfiles("test")
class RagApplicationTests {

    /**
     * 验证应用上下文可以正常加载。
     */
    @Test
    void shouldLoadApplicationContext() {
    }
}
