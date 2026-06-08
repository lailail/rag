CREATE TABLE IF NOT EXISTS upload_session (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    bucket VARCHAR(128) NOT NULL,
    file_name VARCHAR(512) NOT NULL,
    content_type VARCHAR(255) NULL,
    file_size BIGINT NOT NULL,
    part_size BIGINT NOT NULL,
    part_count INT NOT NULL,
    final_object_key VARCHAR(1024) NOT NULL,
    temp_object_prefix VARCHAR(1024) NOT NULL,
    status VARCHAR(32) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    KEY idx_upload_session_tenant_kb_status (tenant_id, kb_id, status),
    KEY idx_upload_session_expires_at (expires_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS document (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    file_name VARCHAR(512) NOT NULL,
    mime_type VARCHAR(255) NULL,
    minio_bucket VARCHAR(128) NOT NULL,
    minio_object_key VARCHAR(1024) NOT NULL,
    file_size BIGINT NOT NULL,
    doc_status VARCHAR(32) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    KEY idx_document_tenant_kb_status (tenant_id, kb_id, doc_status),
    KEY idx_document_tenant_kb_created_at (tenant_id, kb_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS index_task (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    document_id VARCHAR(64) NOT NULL,
    task_type VARCHAR(32) NOT NULL,
    task_status VARCHAR(32) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    trigger_source VARCHAR(64) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    KEY idx_index_task_document_id (document_id),
    KEY idx_index_task_tenant_kb_status (tenant_id, kb_id, task_status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS document_parse_result (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    document_id VARCHAR(64) NOT NULL,
    tenant_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    parser_name VARCHAR(128) NOT NULL,
    content_text LONGTEXT NULL,
    content_length INT NOT NULL,
    metadata_json LONGTEXT NULL,
    ocr_applied TINYINT(1) NOT NULL DEFAULT 0,
    parse_status VARCHAR(32) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    KEY idx_parse_result_document_id (document_id),
    KEY idx_parse_result_tenant_kb_created_at (tenant_id, kb_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
