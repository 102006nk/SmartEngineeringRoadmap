INSERT INTO engineering_branches (branch_id, branch_code, branch_name)
SELECT 1, 'CSE', 'Computer Engineering'
WHERE NOT EXISTS (SELECT 1 FROM engineering_branches WHERE branch_id = 1);

INSERT INTO branch_semester_subjects
    (branch_id, semester_id, subject_code, subject_name, credits, description)
SELECT 1, 5, 'CS501', 'Data Structures and Algorithms', 4.0,
       'Algorithm design and data structure fundamentals.'
WHERE NOT EXISTS (
    SELECT 1 FROM branch_semester_subjects
    WHERE branch_id = 1 AND semester_id = 5 AND subject_code = 'CS501'
);

INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours)
SELECT 42, 1, 5, 2.50
WHERE NOT EXISTS (SELECT 1 FROM student_profiles WHERE user_id = 42);

INSERT INTO roadmaps (roadmap_id, user_id, roadmap_name, is_active)
SELECT 7, 42, 'Student 42 Test Roadmap', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM roadmaps
    WHERE roadmap_id = 7 AND user_id = 42
);

INSERT INTO roadmap_items
    (roadmap_id, subject_id, item_title, description, estimated_minutes, priority, item_status)
SELECT r.roadmap_id, s.subject_id, 'Review graph algorithms',
       'Practice graph traversal and shortest paths.', 45, 'HIGH', 'PENDING'
FROM roadmaps r
JOIN branch_semester_subjects s
  ON s.branch_id = 1 AND s.semester_id = 5 AND s.subject_code = 'CS501'
WHERE r.roadmap_id = 7
  AND r.user_id = 42
  AND NOT EXISTS (
      SELECT 1 FROM roadmap_items i
      WHERE i.roadmap_id = 7
        AND i.item_title = 'Review graph algorithms'
  );
