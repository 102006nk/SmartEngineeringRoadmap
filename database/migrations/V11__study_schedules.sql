-- This one-time migration deliberately fails if study_schedules already exists.
-- Inspect an existing table before deciding whether the migration is needed;
-- this migration does not repair or validate a pre-existing schema.
CREATE TABLE study_schedules (
    schedule_id INT NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    study_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (schedule_id),
    CONSTRAINT fk_study_schedules_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON DELETE CASCADE,
    CONSTRAINT chk_study_schedules_time
        CHECK (end_time > start_time),
    CONSTRAINT chk_study_schedules_status
        CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED')),
    INDEX idx_study_schedules_user_date (user_id, study_date, start_time)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
