package com.roadmap.api.roadmap;

import java.sql.Date;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.api.career.CareerDto;
import com.roadmap.api.reference.SkillOption;
import com.roadmap.model.Subject;
import com.roadmap.security.AuthenticatedUserIdProvider;
import com.roadmap.service.CareerService;

@Service
public class CareerRoadmapApiService {
    private final JdbcTemplate jdbcTemplate;
    private final AuthenticatedUserIdProvider userIdProvider;
    private final RoadmapItemPlanner itemPlanner;

    public CareerRoadmapApiService(
            JdbcTemplate jdbcTemplate,
            AuthenticatedUserIdProvider userIdProvider,
            RoadmapItemPlanner itemPlanner) {
        this.jdbcTemplate = jdbcTemplate;
        this.userIdProvider = userIdProvider;
        this.itemPlanner = itemPlanner;
    }

    public List<CareerDto> getCareers() {
        return jdbcTemplate.query("""
                SELECT career_id, career_name, description
                FROM careers
                ORDER BY career_name, career_id
                """, (rs, rowNum) -> new CareerDto(
                rs.getInt("career_id"),
                rs.getString("career_name"),
                rs.getString("description")));
    }

    public List<SkillOption> getRequiredSkills(int careerId) {
        CareerDto career = getCareer(careerId);
        return resolveRequiredSkills(career).skills();
    }

    @Transactional
    public RoadmapDto generateRoadmap(int careerId) {
        int userId = userIdProvider.getAuthenticatedUserId();
        CareerDto career = getCareer(careerId);
        List<RoadmapProfile> profiles = jdbcTemplate.query("""
                SELECT branch_id, semester_id, daily_study_hours, existing_skills
                FROM student_profiles
                WHERE user_id = ?
                """, (rs, rowNum) -> new RoadmapProfile(
                rs.getInt("branch_id"),
                rs.getInt("semester_id"),
                rs.getBigDecimal("daily_study_hours"),
                rs.getString("existing_skills")), userId);
        if (profiles.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Complete your student profile before generating a roadmap");
        }
        RoadmapProfile profile = profiles.get(0);
        BigDecimal dailyStudyHours = profile.dailyStudyHours();
        if (dailyStudyHours == null
                || dailyStudyHours.compareTo(BigDecimal.ZERO) <= 0
                || dailyStudyHours.compareTo(BigDecimal.valueOf(24)) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Set valid daily study hours in your profile before generating a roadmap");
        }
        Integer existingRoadmapId = findActiveRoadmapForCareer(userId, career.careerName());
        if (existingRoadmapId != null) {
            return getRoadmap(existingRoadmapId, userId);
        }

        CareerSkillSelection selection = resolveRequiredSkills(career);
        List<SkillOption> skills = new java.util.ArrayList<>(selection.skills());
        Set<Integer> completedSkillIds = new HashSet<>(jdbcTemplate.query("""
                SELECT skill_id
                FROM student_skills
                WHERE user_id = ?
                  AND (learning_status = 'COMPLETED' OR proficiency = 'ADVANCED')
                """, (rs, rowNum) -> rs.getInt("skill_id"), userId));
        Set<String> profileSkillNames = parseExistingSkillNames(profile.existingSkills());
        skills.removeIf(skill -> completedSkillIds.contains(skill.skillId())
                || profileSkillNames.contains(normalizeSkillName(skill.skillName())));
        if (skills.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No remaining catalog skills are mapped to this career");
        }

        List<Subject> subjects = jdbcTemplate.query("""
                SELECT subject_id, branch_id, semester_id, subject_code, subject_name,
                       credits, description
                FROM branch_semester_subjects
                WHERE branch_id = ? AND semester_id = ?
                ORDER BY subject_name, subject_id
                """, (rs, rowNum) -> new Subject(
                rs.getInt("subject_id"),
                rs.getInt("branch_id"),
                rs.getInt("semester_id"),
                rs.getString("subject_code"),
                rs.getString("subject_name"),
                rs.getBigDecimal("credits"),
                rs.getString("description")),
                profile.branchId(), profile.semesterId());
        if (subjects.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No subjects are configured for your profile branch and semester. "
                            + "Add subjects to branch_semester_subjects before generating a roadmap.");
        }
        List<PlannedSkill> plannedSkills = skills.stream()
                .map(skill -> new PlannedSkill(skill, itemPlanner.plan(skill, subjects)))
                .toList();

