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
    failure_reason VARCHAR(512) NULL,
    trigger_source VARCHAR(64) NOT NULL,
    next_retry_at DATETIME(6) NULL,
    dead_lettered_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    KEY idx_index_task_document_id (document_id),
    KEY idx_index_task_tenant_kb_status (tenant_id, kb_id, task_status),
    KEY idx_index_task_next_retry_at (next_retry_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE index_task ADD COLUMN failure_reason VARCHAR(512) NULL AFTER retry_count',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'index_task'
      AND column_name = 'failure_reason'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE index_task ADD COLUMN next_retry_at DATETIME(6) NULL AFTER trigger_source',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'index_task'
      AND column_name = 'next_retry_at'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE index_task ADD COLUMN dead_lettered_at DATETIME(6) NULL AFTER next_retry_at',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'index_task'
      AND column_name = 'dead_lettered_at'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE index_task ADD COLUMN updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) AFTER created_at',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'index_task'
      AND column_name = 'updated_at'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE index_task ADD INDEX idx_index_task_next_retry_at (next_retry_at)',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'index_task'
      AND index_name = 'idx_index_task_next_retry_at'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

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

CREATE TABLE IF NOT EXISTS chunk_meta (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    document_id VARCHAR(64) NOT NULL,
    file_name VARCHAR(512) NOT NULL,
    parent_chunk_id VARCHAR(64) NULL,
    chunk_type VARCHAR(32) NOT NULL,
    chunk_order INT NOT NULL,
    section_path VARCHAR(1024) NULL,
    page_start INT NULL,
    page_end INT NULL,
    content_text LONGTEXT NOT NULL,
    content_length INT NOT NULL,
    token_count INT NOT NULL,
    chunk_strategy_version VARCHAR(64) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    KEY idx_chunk_meta_document_order (document_id, chunk_order),
    KEY idx_chunk_meta_tenant_kb_document (tenant_id, kb_id, document_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE chunk_meta ADD COLUMN file_name VARCHAR(512) NOT NULL DEFAULT ''unknown'' AFTER document_id',
        'SELECT 1'
    )
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'chunk_meta'
      AND column_name = 'file_name'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS chunk_vector_index (
    id VARCHAR(64) NOT NULL PRIMARY KEY,
    tenant_id VARCHAR(64) NOT NULL,
    kb_id VARCHAR(64) NOT NULL,
    document_id VARCHAR(64) NOT NULL,
    chunk_id VARCHAR(64) NOT NULL,
    embedding_model VARCHAR(128) NOT NULL,
    embedding_version VARCHAR(64) NOT NULL,
    vector_dimension INT NOT NULL,
    index_version VARCHAR(64) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    KEY idx_chunk_vector_index_chunk_id (chunk_id),
    KEY idx_chunk_vector_index_document_id (document_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE index_task ADD INDEX idx_index_task_type_status_retry_at (task_type, task_status, next_retry_at)',
        'SELECT 1'
    )
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'index_task'
      AND index_name = 'idx_index_task_type_status_retry_at'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
