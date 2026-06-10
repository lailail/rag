package com.xm.rag.evaluation.application;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 压测命令行入口。
 */
@Component
@ConditionalOnProperty(prefix = "rag.load-test", name = "enabled", havingValue = "true")
public class LoadTestCommandLineRunner implements CommandLineRunner {

    /**
     * 压测服务。
     */
    private final LoadTestApplicationService loadTestApplicationService;

    /**
     * 构造压测 runner。
     *
     * @param loadTestApplicationService 压测服务
     */
    public LoadTestCommandLineRunner(LoadTestApplicationService loadTestApplicationService) {
        this.loadTestApplicationService = loadTestApplicationService;
    }

    /**
     * 启动压测。
     *
     * @param args 启动参数
     * @throws Exception 执行异常
     */
    @Override
    public void run(String... args) throws Exception {
        loadTestApplicationService.runLoadTest();
    }
}
