# Spring Boot Bootstrap Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a runnable Spring Boot project skeleton for the RAG system with configuration-based connectivity for MySQL, Redis, Elasticsearch, Kafka, and MinIO.

**Architecture:** Use a single Spring Boot application as the initial modular monolith, with clear package boundaries for bootstrap, shared configuration, and system health. Infrastructure clients are wired through Spring Boot auto-configuration where possible, and MinIO is exposed through a dedicated `@Configuration` and `@ConfigurationProperties` pair.

**Tech Stack:** Java 17, Spring Boot, Maven, MyBatis-Plus, MySQL, Redis, Elasticsearch, Kafka, MinIO, JUnit 5

---

### Task 1: Create the Maven project skeleton

**Files:**
- Create: `pom.xml`
- Create: `src/main/java/com/xm/rag/RagApplication.java`
- Create: `src/test/java/com/xm/rag/RagApplicationTests.java`

- [ ] **Step 1: Write the failing smoke test**

```java
package com.xm.rag;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class RagApplicationTests {

    @Test
    void should_load_application_context() {
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=RagApplicationTests test`
Expected: FAIL because `pom.xml` and Spring Boot application classes do not exist yet

- [ ] **Step 3: Write minimal implementation**

Create a Maven `pom.xml` using Spring Boot parent, Java 17, and these starters:

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Create the application entry:

```java
package com.xm.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RagApplication {

    public static void main(String[] args) {
        SpringApplication.run(RagApplication.class, args);
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -Dtest=RagApplicationTests test`
Expected: PASS

### Task 2: Add infrastructure dependencies and typed configuration

**Files:**
- Modify: `pom.xml`
- Create: `src/main/resources/application.yml`
- Create: `src/main/resources/application-local.yml`
- Create: `src/main/java/com/xm/rag/config/MinioProperties.java`
- Create: `src/main/java/com/xm/rag/config/MinioConfiguration.java`
- Create: `src/test/java/com/xm/rag/config/MinioConfigurationTest.java`

- [ ] **Step 1: Write the failing configuration test**

```java
package com.xm.rag.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.minio.MinioClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class MinioConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(MinioConfiguration.class))
        .withUserConfiguration(TestConfig.class)
        .withPropertyValues(
            "rag.storage.minio.endpoint=http://localhost:19000",
            "rag.storage.minio.access-key=minioadmin",
            "rag.storage.minio.secret-key=change_me_minio",
            "rag.storage.minio.bucket=rag-docs"
        );

    @Test
    void should_register_minio_client_and_properties() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(MinioClient.class);
            assertThat(context).hasSingleBean(MinioProperties.class);
        });
    }

    @Configuration
    @EnableConfigurationProperties(MinioProperties.class)
    static class TestConfig {
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=MinioConfigurationTest test`
Expected: FAIL because MinIO dependency and configuration classes do not exist yet

- [ ] **Step 3: Write minimal implementation**

Add Maven dependencies for:

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
    <version>${mybatis-plus.version}</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-elasticsearch</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.kafka</groupId>
    <artifactId>spring-kafka</artifactId>
</dependency>
<dependency>
    <groupId>io.minio</groupId>
    <artifactId>minio</artifactId>
    <version>${minio.version}</version>
</dependency>
```

Create `MinioProperties` with validated fields `endpoint`, `accessKey`, `secretKey`, `bucket`.

Create `MinioConfiguration` exposing:

```java
@Bean
public MinioClient minioClient(MinioProperties properties) {
    return MinioClient.builder()
        .endpoint(properties.getEndpoint())
        .credentials(properties.getAccessKey(), properties.getSecretKey())
        .build();
}
```

Create `application.yml` with shared app metadata and imported environment placeholders.

Create `application-local.yml` pointing to:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:13306/rag?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
  data:
    redis:
      host: localhost
      port: 6380
  elasticsearch:
    uris: http://localhost:19200
  kafka:
    bootstrap-servers: localhost:19092
rag:
  storage:
    minio:
      endpoint: http://localhost:19000
```

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -Dtest=MinioConfigurationTest test`
Expected: PASS

### Task 3: Add system info endpoint and startup guidance

**Files:**
- Create: `src/main/java/com/xm/rag/system/SystemInfoController.java`
- Create: `src/main/java/com/xm/rag/system/SystemInfoResponse.java`
- Create: `src/test/java/com/xm/rag/system/SystemInfoControllerTest.java`
- Modify: `README.md`

- [ ] **Step 1: Write the failing web test**

```java
package com.xm.rag.system;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SystemInfoController.class)
class SystemInfoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void should_return_system_info() throws Exception {
        mockMvc.perform(get("/api/v1/system/info"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("rag"))
            .andExpect(jsonPath("$.profile").exists());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `mvn -q -Dtest=SystemInfoControllerTest test`
Expected: FAIL because controller and response types do not exist yet

- [ ] **Step 3: Write minimal implementation**

Create controller returning a simple DTO/record:

```java
@RestController
@RequestMapping("/api/v1/system")
public class SystemInfoController {

    @GetMapping("/info")
    public SystemInfoResponse getSystemInfo() {
        return new SystemInfoResponse("rag", "local");
    }
}
```

Update `README.md` with:
- prerequisites
- `docker compose --env-file .env.example up -d`
- `mvn spring-boot:run -Dspring-boot.run.profiles=local`
- endpoint summary

- [ ] **Step 4: Run test to verify it passes**

Run: `mvn -q -Dtest=SystemInfoControllerTest test`
Expected: PASS

### Task 4: Verify the whole skeleton

**Files:**
- Modify: `README.md`

- [ ] **Step 1: Run the focused test suite**

Run: `mvn -q test`
Expected: PASS

- [ ] **Step 2: Run the application in local profile**

Run: `mvn spring-boot:run -Dspring-boot.run.profiles=local`
Expected: application starts with local endpoints wired for MySQL, Redis, ES, Kafka, and MinIO

- [ ] **Step 3: Document known limitations**

Record in `README.md` that:
- infrastructure connectivity is configuration-ready
- upload / parse / retrieval code is not implemented yet
- later phases will add real modules on top of this skeleton
