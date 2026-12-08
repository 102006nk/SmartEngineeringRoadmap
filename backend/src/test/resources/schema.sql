DROP TABLE IF EXISTS study_schedules;
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS auth_sessions;
DROP TABLE IF EXISTS github_identities;
DROP TABLE IF EXISTS gmail_connections;
DROP TABLE IF EXISTS google_identities;
DROP TABLE IF EXISTS study_tasks;
DROP TABLE IF EXISTS student_resource_progress;
DROP TABLE IF EXISTS student_skills;
DROP TABLE IF EXISTS learning_resources;
DROP TABLE IF EXISTS roadmap_items;
DROP TABLE IF EXISTS roadmaps;
DROP TABLE IF EXISTS student_profiles;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS skills;
DROP TABLE IF EXISTS careers;
DROP TABLE IF EXISTS branch_semester_subjects;
DROP TABLE IF EXISTS semesters;
DROP TABLE IF EXISTS branches;

CREATE TABLE branches (
    branch_id INTEGER PRIMARY KEY,
    branch_name VARCHAR(120) NOT NULL
);

CREATE TABLE semesters (
    semester_id INTEGER PRIMARY KEY,
    semester_number INTEGER NOT NULL
);

CREATE TABLE branch_semester_subjects (
    subject_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    branch_id INTEGER NOT NULL,
    semester_id INTEGER NOT NULL,
    subject_code VARCHAR(30) NOT NULL,
    subject_name VARCHAR(150) NOT NULL,
    credits DECIMAL(3, 1),
    description VARCHAR(1000),
    CONSTRAINT fk_subject_branch FOREIGN KEY (branch_id) REFERENCES branches(branch_id),
    CONSTRAINT fk_subject_semester FOREIGN KEY (semester_id) REFERENCES semesters(semester_id)
);

CREATE TABLE users (
    user_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255),
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT'
);

CREATE TABLE google_identities (
    google_sub VARCHAR(255) NOT NULL PRIMARY KEY,
    user_id INTEGER NOT NULL UNIQUE,
    avatar_url VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_google_identity_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE github_identities (
    github_user_id VARCHAR(128) NOT NULL PRIMARY KEY,
    user_id INTEGER NOT NULL UNIQUE,
    github_login VARCHAR(255) NOT NULL,
    email VARCHAR(150) NOT NULL,
    avatar_url VARCHAR(1000),
    encrypted_access_token CLOB,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_github_identity_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE gmail_connections (
    user_id INTEGER NOT NULL PRIMARY KEY,
    google_sub VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL,
    encrypted_access_token CLOB NOT NULL,
    encrypted_refresh_token CLOB NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_gmail_connection_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE careers (
    career_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    career_name VARCHAR(100) NOT NULL,
    description CLOB
);

CREATE TABLE skills (
    skill_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    skill_name VARCHAR(100) NOT NULL UNIQUE,
    skill_category VARCHAR(100),
    description CLOB
);

CREATE TABLE student_profiles (
    profile_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL UNIQUE,
    branch_id INTEGER NOT NULL,
    semester_id INTEGER NOT NULL,
    interests VARCHAR(2000),
    existing_skills VARCHAR(2000),
    career_goal VARCHAR(100),
    daily_study_hours DECIMAL(4, 2),
    CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_profile_branch FOREIGN KEY (branch_id) REFERENCES branches(branch_id),
    CONSTRAINT fk_profile_semester FOREIGN KEY (semester_id) REFERENCES semesters(semester_id)
);

CREATE TABLE roadmaps (
    roadmap_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    roadmap_title VARCHAR(150) NOT NULL,
    career_path VARCHAR(150),
    description VARCHAR(2000),
    start_date DATE,
    target_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_roadmap_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE roadmap_items (
    item_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    roadmap_id INTEGER NOT NULL,
    skill_id INTEGER,
    item_title VARCHAR(150) NOT NULL,
    item_description VARCHAR(2000),
    sequence_order INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    target_date DATE,
    subject_id INTEGER,
    estimated_minutes INTEGER,
    CONSTRAINT fk_item_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(roadmap_id),
    CONSTRAINT fk_item_subject FOREIGN KEY (subject_id)
        REFERENCES branch_semester_subjects(subject_id),
    CONSTRAINT chk_item_estimated_minutes
        CHECK (estimated_minutes IS NULL OR estimated_minutes > 0)
);

CREATE TABLE learning_resources (
    resource_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    subject_id INTEGER,
    skill_id INTEGER,
    resource_title VARCHAR(200) NOT NULL,
    resource_type VARCHAR(30) NOT NULL,
    resource_url VARCHAR(500),
    description VARCHAR(2000),
    difficulty VARCHAR(30),
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_resource_subject FOREIGN KEY (subject_id)
        REFERENCES branch_semester_subjects(subject_id),
    CONSTRAINT fk_resource_skill FOREIGN KEY (skill_id) REFERENCES skills(skill_id)
);

CREATE TABLE student_skills (
    student_skill_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    skill_id INTEGER NOT NULL,
    proficiency VARCHAR(20) NOT NULL DEFAULT 'BEGINNER',
    learning_status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    CONSTRAINT uq_student_skill UNIQUE (user_id, skill_id),
    CONSTRAINT fk_student_skill_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_student_skill_skill FOREIGN KEY (skill_id) REFERENCES skills(skill_id)
);

CREATE TABLE student_resource_progress (
    progress_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    resource_id INTEGER NOT NULL,
    is_bookmarked BOOLEAN NOT NULL DEFAULT FALSE,
    completion_status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    last_accessed TIMESTAMP,
    CONSTRAINT uq_student_resource UNIQUE (user_id, resource_id),
    CONSTRAINT fk_progress_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_progress_resource FOREIGN KEY (resource_id)
        REFERENCES learning_resources(resource_id)
);

CREATE TABLE study_tasks (
    task_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    roadmap_id INTEGER NOT NULL,
    roadmap_item_id INTEGER,
    subject_id INTEGER,
    task_title VARCHAR(150) NOT NULL,
    description VARCHAR(2000),
    scheduled_date DATE NOT NULL,
    start_time TIME,
    end_time TIME,
    estimated_minutes INTEGER,
    priority VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_task_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_task_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(roadmap_id),
    CONSTRAINT fk_task_roadmap_item FOREIGN KEY (roadmap_item_id) REFERENCES roadmap_items(item_id),
    CONSTRAINT fk_task_subject FOREIGN KEY (subject_id)
        REFERENCES branch_semester_subjects(subject_id)
);

CREATE TABLE auth_sessions (
    token_hash CHAR(64) NOT NULL PRIMARY KEY,
    user_id INTEGER NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_auth_sessions_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX idx_auth_sessions_expiration ON auth_sessions(expires_at);

CREATE TABLE password_reset_tokens (
    reset_token_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    code_hash VARCHAR(100) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP,
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_password_reset_tokens_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE INDEX idx_password_reset_user_created
    ON password_reset_tokens(user_id, created_at);
CREATE INDEX idx_password_reset_expiration
    ON password_reset_tokens(expires_at);

CREATE TABLE study_schedules (
    schedule_id INTEGER AUTO_INCREMENT PRIMARY KEY,
    user_id INTEGER NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000),
    study_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_study_schedules_user FOREIGN KEY (user_id)
        REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT chk_study_schedules_time CHECK (end_time > start_time),
    CONSTRAINT chk_study_schedules_status
        CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED'))
);

CREATE INDEX idx_study_schedules_user_date
    ON study_schedules(user_id, study_date, start_time);
