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
        String statusFilter = pendingOnly ? " AND status = 'PENDING'" : "";
        String sql = """
                SELECT item_title, item_description
                FROM roadmap_items
                WHERE roadmap_id = ?
                """ + statusFilter + """
                AND roadmap_id IN (
                    SELECT roadmap_id FROM roadmaps WHERE roadmap_id = ? AND user_id = ?
                )
                ORDER BY sequence_order, item_id
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new RoadmapItem(
                rs.getString("item_title"),
                rs.getString("item_description"),
                null,
                0,
                "MEDIUM"), roadmapId, roadmapId, profile.userId());
    }
}
