-- Apply after V2 to existing databases; existing study tasks remain unlinked.
-- New scheduled tasks can then update the matching roadmap item reliably.

ALTER TABLE study_tasks
    ADD COLUMN roadmap_item_id INT NULL,
    ADD KEY idx_study_tasks_roadmap_item_id (roadmap_item_id),
    ADD CONSTRAINT fk_study_tasks_roadmap_item
        FOREIGN KEY (roadmap_item_id) REFERENCES roadmap_items (item_id);
