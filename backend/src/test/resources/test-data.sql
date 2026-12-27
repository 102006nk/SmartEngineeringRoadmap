INSERT INTO branches (branch_id, branch_name, branch_code)
VALUES (1, 'Computer Engineering', 'CSE');
INSERT INTO branches (branch_id, branch_name, branch_code)
VALUES (2, 'Branch Without Subjects', 'NO-SUBJECTS');
INSERT INTO semesters (semester_id, semester_number) VALUES (5, 5);
INSERT INTO semesters (semester_id, semester_number) VALUES (6, 6);
INSERT INTO branch_semester_subjects
    (subject_id, branch_id, semester_id, subject_code, subject_name, credits, description)
VALUES (1, 1, 5, 'CS501', 'Data Structures', 4.0, 'Algorithms and data structures.'),
       (2, 1, 5, 'CS502', 'Programming Fundamentals', 3.0, 'Programming and software development.'),
       (3, 1, 5, 'CS503', 'Database Systems', 3.0, 'Relational database and SQL queries.'),
       (4, 2, 6, 'ALT601', 'Systems Design', 5.0, 'Design and analysis of engineering systems.');

INSERT INTO careers (career_id, career_name, description)
VALUES (1, 'Software Engineer', 'Build and maintain software systems.'),
       (2, 'Software Developer', 'Build and maintain software applications.'),
       (3, 'VLSI Design Engineer', 'Design integrated circuits.'),
       (4, 'Penetration Tester', 'Assess application and network security.');
INSERT INTO skills (skill_id, skill_name, skill_category, description)
VALUES (1, 'Java', 'Programming', 'Java programming.'),
       (2, 'SQL', 'Database', 'Relational database queries.'),
       (10, 'Data Structures and Algorithms', 'Computer Science', 'Core algorithms.'),
       (13, 'Computer Networks', 'Computer Science', 'Network fundamentals.'),
       (22, 'Embedded C', 'Embedded Systems', 'Embedded programming.');
INSERT INTO skills (skill_id, skill_name, skill_category, description)
VALUES (3, 'Python', 'Programming', 'Python programming.'),
       (4, 'C++', 'Programming', 'C++ programming.'),
       (15, 'Git', 'Tools', 'Version control.'),
       (17, 'Linux', 'Tools', 'Linux operating system.'),
       (23, 'MATLAB', 'Engineering Software', 'Numerical computing.'),
       (24, 'PCB Design', 'Electronics', 'Printed circuit board design.'),
       (30, 'Problem Solving', 'Professional', 'Structured problem solving.');
INSERT INTO career_skills (career_id, skill_id) VALUES
    (1, 10), (1, 1), (1, 3), (1, 2), (1, 15), (1, 30),
    (2, 10), (2, 1), (2, 3), (2, 2), (2, 15), (2, 30),
    (3, 22), (3, 4), (3, 24), (3, 23),
    (4, 13), (4, 17), (4, 3), (4, 15), (4, 30);

INSERT INTO users (user_id, name, email, password_hash, role)
VALUES (42, 'Test Student', 'student42@example.test', '$2a$12$test-hash', 'STUDENT');
INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours)
VALUES (42, 1, 5, 2.50);

INSERT INTO roadmaps
    (roadmap_id, user_id, roadmap_title, status)
VALUES (7, 42, 'Student 42 Test Roadmap', 'ACTIVE');
INSERT INTO roadmap_items
    (item_id, roadmap_id, skill_id, item_title, item_description, sequence_order, status,
     subject_id, estimated_minutes)
VALUES (1, 7, 1, 'Review graph algorithms',
        'Practice graph traversal and shortest paths.', 1, 'PENDING', NULL, NULL);

INSERT INTO learning_resources
    (resource_id, subject_id, skill_id, resource_title, resource_type, resource_url,
     description, difficulty, is_verified)
VALUES (1, 1, 10, 'Algorithms course', 'COURSE', 'https://example.test/course',
        'Algorithm study resource.', 'INTERMEDIATE', TRUE);
