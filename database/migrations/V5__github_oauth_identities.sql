CREATE TABLE github_identities (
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
