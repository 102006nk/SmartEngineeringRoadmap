INSERT INTO engineering_branches (branch_id, branch_code, branch_name)
SELECT 1, 'CSE', 'Computer Engineering'
WHERE NOT EXISTS (SELECT 1 FROM engineering_branches WHERE branch_id = 1);
INSERT INTO engineering_branches (branch_id, branch_code, branch_name)
SELECT 2, 'ECE', 'Electronics and Communication Engineering'
WHERE NOT EXISTS (SELECT 1 FROM engineering_branches WHERE branch_id = 2);
INSERT INTO engineering_branches (branch_id, branch_code, branch_name)
SELECT 3, 'ME', 'Mechanical Engineering'
WHERE NOT EXISTS (SELECT 1 FROM engineering_branches WHERE branch_id = 3);
INSERT INTO engineering_branches (branch_id, branch_code, branch_name)
SELECT 4, 'CE', 'Civil Engineering'
WHERE NOT EXISTS (SELECT 1 FROM engineering_branches WHERE branch_id = 4);

INSERT INTO branch_semester_subjects (branch_id, semester_id, subject_code, subject_name, credits, description)
SELECT 1, 5, 'CS501', 'Data Structures and Algorithms', 4.0, 'Algorithm design and data structure fundamentals.'
WHERE NOT EXISTS (SELECT 1 FROM branch_semester_subjects WHERE branch_id = 1 AND semester_id = 5 AND subject_code = 'CS501');
INSERT INTO branch_semester_subjects (branch_id, semester_id, subject_code, subject_name, credits, description)
SELECT 1, 5, 'CS502', 'Database Systems', 3.0, 'Relational data modeling, SQL, and database fundamentals.'
WHERE NOT EXISTS (SELECT 1 FROM branch_semester_subjects WHERE branch_id = 1 AND semester_id = 5 AND subject_code = 'CS502');
INSERT INTO branch_semester_subjects (branch_id, semester_id, subject_code, subject_name, credits, description)
SELECT 2, 5, 'EC501', 'Digital Signal Processing', 4.0, 'Discrete-time signal processing and digital filters.'
WHERE NOT EXISTS (SELECT 1 FROM branch_semester_subjects WHERE branch_id = 2 AND semester_id = 5 AND subject_code = 'EC501');
INSERT INTO branch_semester_subjects (branch_id, semester_id, subject_code, subject_name, credits, description)
SELECT 3, 5, 'ME501', 'Thermodynamics', 4.0, 'Thermodynamic principles and engineering applications.'
WHERE NOT EXISTS (SELECT 1 FROM branch_semester_subjects WHERE branch_id = 3 AND semester_id = 5 AND subject_code = 'ME501');
INSERT INTO branch_semester_subjects (branch_id, semester_id, subject_code, subject_name, credits, description)
SELECT 4, 5, 'CV501', 'Structural Analysis', 4.0, 'Analysis of determinate and indeterminate structures.'
WHERE NOT EXISTS (SELECT 1 FROM branch_semester_subjects WHERE branch_id = 4 AND semester_id = 5 AND subject_code = 'CV501');

INSERT INTO learning_resources
    (subject_id, resource_title, resource_type, resource_url, description, difficulty, is_verified)
SELECT subject_id, 'Algorithms, Part I', 'COURSE', 'https://www.coursera.org/learn/algorithms-part1',
       'Course covering core algorithms and data structures.', 'INTERMEDIATE', TRUE
FROM branch_semester_subjects
WHERE branch_id = 1 AND semester_id = 5 AND subject_code = 'CS501'
  AND NOT EXISTS (SELECT 1 FROM learning_resources WHERE resource_title = 'Algorithms, Part I');
INSERT INTO learning_resources
    (subject_id, resource_title, resource_type, resource_url, description, difficulty, is_verified)
SELECT subject_id, 'Java Documentation', 'DOCUMENTATION', 'https://dev.java/learn/',
       'Official guides and API documentation for the Java platform.', 'BEGINNER', TRUE
FROM branch_semester_subjects
WHERE branch_id = 1 AND semester_id = 5 AND subject_code = 'CS501'
  AND NOT EXISTS (SELECT 1 FROM learning_resources WHERE resource_title = 'Java Documentation');
INSERT INTO learning_resources
    (subject_id, resource_title, resource_type, resource_url, description, difficulty, is_verified)
SELECT subject_id, 'SQLBolt: Learn SQL', 'PRACTICE', 'https://sqlbolt.com/',
       'Interactive lessons and exercises for SQL fundamentals.', 'BEGINNER', TRUE
FROM branch_semester_subjects
WHERE branch_id = 1 AND semester_id = 5 AND subject_code = 'CS502'
  AND NOT EXISTS (SELECT 1 FROM learning_resources WHERE resource_title = 'SQLBolt: Learn SQL');
