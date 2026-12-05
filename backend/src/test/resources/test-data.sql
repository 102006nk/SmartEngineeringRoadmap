INSERT INTO branches (branch_id, branch_name) VALUES (1, 'Computer Engineering');
INSERT INTO semesters (semester_id, semester_number) VALUES (5, 5);
INSERT INTO branch_semester_subjects
    (subject_id, branch_id, semester_id, subject_code, subject_name, credits, description)
VALUES (1, 1, 5, 'CS501', 'Data Structures', 4.0, 'Algorithms and data structures.');

INSERT INTO users (user_id, name, email, password_hash, role)
VALUES (42, 'Test Student', 'student42@example.test', '$2a$12$test-hash', 'STUDENT');
INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours)
VALUES (42, 1, 5, 2.50);

INSERT INTO roadmaps
    (roadmap_id, user_id, roadmap_title, status)
VALUES (7, 42, 'Student 42 Test Roadmap', 'ACTIVE');
INSERT INTO roadmap_items
    (item_id, roadmap_id, skill_id, item_title, item_description, sequence_order, status)
VALUES (1, 7, 1, 'Review graph algorithms',
        'Practice graph traversal and shortest paths.', 1, 'PENDING');

INSERT INTO learning_resources
    (resource_id, subject_id, resource_title, resource_type, resource_url,
     description, difficulty, is_verified)
VALUES (1, 1, 'Algorithms course', 'COURSE', 'https://example.test/course',
        'Algorithm study resource.', 'INTERMEDIATE', TRUE);
