ALTER TABLE study_tasks
    ADD COLUMN completed_at TIMESTAMP NULL,
    ADD INDEX idx_study_tasks_completed_at (completed_at);

ALTER TABLE student_resource_progress
    ADD COLUMN completed_at TIMESTAMP NULL,
    ADD INDEX idx_student_resource_completed_at (completed_at);

ALTER TABLE study_schedules
    ADD COLUMN completed_at TIMESTAMP NULL,
    ADD INDEX idx_study_schedules_completed_at (completed_at);
