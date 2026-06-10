package com.xm.rag.evaluation.application;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 离线评测命令行入口。
 */
@Component
@ConditionalOnProperty(prefix = "rag.eval", name = "enabled", havingValue = "true")
public class EvaluationCommandLineRunner implements CommandLineRunner {

    /**
     * 离线评测服务。
     */
    private final OfflineEvaluationApplicationService offlineEvaluationApplicationService;

    /**
     * 构造评测 runner。
     *
     * @param offlineEvaluationApplicationService 离线评测服务
     */
    public EvaluationCommandLineRunner(OfflineEvaluationApplicationService offlineEvaluationApplicationService) {
        this.offlineEvaluationApplicationService = offlineEvaluationApplicationService;
    }

    /**
     * 启动离线评测。
     *
     * @param args 启动参数
     * @throws Exception 执行异常
     */
    @Override
    public void run(String... args) throws Exception {
        offlineEvaluationApplicationService.runEvaluation();
    }
}
