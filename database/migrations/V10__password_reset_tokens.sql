CREATE TABLE IF NOT EXISTS password_reset_tokens (
    reset_token_id BIGINT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    code_hash VARCHAR(100) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    used_at DATETIME(6) NULL,
    attempts INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (reset_token_id),
    CONSTRAINT fk_password_reset_tokens_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_password_reset_user_created (user_id, created_at),
    INDEX idx_password_reset_expiration (expires_at)
) ENGINE=InnoDB;
