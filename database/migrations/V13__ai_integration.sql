-- V13: Google Gemini AI integration tables (additive only).
-- Does not alter, drop, or overwrite any existing tables or records.
-- Back up the database before applying manually to an existing MySQL 8.4 database.

CREATE TABLE IF NOT EXISTS ai_generated_content (
    cache_id BIGINT NOT NULL AUTO_INCREMENT,
    user_scope_id INT NOT NULL DEFAULT 0,
    feature_type VARCHAR(40) NOT NULL,
    cache_key CHAR(64) NOT NULL,
    subject_id INT NULL,
    skill_id INT NULL,
    career_id INT NULL,
    source_mode VARCHAR(30) NOT NULL,
    model_name VARCHAR(60) NULL,
    response_json LONGTEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    PRIMARY KEY (cache_id),
    UNIQUE KEY uq_ai_generated_content_scope (feature_type, cache_key, user_scope_id),
    KEY idx_ai_generated_content_expires (expires_at),
    KEY idx_ai_generated_content_subject (subject_id),
    KEY idx_ai_generated_content_skill (skill_id),
    KEY idx_ai_generated_content_career (career_id),
    CONSTRAINT fk_ai_content_subject
        FOREIGN KEY (subject_id) REFERENCES branch_semester_subjects (subject_id)
        ON DELETE SET NULL,
    CONSTRAINT fk_ai_content_skill
        FOREIGN KEY (skill_id) REFERENCES skills (skill_id)
        ON DELETE SET NULL,
    CONSTRAINT fk_ai_content_career
        FOREIGN KEY (career_id) REFERENCES careers (career_id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS ai_quiz_attempts (
    attempt_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    subject_id INT NULL,
    skill_id INT NULL,
    topic VARCHAR(200) NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    question_count INT NOT NULL,
    questions_json LONGTEXT NOT NULL,
    answers_json LONGTEXT NULL,
    score INT NULL,
    max_score INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED',
    model_name VARCHAR(60) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMP NULL,
    PRIMARY KEY (attempt_id),
    KEY idx_ai_quiz_attempts_user_created (user_id, created_at),
    CONSTRAINT fk_ai_quiz_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_ai_quiz_subject
        FOREIGN KEY (subject_id) REFERENCES branch_semester_subjects (subject_id)
        ON DELETE SET NULL,
    CONSTRAINT fk_ai_quiz_skill
        FOREIGN KEY (skill_id) REFERENCES skills (skill_id)
        ON DELETE SET NULL,
    CONSTRAINT chk_ai_quiz_status
        CHECK (status IN ('GENERATED', 'SUBMITTED')),
    CONSTRAINT chk_ai_quiz_difficulty
        CHECK (difficulty IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    CONSTRAINT chk_ai_quiz_count
        CHECK (question_count > 0 AND max_score > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS ai_conversations (
    conversation_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    subject_id INT NULL,
    career_id INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (conversation_id),
    KEY idx_ai_conversations_user_updated (user_id, updated_at),
    CONSTRAINT fk_ai_conv_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_ai_conv_subject
        FOREIGN KEY (subject_id) REFERENCES branch_semester_subjects (subject_id)
        ON DELETE SET NULL,
    CONSTRAINT fk_ai_conv_career
        FOREIGN KEY (career_id) REFERENCES careers (career_id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS ai_messages (
    message_id BIGINT NOT NULL AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    content LONGTEXT NOT NULL,
    source_mode VARCHAR(30) NULL,
    model_name VARCHAR(60) NULL,
    prompt_tokens INT NULL,
    output_tokens INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (message_id),
    KEY idx_ai_messages_conv_created (conversation_id, created_at),
    CONSTRAINT fk_ai_msg_conversation
        FOREIGN KEY (conversation_id) REFERENCES ai_conversations (conversation_id)
        ON DELETE CASCADE,
    CONSTRAINT chk_ai_msg_role
        CHECK (role IN ('USER', 'ASSISTANT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS ai_usage_logs (
    log_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    feature_type VARCHAR(40) NOT NULL,
    source_mode VARCHAR(30) NOT NULL,
    model_name VARCHAR(60) NULL,
    prompt_tokens INT NULL,
    output_tokens INT NULL,
    latency_ms BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (log_id),
    KEY idx_ai_usage_user_created (user_id, created_at),
    KEY idx_ai_usage_status_created (status, created_at),
    CONSTRAINT fk_ai_usage_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE CASCADE,
    CONSTRAINT chk_ai_usage_status
        CHECK (status IN ('SUCCESS', 'CACHE_HIT', 'DB_ONLY', 'RATE_LIMITED', 'ERROR'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
