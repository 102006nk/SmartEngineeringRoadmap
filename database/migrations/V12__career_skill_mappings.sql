-- Keep this table compatible with existing career_skills seed and backup schemas.
-- CREATE IF NOT EXISTS preserves any existing mapping rows; it does not repair
-- a table with a different definition. Inspect an existing table before use.
CREATE TABLE IF NOT EXISTS career_skills (
    career_id INT NOT NULL,
    skill_id INT NOT NULL,
    importance VARCHAR(30) NOT NULL DEFAULT 'IMPORTANT',
    recommended_level VARCHAR(30) NOT NULL DEFAULT 'INTERMEDIATE',
    PRIMARY KEY (career_id, skill_id),
    KEY skill_id (skill_id),
    CONSTRAINT fk_career_skills_career
        FOREIGN KEY (career_id) REFERENCES careers(career_id),
    CONSTRAINT fk_career_skills_skill
        FOREIGN KEY (skill_id) REFERENCES skills(skill_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- Preserve the existing curated CareerService mappings where no database
-- mapping exists yet. Existing associations are never replaced.
INSERT IGNORE INTO career_skills (career_id, skill_id)
SELECT c.career_id, s.skill_id
FROM careers c
JOIN (
    SELECT 'java developer' AS career_match,
           'Java|Data Structures and Algorithms|SQL|Git' AS skill_names
    UNION ALL SELECT 'software developer',
           'Data Structures and Algorithms|Java|Python|SQL|Git|Problem Solving'
    UNION ALL SELECT 'data analyst',
           'Python|SQL|DBMS|Excel|Data Visualization|Problem Solving'
    UNION ALL SELECT 'web developer',
           'HTML|CSS|JavaScript|React|Git'
    UNION ALL SELECT 'full stack developer',
           'HTML|CSS|JavaScript|React|Spring Boot|SQL|Git'
    UNION ALL SELECT 'full stack engineer',
           'HTML|CSS|JavaScript|React|Spring Boot|SQL|Git'
    UNION ALL SELECT 'frontend developer',
           'HTML|CSS|JavaScript|React|Git'
    UNION ALL SELECT 'backend developer',
           'Java|Python|Spring Boot|SQL|Git'
    UNION ALL SELECT 'software engineer',
           'Data Structures and Algorithms|Java|Python|SQL|Git|Problem Solving'
    UNION ALL SELECT 'data scientist',
           'Python|Machine Learning|SQL|Data Visualization|Excel'
    UNION ALL SELECT 'machine learning engineer',
           'Python|Machine Learning|Deep Learning|Data Structures and Algorithms|Problem Solving'
    UNION ALL SELECT 'devops engineer',
           'Linux|Git|GitHub|Operating Systems|Computer Networks|Problem Solving'
    UNION ALL SELECT 'cloud engineer',
           'Linux|Computer Networks|Operating Systems|Git|GitHub|Problem Solving'
    UNION ALL SELECT 'mobile app developer',
           'Java|JavaScript|React|Git'
    UNION ALL SELECT 'qa engineer',
           'Java|Python|SQL|Git|Problem Solving'
    UNION ALL SELECT 'cybersecurity engineer',
           'Computer Networks|Linux|Python|Git|Operating Systems'
    UNION ALL SELECT 'mechanical design engineer',
           'SolidWorks|AutoCAD|MATLAB|Problem Solving|Project Management'
    UNION ALL SELECT 'electronics design engineer',
           'Embedded C|C++|MATLAB|PCB Design'
    UNION ALL SELECT 'cad engineer',
           'AutoCAD|SolidWorks|MATLAB'
    UNION ALL SELECT 'civil design engineer',
           'AutoCAD|Structural Analysis|Project Management|Problem Solving'
    UNION ALL SELECT 'electrical design engineer',
           'Embedded C|MATLAB|PLC|Problem Solving'
    UNION ALL SELECT 'robotics engineer',
           'Embedded C|C++|MATLAB|PLC|Problem Solving'
    UNION ALL SELECT 'vlsi design engineer',
           'Embedded C|C++|PCB Design|MATLAB'
) legacy ON LOWER(REPLACE(c.career_name, '-', ' '))
    LIKE CONCAT('%', legacy.career_match, '%')
JOIN skills s
    ON LOCATE(
        CONCAT('|', s.skill_name, '|'),
        CONCAT('|', legacy.skill_names, '|')
    ) > 0
WHERE NOT EXISTS (
    SELECT 1 FROM career_skills existing
    WHERE existing.career_id = c.career_id
);
