# Phase 2 Upload Bootstrap Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the Phase 2 upload orchestration slice for the RAG system, including upload session initialization, Redis bitmap progress tracking, MinIO presigned part uploads using temporary objects, compose-on-complete, and Kafka event publication.

**Architecture:** Keep Spring Boot as a modular monolith and introduce clear application ports for session persistence, object storage, progress tracking, and event publication. Use MinIO presigned PUT URLs for temporary part objects and `composeObject` to merge them into the final object, allowing Phase 2 to deliver resumable upload behavior without relying on hidden multipart SDK internals.

**Tech Stack:** Java 17, Spring Boot, MyBatis-Plus, Redis, MinIO, Kafka, JUnit 5, Mockito

---

### Task 1: Update spec docs to reflect the Phase 2 execution approach

**Files:**
- Modify: `docs/spec/00-总览与治理/开发计划.md`
- Modify: `docs/spec/02-核心链路设计/文档接入链路.md`
- Modify: `docs/spec/00-总览与治理/已知问题.md`
- Modify: `README.md`

- [ ] **Step 1: Document the current phase and upload approach**
- [ ] **Step 2: Record that V1 Phase 2 uses temporary-part-object uploads plus compose**
- [ ] **Step 3: Register any deliberate gaps in `已知问题.md`**

### Task 2: Add upload domain and persistence skeleton

**Files:**
- Create: `src/main/java/com/xm/rag/upload/domain/*.java`
- Create: `src/main/java/com/xm/rag/upload/persistence/entity/*.java`
- Create: `src/main/java/com/xm/rag/upload/persistence/mapper/*.java`
- Create: `src/main/java/com/xm/rag/upload/persistence/*.java`
- Create: `src/test/java/com/xm/rag/upload/application/UploadSessionServiceTest.java`

- [ ] **Step 1: Write a failing service test for upload initialization**
- [ ] **Step 2: Implement minimal domain types, repository ports, and MyBatis-Plus entities/mappers**
- [ ] **Step 3: Verify initialization logic calculates part size, part count, keys, and saved session state**

### Task 3: Add Redis progress and MinIO object storage adapters

**Files:**
- Create: `src/main/java/com/xm/rag/upload/infrastructure/RedisUploadProgressStore.java`
- Create: `src/main/java/com/xm/rag/upload/infrastructure/MinioUploadObjectStorage.java`
- Create: `src/test/java/com/xm/rag/upload/infrastructure/RedisUploadProgressStoreTest.java`
- Create: `src/test/java/com/xm/rag/upload/infrastructure/MinioUploadObjectStorageTest.java`

- [ ] **Step 1: Write failing tests for bitmap progress operations and presigned part URL generation**
- [ ] **Step 2: Implement Redis bitmap operations and MinIO presigned/compose behavior**
- [ ] **Step 3: Verify part URLs target temp objects and complete flow composes the final object**

### Task 4: Add Kafka publication and upload API layer

**Files:**
- Create: `src/main/java/com/xm/rag/upload/api/*.java`
- Create: `src/main/java/com/xm/rag/upload/application/*.java`
- Create: `src/main/java/com/xm/rag/upload/infrastructure/KafkaUploadEventPublisher.java`
- Create: `src/test/java/com/xm/rag/upload/api/UploadControllerTest.java`

- [ ] **Step 1: Write failing web tests for `init`, `mark part complete`, and `complete upload` endpoints**
- [ ] **Step 2: Implement controller, request/response DTOs, application service, and Kafka publisher**
- [ ] **Step 3: Verify complete flow persists document/index task skeleton and publishes upload-completed event**

### Task 5: Wire configuration and verify the Phase 2 slice

**Files:**
- Modify: `src/main/resources/application-local.yml`
- Modify: `README.md`

- [ ] **Step 1: Add upload-related configuration properties**
- [ ] **Step 2: Run `mvn -q verify`**
- [ ] **Step 3: Confirm README and spec docs describe the actual implemented scope**
