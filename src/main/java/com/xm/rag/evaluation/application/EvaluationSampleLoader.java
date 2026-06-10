package com.xm.rag.evaluation.application;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 评测样本加载器。
 */
@Component
public class EvaluationSampleLoader {

    /**
     * JSON 序列化工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * 构造样本加载器。
     *
     * @param objectMapper JSON 序列化工具
     */
    public EvaluationSampleLoader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 加载评测样本列表。
     *
     * @param datasetPath 数据集文件路径
     * @return 样本列表
     * @throws IOException 读取异常
     */
    public List<EvaluationSample> loadSamples(Path datasetPath) throws IOException {
        JavaType javaType = objectMapper.getTypeFactory()
            .constructCollectionType(List.class, EvaluationSample.class);
        return objectMapper.readValue(datasetPath.toFile(), javaType);
    }
}
