-- Apply once to a legacy smart_engineering_roadmap database after taking a backup.
-- Fresh databases created from database/database.sql already include these fields.
-- All added fields are nullable so existing rows remain valid and unchanged.

ALTER TABLE roadmap_items
    ADD COLUMN subject_id INT NULL,
    ADD COLUMN estimated_minutes INT NULL,
    ADD KEY idx_roadmap_items_subject_id (subject_id),
    ADD CONSTRAINT fk_roadmap_items_subject
        FOREIGN KEY (subject_id) REFERENCES branch_semester_subjects (subject_id),
    ADD CONSTRAINT chk_roadmap_items_estimated_minutes
        CHECK (estimated_minutes IS NULL OR estimated_minutes > 0);

ALTER TABLE learning_resources
    ADD COLUMN skill_id INT NULL,
    ADD KEY idx_learning_resources_skill_id (skill_id),
    ADD CONSTRAINT fk_learning_resources_skill
        FOREIGN KEY (skill_id) REFERENCES skills (skill_id);