        jdbcTemplate.update(
                "UPDATE roadmaps SET status = 'PAUSED' WHERE user_id = ? AND status = 'ACTIVE'",
                userId);
        LocalDate startDate = LocalDate.now();
        int roadmapId = insertRoadmap(userId, career, startDate, selection.usedFallback());
        int intervalDays = targetIntervalDays(dailyStudyHours);
        int sequence = 1;
        for (PlannedSkill plannedSkill : plannedSkills) {
            SkillOption skill = plannedSkill.skill();
            RoadmapItemPlanner.Plan plan = plannedSkill.plan();
            String description = "Develop the skill: " + skill.skillName()
                    + (skill.description() == null || skill.description().isBlank()
                    ? "." : ". " + skill.description())
                    + (plan.usedFallback()
                    ? " Core-subject fallback: " : " Related subject: ")
                    + plan.subjectName() + ".";
            jdbcTemplate.update("""
                    INSERT INTO roadmap_items
                        (roadmap_id, skill_id, item_title, item_description,
                         sequence_order, status, target_date, subject_id, estimated_minutes)
                    VALUES (?, ?, ?, ?, ?, 'PENDING', ?, ?, ?)
                    """,
                    roadmapId,
                    skill.skillId(),
                    "Learn " + skill.skillName(),
                    description,
                    sequence,
                    Date.valueOf(startDate.plusDays((long) sequence * intervalDays)),
                    plan.subjectId(),
                    plan.estimatedMinutes());
            sequence++;
        }
        return getRoadmap(roadmapId, userId);
    }

    public List<RoadmapDto> getRoadmaps() {
        int userId = userIdProvider.getAuthenticatedUserId();
        return jdbcTemplate.query("""
                SELECT roadmap_id, user_id, roadmap_title, career_path, description,
                       start_date, target_date, status
                FROM roadmaps
                WHERE user_id = ?
                ORDER BY created_at DESC, roadmap_id DESC
                """, (rs, rowNum) -> mapRoadmap(rs), userId);
    }

    public RoadmapDto getActiveRoadmap() {
        int userId = userIdProvider.getAuthenticatedUserId();
        List<RoadmapDto> roadmaps = jdbcTemplate.query("""
                SELECT roadmap_id, user_id, roadmap_title, career_path, description,
                       start_date, target_date, status
                FROM roadmaps
                WHERE user_id = ? AND status = 'ACTIVE'
                ORDER BY created_at DESC, roadmap_id DESC
                LIMIT 1
                """, (rs, rowNum) -> mapRoadmap(rs), userId);
        return roadmaps.isEmpty() ? null : roadmaps.get(0);
    }

    public List<RoadmapItemDto> getItems(int roadmapId) {
        int userId = userIdProvider.getAuthenticatedUserId();
        if (!ownsRoadmap(userId, roadmapId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Roadmap not found");
        }
        return jdbcTemplate.query("""
                SELECT ri.item_id, ri.roadmap_id, ri.skill_id, s.skill_name,
                       ri.item_title, ri.item_description, ri.sequence_order,
                       ri.status, ri.target_date, ri.subject_id, bss.subject_name,
                       ri.estimated_minutes
                FROM roadmap_items ri
                LEFT JOIN skills s ON s.skill_id = ri.skill_id
                LEFT JOIN branch_semester_subjects bss ON bss.subject_id = ri.subject_id
                WHERE ri.roadmap_id = ?
                ORDER BY ri.sequence_order, ri.item_id
                """, (rs, rowNum) -> new RoadmapItemDto(
                rs.getInt("item_id"),
                rs.getInt("roadmap_id"),
                rs.getObject("skill_id", Integer.class),
                rs.getString("skill_name"),
                rs.getString("item_title"),
                rs.getString("item_description"),
                rs.getInt("sequence_order"),
                rs.getString("status"),
                rs.getDate("target_date") == null ? null : rs.getDate("target_date").toLocalDate(),
                rs.getObject("subject_id", Integer.class),
                rs.getString("subject_name"),
                rs.getObject("estimated_minutes", Integer.class)), roadmapId);
    }

    @Transactional
    public void configureItem(int itemId, ConfigureRoadmapItemRequest request) {
        int userId = userIdProvider.getAuthenticatedUserId();
        List<Integer> profileSubjects = jdbcTemplate.query("""
                SELECT bss.subject_id
                FROM student_profiles sp
                JOIN branch_semester_subjects bss
                  ON bss.branch_id = sp.branch_id AND bss.semester_id = sp.semester_id
                WHERE sp.user_id = ? AND bss.subject_id = ?
                """, (rs, rowNum) -> rs.getInt("subject_id"),
                userId, request.subjectId());
        if (profileSubjects.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choose a subject from your profile branch and semester");
        }
        int updated = jdbcTemplate.update("""
                UPDATE roadmap_items
                SET subject_id = ?, estimated_minutes = ?
                WHERE item_id = ? AND roadmap_id IN (
                    SELECT roadmap_id FROM roadmaps WHERE user_id = ?
                )
                """, request.subjectId(), request.estimatedMinutes(), itemId, userId);
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Roadmap item not found");
        }
    }

    public boolean updateItemStatus(int itemId, String status) {
        String normalizedStatus = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!List.of("PENDING", "IN_PROGRESS", "COMPLETED").contains(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid roadmap item status");
        }
        int userId = userIdProvider.getAuthenticatedUserId();
        return jdbcTemplate.update("""
                UPDATE roadmap_items
                SET status = ?
                WHERE item_id = ? AND roadmap_id IN (
                    SELECT roadmap_id FROM roadmaps WHERE user_id = ?
                )
                """, normalizedStatus, itemId, userId) == 1;
    }

    private int insertRoadmap(
            int userId, CareerDto career, LocalDate startDate, boolean usedFallback) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        String description = usedFallback
                ? "Starter roadmap for " + career.careerName()
                        + ". Career-specific skill mappings are unavailable, so it uses related "
                        + "foundational skills from the current catalog."
                : "Personalized roadmap for " + career.careerName()
                        + " based on the career's required skills.";
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO roadmaps
                        (user_id, roadmap_title, career_path, description,
                         start_date, target_date, status)
                    VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                    """, new String[] { "roadmap_id" });
            statement.setInt(1, userId);
            statement.setString(2, career.careerName() + " Learning Roadmap");
            statement.setString(3, career.careerName());
            statement.setString(4, description);
            statement.setDate(5, Date.valueOf(startDate));
            statement.setDate(6, Date.valueOf(startDate.plusMonths(6)));
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null || key.intValue() <= 0) {
            throw new IllegalStateException("Database did not return the generated roadmap_id");
        }
        return key.intValue();
    }

    private CareerSkillSelection resolveRequiredSkills(CareerDto career) {
        List<SkillOption> mapped = findCatalogSkills(
                CareerService.getRequiredSkillNamesForCareer(career.careerName()));
        if (!mapped.isEmpty()) {
            return new CareerSkillSelection(mapped, false);
        }
        List<SkillOption> fallback = findCatalogSkills(
                CareerService.getFallbackRequiredSkillNamesForCareer(career.careerName()));
        return new CareerSkillSelection(fallback, true);
    }

    private List<SkillOption> findCatalogSkills(List<String> names) {
        if (names.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(names.size(), "?"));
        return jdbcTemplate.query("""
                SELECT skill_id, skill_name, skill_category, description
                FROM skills
                WHERE LOWER(skill_name) IN (%s)
                ORDER BY skill_name, skill_id
                """.formatted(placeholders),
                (rs, rowNum) -> new SkillOption(
                        rs.getInt("skill_id"),
                        rs.getString("skill_name"),
                        rs.getString("skill_category"),
                        rs.getString("description")),
                names.stream().map(name -> name.toLowerCase(java.util.Locale.ROOT)).toArray());
    }

    private int targetIntervalDays(BigDecimal hours) {
        if (hours.compareTo(BigDecimal.ONE) <= 0) {
            return 21;
        }
        if (hours.compareTo(BigDecimal.valueOf(2)) <= 0) {
            return 14;
        }
        if (hours.compareTo(BigDecimal.valueOf(4)) <= 0) {
            return 10;
        }
        return 7;
    }

    private Integer findActiveRoadmapForCareer(int userId, String careerName) {
        List<Integer> roadmaps = jdbcTemplate.query("""
                SELECT roadmap_id
                FROM roadmaps
                WHERE user_id = ? AND status = 'ACTIVE'
                  AND LOWER(career_path) = LOWER(?)
                ORDER BY created_at DESC, roadmap_id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getInt("roadmap_id"), userId, careerName);
        if (roadmaps.isEmpty()) {
            return null;
        }
        Integer itemCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM roadmap_items WHERE roadmap_id = ?",
                Integer.class, roadmaps.get(0));
        return itemCount == null || itemCount == 0 ? null : roadmaps.get(0);
    }

    private Set<String> parseExistingSkillNames(String existingSkills) {
        if (existingSkills == null || existingSkills.isBlank()) {
            return Set.of();
        }
        Set<String> result = new HashSet<>();
        for (String name : existingSkills.split("[,;|\\r\\n]+")) {
            String normalized = normalizeSkillName(name);
            if (!normalized.isBlank()) {
                result.add(normalized);
            }
        }
        return result;
    }

    private String normalizeSkillName(String name) {
        String normalized = name == null ? "" : name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9+#]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
        return switch (normalized) {
            case "cpp", "c plus plus" -> "c++";
            case "js" -> "javascript";
            case "dsa", "data structures" -> "data structures and algorithms";
            default -> normalized;
        };
    }

    private CareerDto getCareer(int careerId) {
        List<CareerDto> careers = jdbcTemplate.query("""
                SELECT career_id, career_name, description
                FROM careers WHERE career_id = ?
                """, (rs, rowNum) -> new CareerDto(
                rs.getInt("career_id"),
                rs.getString("career_name"),
                rs.getString("description")), careerId);
        if (careers.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Career not found");
        }
        return careers.get(0);
    }

    private RoadmapDto getRoadmap(int roadmapId, int userId) {
        List<RoadmapDto> roadmaps = jdbcTemplate.query("""
                SELECT roadmap_id, user_id, roadmap_title, career_path, description,
                       start_date, target_date, status
                FROM roadmaps
                WHERE roadmap_id = ? AND user_id = ?
                """, (rs, rowNum) -> mapRoadmap(rs), roadmapId, userId);
        if (roadmaps.isEmpty()) {
            throw new IllegalStateException("Generated roadmap could not be retrieved");
        }
        return roadmaps.get(0);
    }

    private boolean ownsRoadmap(int userId, int roadmapId) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM roadmaps
                WHERE roadmap_id = ? AND user_id = ?
                """, Integer.class, roadmapId, userId);
        return count != null && count > 0;
    }

    private RoadmapDto mapRoadmap(java.sql.ResultSet rs) throws java.sql.SQLException {
        Date startDate = rs.getDate("start_date");
        Date targetDate = rs.getDate("target_date");
        return new RoadmapDto(
                rs.getInt("roadmap_id"),
                rs.getInt("user_id"),
                rs.getString("roadmap_title"),
                rs.getString("career_path"),
                rs.getString("description"),
                startDate == null ? null : startDate.toLocalDate(),
                targetDate == null ? null : targetDate.toLocalDate(),
                rs.getString("status"));
    }

    private record CareerSkillSelection(List<SkillOption> skills, boolean usedFallback) {
    }

    private record RoadmapProfile(
            int branchId,
            int semesterId,
            BigDecimal dailyStudyHours,
            String existingSkills) {
    }

    private record PlannedSkill(SkillOption skill, RoadmapItemPlanner.Plan plan) {
    }
}
