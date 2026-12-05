package com.roadmap.api.roadmap;

import java.sql.Date;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.api.career.CareerDto;
import com.roadmap.api.reference.SkillOption;
import com.roadmap.security.AuthenticatedUserIdProvider;
import com.roadmap.service.CareerService;

@Service
public class CareerRoadmapApiService {
    private final JdbcTemplate jdbcTemplate;
    private final AuthenticatedUserIdProvider userIdProvider;

    public CareerRoadmapApiService(
            JdbcTemplate jdbcTemplate,
            AuthenticatedUserIdProvider userIdProvider) {
        this.jdbcTemplate = jdbcTemplate;
        this.userIdProvider = userIdProvider;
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
        Integer profileCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM student_profiles WHERE user_id = ?",
                Integer.class, userId);
        if (profileCount == null || profileCount == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Complete your student profile before generating a roadmap");
        }
        CareerSkillSelection selection = resolveRequiredSkills(career);
        List<SkillOption> skills = new java.util.ArrayList<>(selection.skills());
        List<Integer> completedSkillIds = jdbcTemplate.query("""
                SELECT skill_id
                FROM student_skills
                WHERE user_id = ?
                  AND (learning_status = 'COMPLETED' OR proficiency = 'ADVANCED')
                """, (rs, rowNum) -> rs.getInt("skill_id"), userId);
        skills.removeIf(skill -> completedSkillIds.contains(skill.skillId()));
        if (skills.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No remaining catalog skills are mapped to this career");
        }

        jdbcTemplate.update(
                "UPDATE roadmaps SET status = 'PAUSED' WHERE user_id = ? AND status = 'ACTIVE'",
                userId);
        LocalDate startDate = LocalDate.now();
        int roadmapId = insertRoadmap(userId, career, startDate, selection.usedFallback());
        int intervalDays = targetIntervalDays(userId);
        int sequence = 1;
        for (SkillOption skill : skills) {
            String description = "Develop the skill: " + skill.skillName()
                    + (skill.description() == null || skill.description().isBlank()
                    ? "." : ". " + skill.description());
            jdbcTemplate.update("""
                    INSERT INTO roadmap_items
                        (roadmap_id, skill_id, item_title, item_description,
                         sequence_order, status, target_date)
                    VALUES (?, ?, ?, ?, ?, 'PENDING', ?)
                    """,
                    roadmapId,
                    skill.skillId(),
                    "Learn " + skill.skillName(),
                    description,
                    sequence,
                    Date.valueOf(startDate.plusDays((long) sequence * intervalDays)));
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

    private int targetIntervalDays(int userId) {
        BigDecimal hours = jdbcTemplate.queryForObject("""
                SELECT daily_study_hours
                FROM student_profiles
                WHERE user_id = ?
                """, BigDecimal.class, userId);
        if (hours == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Set daily study hours in your profile before generating a roadmap");
        }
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
}
