package com.xm.rag.config;

import javax.sql.DataSource;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 持久化配置。
 */
@Configuration
@ConditionalOnBean(DataSource.class)
@MapperScan("com.xm.rag.upload.persistence.mapper")
public class MybatisPersistenceConfiguration {
}
