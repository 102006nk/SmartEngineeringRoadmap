CREATE TABLE IF NOT EXISTS engineering_branches (
    branch_id INTEGER PRIMARY KEY,
    branch_code VARCHAR(20) NOT NULL UNIQUE,
    branch_name VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS branch_semester_subjects (
    subject_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    branch_id INTEGER NOT NULL,
    semester_id INTEGER NOT NULL,
    subject_code VARCHAR(30) NOT NULL,
    subject_name VARCHAR(150) NOT NULL,
    credits DECIMAL(4, 1),
    description VARCHAR(1000),
    CONSTRAINT uq_subject_branch_semester_code UNIQUE (branch_id, semester_id, subject_code)
);

CREATE TABLE IF NOT EXISTS student_profiles (
    user_id INTEGER PRIMARY KEY,
    branch_id INTEGER,
    semester_id INTEGER,
    daily_study_hours DECIMAL(4, 2),
    CONSTRAINT fk_profile_branch FOREIGN KEY (branch_id) REFERENCES engineering_branches(branch_id)
);

CREATE TABLE IF NOT EXISTS learning_resources (
    resource_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    subject_id INTEGER,
    skill_id INTEGER,
    resource_title VARCHAR(200) NOT NULL,
    resource_type VARCHAR(30) NOT NULL,
    resource_url VARCHAR(1000),
    description VARCHAR(2000),
    difficulty VARCHAR(30),
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_resource_subject FOREIGN KEY (subject_id) REFERENCES branch_semester_subjects(subject_id)
);

CREATE TABLE IF NOT EXISTS roadmaps (
    roadmap_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    roadmap_name VARCHAR(150) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS roadmap_items (
    roadmap_item_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    roadmap_id INTEGER NOT NULL,
    subject_id INTEGER,
    item_title VARCHAR(150) NOT NULL,
    description VARCHAR(2000),
    estimated_minutes INTEGER NOT NULL,
    priority VARCHAR(20),
    item_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_roadmap_item_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(roadmap_id),
    CONSTRAINT fk_roadmap_item_subject FOREIGN KEY (subject_id) REFERENCES branch_semester_subjects(subject_id)
);

CREATE TABLE IF NOT EXISTS student_resource_progress (
    progress_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    resource_id INTEGER NOT NULL,
    is_bookmarked BOOLEAN NOT NULL DEFAULT FALSE,
    completion_status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    last_accessed TIMESTAMP,
    CONSTRAINT uq_student_resource UNIQUE (user_id, resource_id),
    CONSTRAINT fk_progress_resource FOREIGN KEY (resource_id) REFERENCES learning_resources(resource_id)
);

CREATE TABLE IF NOT EXISTS study_tasks (
    task_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    roadmap_id INTEGER NOT NULL,
    subject_id INTEGER,
    task_title VARCHAR(150) NOT NULL,
    description VARCHAR(2000),
    scheduled_date DATE NOT NULL,
    start_time TIME,
    end_time TIME,
    estimated_minutes INTEGER,
    priority VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_task_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(roadmap_id),
    CONSTRAINT fk_task_subject FOREIGN KEY (subject_id) REFERENCES branch_semester_subjects(subject_id)
);
