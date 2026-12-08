SET @password_hash_column_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND column_name = 'password_hash'
);
SET @password_hash_migration = IF(
    @password_hash_column_exists = 0,
    'ALTER TABLE users ADD COLUMN password_hash VARCHAR(255) NULL',
    'ALTER TABLE users MODIFY COLUMN password_hash VARCHAR(255) NULL'
);
PREPARE password_hash_statement FROM @password_hash_migration;
EXECUTE password_hash_statement;
DEALLOCATE PREPARE password_hash_statement;

CREATE TABLE IF NOT EXISTS google_identities (
    google_sub VARCHAR(255) NOT NULL,
    user_id INT NOT NULL,
    avatar_url VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (google_sub),
    UNIQUE KEY uq_google_identities_user (user_id),
    CONSTRAINT fk_google_identity_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS github_identities (
    github_user_id VARCHAR(128) NOT NULL,
    user_id INT NOT NULL,
    github_login VARCHAR(255) NOT NULL,
    email VARCHAR(150) NOT NULL,
    avatar_url VARCHAR(1000) NULL,
    encrypted_access_token TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (github_user_id),
    UNIQUE KEY uq_github_identities_user (user_id),
    CONSTRAINT fk_github_identity_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS gmail_connections (
    user_id INT NOT NULL,
    google_sub VARCHAR(255) NOT NULL,
    email VARCHAR(150) NOT NULL,
    encrypted_access_token TEXT NOT NULL,
    encrypted_refresh_token TEXT NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_gmail_connections_google_sub (google_sub),
    CONSTRAINT fk_gmail_connection_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS auth_sessions (
    token_hash CHAR(64) NOT NULL,
    user_id INT NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    PRIMARY KEY (token_hash),
    CONSTRAINT fk_auth_sessions_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_auth_sessions_expiration (expires_at)
) ENGINE=InnoDB;

SET @google_avatar_column_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'google_identities'
      AND column_name = 'avatar_url'
);
SET @google_avatar_migration = IF(
    @google_avatar_column_exists = 0,
    'ALTER TABLE google_identities ADD COLUMN avatar_url VARCHAR(1000) NULL',
    'SELECT 1'
);
PREPARE google_avatar_statement FROM @google_avatar_migration;
EXECUTE google_avatar_statement;
DEALLOCATE PREPARE google_avatar_statement;
