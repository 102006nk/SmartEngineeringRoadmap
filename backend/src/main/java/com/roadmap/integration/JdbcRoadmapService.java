package com.roadmap.integration;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.roadmap.api.reference.SkillOption;
import com.roadmap.api.roadmap.RoadmapItemPlanner;
import com.roadmap.model.Subject;

@Service
@org.springframework.context.annotation.Profile("roadmap")
public class JdbcRoadmapService implements RoadmapService {
    private final JdbcTemplate jdbcTemplate;
    private final StudentProfileService studentProfileService;
    private final RoadmapItemPlanner itemPlanner;

    public JdbcRoadmapService(
            JdbcTemplate jdbcTemplate,
            StudentProfileService studentProfileService,
            RoadmapItemPlanner itemPlanner) {
        this.jdbcTemplate = jdbcTemplate;
        this.studentProfileService = studentProfileService;
        this.itemPlanner = itemPlanner;
    }

    @Override
    public Integer getActiveRoadmap() {
        StudentProfile profile = studentProfileService.getStudentProfile();
        if (profile == null) {
            return null;
        }
        List<Integer> roadmapIds = jdbcTemplate.query("""
                SELECT roadmap_id
                FROM roadmaps
                WHERE user_id = ? AND status = 'ACTIVE'
                ORDER BY roadmap_id DESC
                LIMIT 1
                """, (rs, rowNum) -> rs.getInt("roadmap_id"), profile.userId());
        return roadmapIds.isEmpty() ? null : roadmapIds.get(0);
    }

    @Override
    public List<RoadmapItem> getPendingRoadmapItems() {
        Integer roadmapId = getActiveRoadmap();
        if (roadmapId == null) {
            return List.of();
        }
        return getRoadmapItems(roadmapId, true);
    }

    @Override
    public List<RoadmapItem> getRoadmapItemsByRoadmapId(int roadmapId) {
        return getRoadmapItems(roadmapId, false);
    }

    private List<RoadmapItem> getRoadmapItems(int roadmapId, boolean pendingOnly) {
        StudentProfile profile = studentProfileService.getStudentProfile();
        if (profile == null) {
            return List.of();
        }
        String statusFilter = pendingOnly
                ? " AND ri.status IN ('PENDING', 'IN_PROGRESS')\n" : "";
        String sql = """
                SELECT ri.item_id, ri.skill_id, s.skill_name, s.skill_category,
                       s.description AS skill_description, ri.item_title, ri.item_description,
                       ri.subject_id, ri.estimated_minutes, ri.status
                FROM roadmap_items ri
                LEFT JOIN skills s ON s.skill_id = ri.skill_id
                WHERE ri.roadmap_id = ?
                """ + statusFilter + """
                AND ri.roadmap_id IN (
                    SELECT roadmap_id FROM roadmaps WHERE roadmap_id = ? AND user_id = ?
                )
                ORDER BY ri.sequence_order, ri.item_id
                """;
        List<RoadmapItem> items = jdbcTemplate.query(sql, (rs, rowNum) -> new RoadmapItem(
                rs.getInt("item_id"),
                rs.getObject("skill_id", Integer.class),
                rs.getString("item_title"),
                rs.getString("item_description"),
                rs.getObject("subject_id", Integer.class),
                rs.getObject("estimated_minutes", Integer.class) == null
                        ? 0 : rs.getInt("estimated_minutes"),
                rs.getString("status"),
                "MEDIUM"), roadmapId, roadmapId, profile.userId());
        if (!pendingOnly || profile.branchId() == null || profile.semesterId() == null) {
            return items;
        }

        List<Subject> subjects = studentProfileService.getStudentSubjects();
        if (subjects.isEmpty()) {
            return items;
        }
        return items.stream().map(item -> {
            if (item.subjectId() != null && item.estimatedMinutes() > 0) {
                return item;
            }
            SkillOption skill = loadSkill(item);
            RoadmapItemPlanner.Plan plan = itemPlanner.plan(skill, subjects);
            jdbcTemplate.update("""
                    UPDATE roadmap_items
                    SET subject_id = ?, estimated_minutes = ?
                    WHERE item_id = ? AND roadmap_id = ?
                      AND (subject_id IS NULL OR estimated_minutes IS NULL)
                    """, plan.subjectId(), plan.estimatedMinutes(), item.itemId(), roadmapId);
            return new RoadmapItem(
                    item.itemId(), item.skillId(), item.title(), item.description(),
                    plan.subjectId(), plan.estimatedMinutes(), item.status(), item.priority());
        }).toList();
    }

    private SkillOption loadSkill(RoadmapItem item) {
        if (item.skillId() == null) {
            return new SkillOption(0, item.title(), null, item.description());
        }
        List<SkillOption> skills = jdbcTemplate.query("""
                SELECT skill_id, skill_name, skill_category, description
                FROM skills WHERE skill_id = ?
                """, (rs, rowNum) -> new SkillOption(
                rs.getInt("skill_id"),
                rs.getString("skill_name"),
                rs.getString("skill_category"),
                rs.getString("description")), item.skillId());
        return skills.isEmpty()
                ? new SkillOption(item.skillId(), item.title(), null, item.description())
                : skills.get(0);
    }
}
