package com.roadmap.integration;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class JdbcRoadmapService implements RoadmapService {
    private final JdbcTemplate jdbcTemplate;
    private final StudentProfileService studentProfileService;

    public JdbcRoadmapService(JdbcTemplate jdbcTemplate, StudentProfileService studentProfileService) {
        this.jdbcTemplate = jdbcTemplate;
        this.studentProfileService = studentProfileService;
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
        String statusFilter = pendingOnly ? " AND ri.status = 'PENDING'\n" : "";
        String sql = """
                SELECT ri.item_title, ri.item_description, ri.subject_id,
                       ri.estimated_minutes
                FROM roadmap_items ri
                WHERE ri.roadmap_id = ?
                """ + statusFilter + """
                AND ri.roadmap_id IN (
                    SELECT roadmap_id FROM roadmaps WHERE roadmap_id = ? AND user_id = ?
                )
                ORDER BY ri.sequence_order, ri.item_id
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new RoadmapItem(
                rs.getString("item_title"),
                rs.getString("item_description"),
                rs.getObject("subject_id", Integer.class),
                rs.getObject("estimated_minutes", Integer.class) == null
                        ? 0 : rs.getInt("estimated_minutes"),
                "MEDIUM"), roadmapId, roadmapId, profile.userId());
    }
}
