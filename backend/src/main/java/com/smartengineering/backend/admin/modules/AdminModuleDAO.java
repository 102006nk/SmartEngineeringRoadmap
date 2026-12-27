package com.smartengineering.backend.admin.modules;

import com.smartengineering.backend.admin.modules.AdminModuleModels.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.PreparedStatement;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class AdminModuleDAO {
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public AdminModuleDAO(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    public List<AdminUser> findUsers() {
        return jdbcTemplate.query("""
                SELECT user_id, name, email, role, created_at
                FROM users ORDER BY created_at DESC, user_id DESC
                """, (rs, row) -> new AdminUser(
                rs.getLong("user_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("role"),
                rs.getTimestamp("created_at") == null ? null :
                        rs.getTimestamp("created_at").toLocalDateTime()
        ));
    }

    @Transactional
    public boolean updateUserRole(long userId, String role) {
        if (!role.matches("STUDENT|ADMIN")) return false;
        String currentRole = jdbcTemplate.query("""
                SELECT role FROM users WHERE user_id = ? FOR UPDATE
                """, rs -> rs.next() ? rs.getString("role") : null, userId);
        if (currentRole == null) return false;
        if ("ADMIN".equals(currentRole) && "STUDENT".equals(role)) {
            if (lockedAdminIds().size() <= 1) return false;
        }
        return jdbcTemplate.update(
                "UPDATE users SET role = ? WHERE user_id = ?", role, userId
        ) == 1;
    }

    public long createUser(CreateUserRequest request) {
        if (request == null
                || request.name() == null || request.name().isBlank()
                || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().length() < 8
                || request.role() == null
                || !request.role().matches("STUDENT|ADMIN")) {
            throw new IllegalArgumentException("Invalid user request.");
        }
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        Integer existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email=?",
                Integer.class,
                email
        );
        if (existing != null && existing > 0) {
            throw new IllegalArgumentException("A user with this email already exists.");
        }
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO users (name, email, password_hash, role)
                    VALUES (?, ?, ?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.name().trim());
            ps.setString(2, email);
            ps.setString(3, passwordEncoder.encode(request.password()));
            ps.setString(4, request.role());
            return ps;
        }, keys);
        Number key = generatedKey(keys, "USER_ID");
        if (key == null) throw new IllegalStateException("User ID was not generated.");
        return key.longValue();
    }

    public boolean updateUser(long userId, UpdateUserRequest request) {
        if (request == null
                || request.name() == null || request.name().isBlank()
                || request.email() == null || request.email().isBlank()) {
            return false;
        }
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        Integer existing = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM users WHERE email=? AND user_id<>?
                """, Integer.class, email, userId);
        if (existing != null && existing > 0) return false;
        return jdbcTemplate.update("""
                UPDATE users SET name=?, email=? WHERE user_id=?
                """, request.name().trim(), email, userId) == 1;
    }

    @Transactional
    public boolean deleteUser(long userId) {
        String role = jdbcTemplate.query("""
                SELECT role FROM users WHERE user_id=? FOR UPDATE
                """, rs -> rs.next() ? rs.getString("role") : null, userId);
        if (role == null) return false;
        if ("ADMIN".equals(role)) {
            if (lockedAdminIds().size() <= 1) return false;
        }
        return jdbcTemplate.update(
                "DELETE FROM users WHERE user_id=?", userId
        ) == 1;
    }

    private List<Long> lockedAdminIds() {
        return jdbcTemplate.queryForList(
                "SELECT user_id FROM users WHERE role='ADMIN' FOR UPDATE",
                Long.class
        );
    }

    public ContentOverview findContent() {
        List<ContentResource> resources = jdbcTemplate.query("""
                SELECT lr.resource_id, lr.resource_title, lr.resource_type,
                       lr.resource_url, lr.description, lr.difficulty,
                       lr.is_verified, lr.skill_id, s.skill_name,
                       lr.subject_id, bs.subject_name
                FROM learning_resources lr
                LEFT JOIN skills s ON s.skill_id = lr.skill_id
                LEFT JOIN branch_semester_subjects bs
                    ON bs.subject_id = lr.subject_id
                ORDER BY lr.resource_title
                """, (rs, row) -> new ContentResource(
                rs.getInt("resource_id"),
                rs.getString("resource_title"),
                rs.getString("resource_type"),
                rs.getString("resource_url"),
                rs.getString("description"),
                rs.getString("difficulty"),
                rs.getBoolean("is_verified"),
                (Integer) rs.getObject("skill_id"),
                rs.getString("skill_name"),
                (Integer) rs.getObject("subject_id"),
                rs.getString("subject_name")
        ));
        List<CareerItem> careers = jdbcTemplate.query("""
                SELECT career_id, career_name, description
                FROM careers ORDER BY career_name
                """, (rs, row) -> new CareerItem(
                rs.getInt("career_id"),
                rs.getString("career_name"),
                rs.getString("description")
        ));
        List<SkillItem> skills = jdbcTemplate.query("""
                SELECT skill_id, skill_name, skill_category, description
                FROM skills ORDER BY skill_name
                """, (rs, row) -> new SkillItem(
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("description")
        ));
        return new ContentOverview(resources, careers, skills, findRoadmaps());
    }

    public int createResource(ResourceRequest request) {
        validateResource(request);
        ensureResourceUnique(request, null);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO learning_resources
                    (resource_title, resource_type, resource_url, description,
                     difficulty, is_verified, skill_id, subject_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.title().trim());
            ps.setString(2, request.type());
            ps.setString(3, request.url() == null
                    ? null
                    : request.url().trim());
            ps.setString(4, request.description());
            ps.setString(5, request.difficulty());
            ps.setBoolean(6, request.verified());
            if (request.skillId() == null) ps.setNull(7, java.sql.Types.INTEGER);
            else ps.setInt(7, request.skillId());
            if (request.subjectId() == null) ps.setNull(8, java.sql.Types.INTEGER);
            else ps.setInt(8, request.subjectId());
            return ps;
        }, keys);
        Number key = generatedKey(keys, "RESOURCE_ID");
        return key == null ? -1 : key.intValue();
    }

    public boolean updateResource(int id, ResourceRequest request) {
        validateResource(request);
        ensureResourceUnique(request, id);
        return jdbcTemplate.update("""
                UPDATE learning_resources SET resource_title=?, resource_type=?,
                resource_url=?, description=?, difficulty=?, is_verified=?,
                skill_id=?, subject_id=?
                WHERE resource_id=?
                """, request.title().trim(), request.type(),
                request.url() == null ? null : request.url().trim(),
                request.description(), request.difficulty(), request.verified(),
                request.skillId(), request.subjectId(), id) == 1;
    }

    private void ensureResourceUnique(ResourceRequest request, Integer excludedId) {
        String sql = """
                SELECT COUNT(*) FROM learning_resources
                WHERE LOWER(resource_title)=LOWER(?)
                  AND COALESCE(NULLIF(TRIM(resource_url), ''), '')=?
                """;
        String url = request.url() == null ? "" : request.url().trim();
        Long duplicates = excludedId == null
                ? jdbcTemplate.queryForObject(
                        sql,
                        Long.class,
                        request.title().trim(),
                        url
                )
                : jdbcTemplate.queryForObject(
                        sql + " AND resource_id<>?",
                        Long.class,
                        request.title().trim(),
                        url,
                        excludedId
                );
        if (duplicates != null && duplicates > 0) {
            throw new DuplicateKeyException(
                    "A learning resource with this title and URL already exists."
            );
        }
    }

    @Transactional
    public boolean deleteResource(int id) {
        if (count(
                "SELECT COUNT(*) FROM student_resource_progress WHERE resource_id=?",
                id
        ) > 0) {
            throw new DataIntegrityViolationException(
                    "The resource has student progress and cannot be deleted."
            );
        }
        return jdbcTemplate.update(
                "DELETE FROM learning_resources WHERE resource_id=?", id
        ) == 1;
    }

    private void validateResource(ResourceRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("A resource request is required.");
        }
        if (request.title() == null || request.title().isBlank()
                || request.type() == null || request.type().isBlank()
                || request.difficulty() == null || request.difficulty().isBlank()) {
            throw new IllegalArgumentException(
                    "Resource title, type, and difficulty are required."
            );
        }
        if (!List.of("VIDEO", "PDF", "BOOK", "WEBSITE", "COURSE", "DOCUMENTATION")
                        .contains(request.type())
                || !List.of("BEGINNER", "INTERMEDIATE", "ADVANCED")
                        .contains(request.difficulty())) {
            throw new IllegalArgumentException(
                    "Choose a supported resource type and difficulty."
            );
        }
        if (request.url() != null && !request.url().isBlank()) {
            try {
                URI uri = new URI(request.url().trim());
                String scheme = uri.getScheme();
                if (scheme == null
                        || (!"http".equalsIgnoreCase(scheme)
                        && !"https".equalsIgnoreCase(scheme))
                        || uri.getHost() == null) {
                    throw new IllegalArgumentException(
                            "Resource URL must be a valid HTTP or HTTPS URL."
                    );
                }
            } catch (URISyntaxException exception) {
                throw new IllegalArgumentException(
                        "Resource URL must be a valid HTTP or HTTPS URL."
                );
            }
        }
        if (request.skillId() != null) {
            requireExists("skills", "skill_id", request.skillId(), "Skill");
        }
        if (request.subjectId() != null) {
            requireExists(
                    "branch_semester_subjects",
                    "subject_id",
                    request.subjectId(),
                    "Subject"
            );
        }
    }

    @Transactional
    public int createCareer(CareerRequest request) {
        if (!validCareer(request)) return -1;
        String name = request.name().trim();
        if (count(
                "SELECT COUNT(*) FROM careers WHERE LOWER(career_name)=LOWER(?)",
                name
        ) > 0) {
            throw new DuplicateKeyException("A career with this name already exists.");
        }
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO careers (career_name, description)
                    VALUES (?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, request.description());
            return ps;
        }, keys);
        Number key = generatedKey(keys, "CAREER_ID");
        return key == null ? -1 : key.intValue();
    }

    @Transactional
    public boolean updateCareer(int id, CareerRequest request) {
        if (!validCareer(request)) return false;
        String name = request.name().trim();
        Long duplicate = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM careers
                WHERE LOWER(career_name)=LOWER(?) AND career_id<>?
                """, Long.class, name, id);
        if (duplicate != null && duplicate > 0) {
            throw new DuplicateKeyException("A career with this name already exists.");
        }
        String oldName = jdbcTemplate.query("""
                SELECT career_name FROM careers WHERE career_id=? FOR UPDATE
                """, rs -> rs.next() ? rs.getString("career_name") : null, id);
        if (oldName == null) return false;
        boolean updated = jdbcTemplate.update("""
                UPDATE careers SET career_name=?, description=? WHERE career_id=?
                """, name, request.description(), id) == 1;
        if (!updated || oldName.equals(name)) return updated;
        jdbcTemplate.update(
                "UPDATE roadmaps SET career_path=? WHERE career_path=?",
                name,
                oldName
        );
        return true;
    }

    @Transactional
    public boolean deleteCareer(int id) {
        String careerName = jdbcTemplate.query("""
                SELECT career_name FROM careers WHERE career_id=? FOR UPDATE
                """, rs -> rs.next() ? rs.getString("career_name") : null, id);
        if (careerName == null) return false;
        Long roadmaps = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roadmaps WHERE career_path=?",
                Long.class,
                careerName
        );
        if (roadmaps != null && roadmaps > 0) {
            throw new DataIntegrityViolationException(
                    "The career is referenced by one or more roadmaps."
            );
        }
        return jdbcTemplate.update(
                "DELETE FROM careers WHERE career_id=?", id
        ) == 1;
    }

    public List<CareerSkillItem> findCareerSkills(int careerId) {
        requireCareerForSkillMapping(careerId);
        return jdbcTemplate.query("""
                SELECT cs.career_id, cs.skill_id, s.skill_name,
                       s.skill_category, s.description, cs.importance,
                       cs.recommended_level
                FROM career_skills cs
                JOIN skills s ON s.skill_id = cs.skill_id
                WHERE cs.career_id = ?
                ORDER BY s.skill_name, s.skill_id
                """, (rs, row) -> new CareerSkillItem(
                rs.getInt("career_id"),
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("description"),
                rs.getString("importance"),
                rs.getString("recommended_level")
        ), careerId);
    }

    @Transactional
    public CareerSkillItem assignCareerSkill(int careerId, int skillId) {
        requireCareerSkillMappingIds(careerId, skillId);
        try {
            jdbcTemplate.update("""
                    INSERT INTO career_skills (career_id, skill_id)
                    VALUES (?, ?)
                    """, careerId, skillId);
        } catch (DuplicateKeyException exception) {
            throw new DuplicateKeyException(
                    "This skill is already associated with the selected career.",
                    exception
            );
        }
        return findCareerSkills(careerId).stream()
                .filter(item -> item.skillId() == skillId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "The career skill association could not be loaded."
                ));
    }

    @Transactional
    public List<CareerSkillItem> replaceCareerSkills(
            int careerId,
            List<Integer> skillIds) {
        requireCareerForSkillMapping(careerId);
        if (skillIds == null) {
            throw new IllegalArgumentException(
                    "A list of skill IDs is required."
            );
        }
        Set<Integer> requestedIds = new LinkedHashSet<>(skillIds);
        if (requestedIds.size() != skillIds.size()) {
            throw new IllegalArgumentException(
                    "A skill may only be associated once with a career."
            );
        }
        for (Integer skillId : requestedIds) {
            if (skillId == null || skillId <= 0) {
                throw new IllegalArgumentException(
                        "Skill IDs must be positive numbers."
                );
            }
            requireSkillForCareerMapping(skillId);
        }

        Set<Integer> existingIds = new LinkedHashSet<>(jdbcTemplate.query(
                """
                        SELECT skill_id FROM career_skills
                        WHERE career_id = ?
                        """,
                (rs, row) -> rs.getInt("skill_id"),
                careerId
        ));
        for (Integer existingId : existingIds) {
            if (!requestedIds.contains(existingId)) {
                jdbcTemplate.update("""
                        DELETE FROM career_skills
                        WHERE career_id = ? AND skill_id = ?
                        """, careerId, existingId);
            }
        }
        for (Integer requestedId : requestedIds) {
            if (!existingIds.contains(requestedId)) {
                jdbcTemplate.update("""
                        INSERT INTO career_skills (career_id, skill_id)
                        VALUES (?, ?)
                        """, careerId, requestedId);
            }
        }
        return findCareerSkills(careerId);
    }

    public boolean removeCareerSkill(int careerId, int skillId) {
        requireCareerSkillMappingIds(careerId, skillId);
        return jdbcTemplate.update("""
                DELETE FROM career_skills
                WHERE career_id = ? AND skill_id = ?
                """, careerId, skillId) == 1;
    }

    private void requireCareerSkillMappingIds(int careerId, int skillId) {
        requireCareerForSkillMapping(careerId);
        requireSkillForCareerMapping(skillId);
    }

    private void requireCareerForSkillMapping(int careerId) {
        if (careerId <= 0) {
            throw new IllegalArgumentException(
                    "Career ID must be a positive number."
            );
        }
        if (count(
                "SELECT COUNT(*) FROM careers WHERE career_id = ?",
                careerId
        ) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "The selected career does not exist."
            );
        }
    }

    private void requireSkillForCareerMapping(int skillId) {
        if (skillId <= 0) {
            throw new IllegalArgumentException(
                    "Skill ID must be a positive number."
            );
        }
        if (count(
                "SELECT COUNT(*) FROM skills WHERE skill_id = ?",
                skillId
        ) == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "The selected skill does not exist."
            );
        }
    }

    private boolean validCareer(CareerRequest request) {
        return request != null
                && request.name() != null
                && !request.name().isBlank();
    }

    public List<BranchItem> findBranches() {
        return jdbcTemplate.query("""
                SELECT branch_id, branch_name, branch_code
                FROM branches ORDER BY branch_name
                """, (rs, row) -> new BranchItem(
                rs.getInt("branch_id"),
                rs.getString("branch_name"),
                rs.getString("branch_code")
        ));
    }

    public int createBranch(BranchRequest request) {
        if (request.name() == null || request.name().isBlank()) return -1;
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO branches (branch_name, branch_code)
                    VALUES (?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.name().trim());
            ps.setString(2, request.code().trim().toUpperCase(java.util.Locale.ROOT));
            return ps;
        }, keys);
        Number key = generatedKey(keys, "BRANCH_ID");
        return key == null ? -1 : key.intValue();
    }

    public boolean updateBranch(int id, BranchRequest request) {
        return jdbcTemplate.update("""
                UPDATE branches SET branch_name=?, branch_code=? WHERE branch_id=?
                """,
                request.name().trim(),
                request.code().trim().toUpperCase(java.util.Locale.ROOT),
                id
        ) == 1;
    }

    public boolean deleteBranch(int id) {
        return jdbcTemplate.update(
                "DELETE FROM branches WHERE branch_id=?", id
        ) == 1;
    }

    public List<SemesterItem> findSemesters() {
        return jdbcTemplate.query("""
                SELECT semester_id, semester_number
                FROM semesters ORDER BY semester_number
                """, (rs, row) -> new SemesterItem(
                rs.getInt("semester_id"),
                rs.getInt("semester_number")
        ));
    }

    public int createSemester(SemesterRequest request) {
        if (request == null
                || request.semesterNumber() < 1
                || request.semesterNumber() > 8) return -1;
        ensureSemesterUnique(request.semesterNumber(), null);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO semesters (semester_number) VALUES (?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setInt(1, request.semesterNumber());
            return ps;
        }, keys);
        Number key = generatedKey(keys, "SEMESTER_ID");
        return key == null ? -1 : key.intValue();
    }

    public boolean updateSemester(int id, SemesterRequest request) {
        if (request == null
                || request.semesterNumber() < 1
                || request.semesterNumber() > 8) return false;
        ensureSemesterUnique(request.semesterNumber(), id);
        return jdbcTemplate.update("""
                UPDATE semesters SET semester_number=? WHERE semester_id=?
                """, request.semesterNumber(), id) == 1;
    }

    private void ensureSemesterUnique(int semesterNumber, Integer excludedId) {
        String sql = "SELECT COUNT(*) FROM semesters WHERE semester_number=?";
        Long duplicates = excludedId == null
                ? jdbcTemplate.queryForObject(sql, Long.class, semesterNumber)
                : jdbcTemplate.queryForObject(
                        sql + " AND semester_id<>?",
                        Long.class,
                        semesterNumber,
                        excludedId
                );
        if (duplicates != null && duplicates > 0) {
            throw new DuplicateKeyException(
                    "A semester with this number already exists."
            );
        }
    }

    public boolean deleteSemester(int id) {
        return jdbcTemplate.update(
                "DELETE FROM semesters WHERE semester_id=?", id
        ) == 1;
    }

    public List<SubjectItem> findSubjects() {
        return jdbcTemplate.query("""
                SELECT subject_id, branch_id, semester_id, subject_code,
                       subject_name, credits, description
                FROM branch_semester_subjects
                ORDER BY subject_name, subject_id
                """, (rs, row) -> new SubjectItem(
                rs.getInt("subject_id"),
                rs.getInt("branch_id"),
                rs.getInt("semester_id"),
                rs.getString("subject_code"),
                rs.getString("subject_name"),
                rs.getBigDecimal("credits"),
                rs.getString("description")
        ));
    }

    public int createSubject(SubjectRequest request) {
        if (!validSubject(request)) return -1;
        ensureSubjectUnique(request, null);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO branch_semester_subjects
                    (branch_id, semester_id, subject_code, subject_name, credits, description)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setInt(1, request.branchId());
            ps.setInt(2, request.semesterId());
            ps.setString(3, request.code().trim());
            ps.setString(4, request.name().trim());
            ps.setBigDecimal(5, request.credits());
            ps.setString(6, request.description());
            return ps;
        }, keys);
        Number key = generatedKey(keys, "SUBJECT_ID");
        return key == null ? -1 : key.intValue();
    }

    public boolean updateSubject(int id, SubjectRequest request) {
        if (!validSubject(request)) return false;
        ensureSubjectUnique(request, id);
        return jdbcTemplate.update("""
                UPDATE branch_semester_subjects
                SET branch_id=?, semester_id=?, subject_code=?, subject_name=?,
                    credits=?, description=? WHERE subject_id=?
                """, request.branchId(), request.semesterId(), request.code().trim(),
                request.name().trim(), request.credits(), request.description(), id) == 1;
    }

    @Transactional
    public boolean deleteSubject(int id) {
        Integer dependentCount = jdbcTemplate.queryForObject("""
                SELECT
                    (SELECT COUNT(*) FROM learning_resources WHERE subject_id=?)
                    + (SELECT COUNT(*) FROM roadmap_items WHERE subject_id=?)
                    + (SELECT COUNT(*) FROM study_tasks WHERE subject_id=?)
                """, Integer.class, id, id, id);
        if (dependentCount != null && dependentCount > 0) {
            throw new DataIntegrityViolationException(
                    "The subject is referenced by learning resources or roadmap data."
            );
        }
        return jdbcTemplate.update(
                "DELETE FROM branch_semester_subjects WHERE subject_id=?", id
        ) == 1;
    }

    private boolean validSubject(SubjectRequest request) {
        if (request == null || request.code() == null
                || request.code().isBlank()
                || request.name() == null || request.name().isBlank()
                || request.credits() == null
                || request.credits().signum() <= 0
                || request.credits().scale() > 1
                || request.credits().precision()
                        - request.credits().scale() > 2
                || request.credits().compareTo(
                        new java.math.BigDecimal("99.9")) > 0) return false;
        return count("SELECT COUNT(*) FROM branches WHERE branch_id=?",
                request.branchId()) == 1
                && count("SELECT COUNT(*) FROM semesters WHERE semester_id=?",
                request.semesterId()) == 1;
    }

    private void ensureSubjectUnique(SubjectRequest request, Integer excludedId) {
        String sql = """
                SELECT COUNT(*) FROM branch_semester_subjects
                WHERE branch_id=? AND semester_id=? AND LOWER(subject_code)=LOWER(?)
                """;
        Long duplicates;
        if (excludedId == null) {
            duplicates = jdbcTemplate.queryForObject(
                    sql,
                    Long.class,
                    request.branchId(),
                    request.semesterId(),
                    request.code().trim()
            );
        } else {
            duplicates = jdbcTemplate.queryForObject(
                    sql + " AND subject_id<>?",
                    Long.class,
                    request.branchId(),
                    request.semesterId(),
                    request.code().trim(),
                    excludedId
            );
        }
        if (duplicates != null && duplicates > 0) {
            throw new DuplicateKeyException(
                    "A subject with this code already exists for the branch and semester."
            );
        }
    }

    private long count(String sql, Object id) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, id);
        return value == null ? 0 : value;
    }

    public int createSkill(SkillRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            return -1;
        }
        String name = request.name().trim();
        ensureSkillUnique(name, null);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO skills (skill_name, skill_category, description)
                    VALUES (?, ?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, request.category() == null
                    ? null
                    : request.category().trim());
            ps.setString(3, request.description() == null
                    ? null
                    : request.description().trim());
            return ps;
        }, keys);
        Number key = generatedKey(keys, "SKILL_ID");
        return key == null ? -1 : key.intValue();
    }

    public boolean updateSkill(int id, SkillRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            return false;
        }
        String name = request.name().trim();
        ensureSkillUnique(name, id);
        return jdbcTemplate.update("""
                UPDATE skills SET skill_name=?, skill_category=?, description=?
                WHERE skill_id=?
                """, name,
                request.category() == null ? null : request.category().trim(),
                request.description() == null ? null : request.description().trim(),
                id) == 1;
    }

    private void ensureSkillUnique(String name, Integer excludedId) {
        String sql = "SELECT COUNT(*) FROM skills WHERE LOWER(skill_name)=LOWER(?)";
        Long duplicates = excludedId == null
                ? jdbcTemplate.queryForObject(sql, Long.class, name)
                : jdbcTemplate.queryForObject(
                        sql + " AND skill_id<>?",
                        Long.class,
                        name,
                        excludedId
                );
        if (duplicates != null && duplicates > 0) {
            throw new DuplicateKeyException(
                    "A skill with this name already exists."
            );
        }
    }

    public boolean deleteSkill(int id) {
        return jdbcTemplate.update(
                "DELETE FROM skills WHERE skill_id=?", id
        ) == 1;
    }

    public List<RoadmapItem> findRoadmaps() {
        return jdbcTemplate.query("""
                SELECT r.roadmap_id, r.user_id, u.name, r.roadmap_title,
                       r.career_path, r.description, r.start_date,
                       r.target_date, r.status
                FROM roadmaps r
                JOIN users u ON u.user_id = r.user_id
                ORDER BY r.created_at DESC, r.roadmap_id DESC
                """, (rs, row) -> new RoadmapItem(
                rs.getInt("roadmap_id"),
                rs.getLong("user_id"),
                rs.getString("name"),
                rs.getString("roadmap_title"),
                rs.getString("career_path"),
                rs.getString("description"),
                dateOrNull(rs.getDate("start_date")),
                dateOrNull(rs.getDate("target_date")),
                rs.getString("status")
        ));
    }

    public List<RoadmapStep> findRoadmapSteps() {
        return jdbcTemplate.query("""
                SELECT ri.item_id, ri.roadmap_id, ri.skill_id,
                       s.skill_name, ri.item_title, ri.item_description,
                       ri.sequence_order, ri.status, ri.target_date,
                       ri.subject_id, bs.subject_name, ri.estimated_minutes
                FROM roadmap_items ri
                LEFT JOIN skills s ON s.skill_id = ri.skill_id
                LEFT JOIN branch_semester_subjects bs
                    ON bs.subject_id = ri.subject_id
                ORDER BY ri.roadmap_id, ri.sequence_order, ri.item_id
                """, (rs, row) -> new RoadmapStep(
                rs.getInt("item_id"),
                rs.getInt("roadmap_id"),
                (Integer) rs.getObject("skill_id"),
                rs.getString("skill_name"),
                rs.getString("item_title"),
                rs.getString("item_description"),
                rs.getInt("sequence_order"),
                rs.getString("status"),
                dateOrNull(rs.getDate("target_date")),
                (Integer) rs.getObject("subject_id"),
                rs.getString("subject_name"),
                (Integer) rs.getObject("estimated_minutes")
        ));
    }

    public int createRoadmapStep(RoadmapStepRequest request) {
        validateRoadmapStep(request);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO roadmap_items
                    (roadmap_id, skill_id, item_title, item_description,
                     sequence_order, status, target_date, subject_id,
                     estimated_minutes)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setInt(1, request.roadmapId());
            if (request.skillId() == null) ps.setNull(2, java.sql.Types.INTEGER);
            else ps.setInt(2, request.skillId());
            ps.setString(3, request.title().trim());
            ps.setString(4, request.description());
            ps.setInt(5, request.sequenceOrder());
            ps.setString(6, request.status());
            setDate(ps, 7, request.targetDate());
            if (request.subjectId() == null) ps.setNull(8, java.sql.Types.INTEGER);
            else ps.setInt(8, request.subjectId());
            if (request.estimatedMinutes() == null) {
                ps.setNull(9, java.sql.Types.INTEGER);
            } else {
                ps.setInt(9, request.estimatedMinutes());
            }
            return ps;
        }, keys);
        Number key = generatedKey(keys, "ITEM_ID");
        return key == null ? -1 : key.intValue();
    }

    public boolean updateRoadmapStep(int id, RoadmapStepRequest request) {
        validateRoadmapStep(request);
        return jdbcTemplate.update("""
                UPDATE roadmap_items
                SET roadmap_id=?, skill_id=?, item_title=?, item_description=?,
                    sequence_order=?, status=?, target_date=?, subject_id=?,
                    estimated_minutes=?
                WHERE item_id=?
                """,
                request.roadmapId(),
                request.skillId(),
                request.title().trim(),
                request.description(),
                request.sequenceOrder(),
                request.status(),
                request.targetDate(),
                request.subjectId(),
                request.estimatedMinutes(),
                id
        ) == 1;
    }

    public boolean deleteRoadmapStep(int id) {
        return jdbcTemplate.update(
                "DELETE FROM roadmap_items WHERE item_id=?",
                id
        ) == 1;
    }

    private void validateRoadmapStep(RoadmapStepRequest request) {
        if (request == null || request.title() == null
                || request.title().isBlank()
                || request.title().length() > 150
                || request.sequenceOrder() < 1
                || request.status() == null
                || !List.of("PENDING", "IN_PROGRESS", "COMPLETED")
                        .contains(request.status())
                || request.estimatedMinutes() != null
                        && request.estimatedMinutes() < 1) {
            throw new IllegalArgumentException(
                    "Roadmap item title, order, status, and estimate are invalid."
            );
        }
        requireExists("roadmaps", "roadmap_id", request.roadmapId(), "Roadmap");
        if (request.skillId() != null) {
            requireExists("skills", "skill_id", request.skillId(), "Skill");
        }
        if (request.subjectId() != null) {
            requireExists(
                    "branch_semester_subjects",
                    "subject_id",
                    request.subjectId(),
                    "Subject"
            );
        }
    }

    public int createRoadmap(RoadmapRequest request) {
        validateRoadmap(request);
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO roadmaps
                    (user_id, roadmap_title, career_path, description,
                     start_date, target_date, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS);
            ps.setLong(1, request.userId());
            ps.setString(2, request.title().trim());
            ps.setString(3, request.careerPath().trim());
            ps.setString(4, request.description());
            setDate(ps, 5, request.startDate());
            setDate(ps, 6, request.targetDate());
            ps.setString(7, request.status());
            return ps;
        }, keys);
        Number key = generatedKey(keys, "ROADMAP_ID");
        return key == null ? -1 : key.intValue();
    }

    public boolean updateRoadmap(int id, RoadmapRequest request) {
        validateRoadmap(request);
        return jdbcTemplate.update("""
                UPDATE roadmaps
                SET user_id=?, roadmap_title=?, career_path=?, description=?,
                    start_date=?, target_date=?, status=?
                WHERE roadmap_id=?
                """,
                request.userId(),
                request.title().trim(),
                request.careerPath().trim(),
                request.description(),
                request.startDate(),
                request.targetDate(),
                request.status(),
                id
        ) == 1;
    }

    @Transactional
    public boolean deleteRoadmap(int id) {
        jdbcTemplate.update(
                "DELETE FROM study_tasks WHERE roadmap_id=?",
                id
        );
        jdbcTemplate.update(
                "DELETE FROM roadmap_items WHERE roadmap_id=?",
                id
        );
        return jdbcTemplate.update(
                "DELETE FROM roadmaps WHERE roadmap_id=?",
                id
        ) == 1;
    }

    private void validateRoadmap(RoadmapRequest request) {
        if (request == null
                || request.title() == null || request.title().isBlank()
                || request.careerPath() == null || request.careerPath().isBlank()
                || request.status() == null
                || !List.of("ACTIVE", "PAUSED", "COMPLETED")
                        .contains(request.status())) {
            throw new IllegalArgumentException("Invalid roadmap request.");
        }
        if (request.startDate() != null
                && request.targetDate() != null
                && request.targetDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException(
                    "The roadmap target date cannot be before its start date."
            );
        }
        requireStudent(request.userId());
        requireCareer(request.careerPath().trim());
    }

    private void requireStudent(long userId) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM users
                WHERE user_id=? AND role='STUDENT'
                """, Long.class, userId);
        if (count == null || count != 1) {
            throw new IllegalArgumentException(
                    "The roadmap owner must be an existing student."
            );
        }
    }

    private void requireCareer(String careerName) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM careers WHERE career_name=?
                """, Long.class, careerName);
        if (count == null || count != 1) {
            throw new IllegalArgumentException(
                    "The selected career does not exist."
            );
        }
    }

    private static Number generatedKey(KeyHolder keyHolder, String columnName) {
        if (keyHolder.getKeys() != null) {
            for (java.util.Map.Entry<String, Object> entry :
                    keyHolder.getKeys().entrySet()) {
                if (columnName.equalsIgnoreCase(entry.getKey())
                        && entry.getValue() instanceof Number number) {
                    return number;
                }
            }
        }
        for (java.util.Map<String, Object> keys : keyHolder.getKeyList()) {
            for (java.util.Map.Entry<String, Object> entry : keys.entrySet()) {
                if (columnName.equalsIgnoreCase(entry.getKey())
                        && entry.getValue() instanceof Number number) {
                    return number;
                }
            }
        }
        if (keyHolder.getKeyList().size() == 1) {
            java.util.Map<String, Object> onlyKey = keyHolder.getKeyList().get(0);
            if (onlyKey.size() == 1) {
                Object value = onlyKey.values().iterator().next();
                if (value instanceof Number number) return number;
            }
        }
        return null;
    }

    private void requireExists(
            String table,
            String column,
            int id,
            String label) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE " + column + "=?",
                Long.class,
                id
        );
        if (count == null || count != 1) {
            throw new IllegalArgumentException(label + " not found.");
        }
    }

    private static LocalDate dateOrNull(java.sql.Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private static void setDate(
            PreparedStatement statement,
            int index,
            LocalDate value) throws java.sql.SQLException {
        if (value == null) statement.setNull(index, java.sql.Types.DATE);
        else statement.setDate(index, java.sql.Date.valueOf(value));
    }

    public AnalyticsOverview findAnalytics() {
        return new AnalyticsOverview(
                countRows("SELECT COUNT(*) FROM users"),
                countRows("SELECT COUNT(*) FROM users WHERE role='STUDENT'"),
                countRows("SELECT COUNT(*) FROM users WHERE role='ADMIN'"),
                countRows("SELECT COUNT(*) FROM auth_sessions WHERE expires_at > CURRENT_TIMESTAMP"),
                countRows("SELECT COUNT(*) FROM student_profiles"),
                countRows("SELECT COUNT(*) FROM roadmaps"),
                countRows("SELECT COUNT(*) FROM study_tasks"),
                countRows("SELECT COUNT(*) FROM study_tasks WHERE status='COMPLETED'"),
                countRows("SELECT COUNT(*) FROM student_resource_progress WHERE is_bookmarked=TRUE"),
                countRows("SELECT COUNT(*) FROM student_resource_progress WHERE completion_status='COMPLETED'"),
                countRows("SELECT COUNT(*) FROM careers"),
                countRows("SELECT COUNT(*) FROM learning_resources"),
                countRows("SELECT COUNT(*) FROM skills")
        );
    }

    public List<StudentProgress> findStudentProgress() {
        return jdbcTemplate.query("""
                SELECT u.user_id,
                       u.name,
                       u.email,
                       b.branch_name,
                       s.semester_number,
                       p.career_goal,
                       (SELECT COUNT(*) FROM study_tasks t
                        WHERE t.user_id=u.user_id) AS total_tasks,
                       (SELECT COUNT(*) FROM study_tasks t
                        WHERE t.user_id=u.user_id AND t.status='COMPLETED')
                           AS completed_tasks,
                       (SELECT COUNT(*) FROM student_resource_progress rp
                        WHERE rp.user_id=u.user_id) AS tracked_resources,
                       (SELECT COUNT(*) FROM student_resource_progress rp
                        WHERE rp.user_id=u.user_id
                          AND rp.completion_status='COMPLETED')
                           AS completed_resources,
                       (SELECT MAX(rp.last_accessed)
                        FROM student_resource_progress rp
                        WHERE rp.user_id=u.user_id) AS last_resource_accessed
                FROM users u
                LEFT JOIN student_profiles p ON p.user_id=u.user_id
                LEFT JOIN branches b ON b.branch_id=p.branch_id
                LEFT JOIN semesters s ON s.semester_id=p.semester_id
                WHERE u.role='STUDENT'
                ORDER BY u.name, u.user_id
                """, (rs, row) -> {
            java.sql.Timestamp lastAccessed =
                    rs.getTimestamp("last_resource_accessed");
            return new StudentProgress(
                    rs.getLong("user_id"),
                    rs.getString("name"),
                    rs.getString("email"),
                    rs.getString("branch_name"),
                    (Integer) rs.getObject("semester_number"),
                    rs.getString("career_goal"),
                    rs.getLong("total_tasks"),
                    rs.getLong("completed_tasks"),
                    rs.getLong("tracked_resources"),
                    rs.getLong("completed_resources"),
                    lastAccessed == null ? null : lastAccessed.toLocalDateTime()
            );
        });
    }

    private long countRows(String sql) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    public List<ActivityEvent> findActivity() {
        List<ActivityEvent> events = new java.util.ArrayList<>();
        events.addAll(jdbcTemplate.query("""
                SELECT 'USER_REGISTERED' AS type,
                       CONCAT(name, ' (', email, ')') AS description,
                       created_at AS occurred_at
                FROM users
                WHERE created_at IS NOT NULL
                ORDER BY created_at DESC
                LIMIT 50
                """, (rs, row) -> new ActivityEvent(
                rs.getString("type"),
                rs.getString("description"),
                rs.getTimestamp("occurred_at").toLocalDateTime()
        )));

        List<ActivityEvent> progress = jdbcTemplate.query("""
                SELECT 'RESOURCE_PROGRESS' AS type,
                       CONCAT(u.name, ' completed ', lr.resource_title) AS description,
                       p.last_accessed AS occurred_at
                FROM student_resource_progress p
                JOIN users u ON u.user_id=p.user_id
                JOIN learning_resources lr ON lr.resource_id=p.resource_id
                WHERE p.completion_status='COMPLETED' AND p.last_accessed IS NOT NULL
                ORDER BY p.last_accessed DESC
                LIMIT 50
                """, (rs, row) -> new ActivityEvent(
                rs.getString("type"),
                rs.getString("description"),
                rs.getTimestamp("occurred_at").toLocalDateTime()
        ));
        events.addAll(progress);
        events.sort((left, right) -> right.occurredAt().compareTo(left.occurredAt()));
        return events.size() <= 100 ? events : events.subList(0, 100);
    }

    public ReportOverview findReport() {
        return new ReportOverview(
                LocalDateTime.now(),
                findAnalytics(),
                findUsers(),
                findContent()
        );
    }
}
