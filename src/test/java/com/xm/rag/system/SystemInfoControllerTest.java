package com.xm.rag.system;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 系统信息接口测试。
 */
@WebMvcTest(SystemInfoController.class)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@TestPropertySource(properties = {"spring.application.name=rag", "spring.profiles.active=local"})
class SystemInfoControllerTest {

    /**
     * MockMvc 测试客户端。
     */
    private final MockMvc mockMvc;

    /**
     * 构造测试类。
     *
     * @param mockMvc MockMvc 客户端
     */
    SystemInfoControllerTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    /**
     * 验证系统信息接口返回应用名和环境。
     *
     * @throws Exception 请求失败时抛出
     */
    @Test
    void shouldReturnSystemInfo() throws Exception {
        mockMvc.perform(get("/api/v1/system/info"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("rag"))
            .andExpect(jsonPath("$.profile").value("local"));
    }
}
