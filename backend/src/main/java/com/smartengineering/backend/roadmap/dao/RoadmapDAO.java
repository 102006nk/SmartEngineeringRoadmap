package com.smartengineering.backend.roadmap.dao;

import com.smartengineering.backend.roadmap.model.RoadmapResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@org.springframework.context.annotation.Profile("!roadmap")
public class RoadmapDAO {

    private static final String FIND_ROADMAPS_FOR_USER = """
            SELECT roadmap_id, roadmap_title, career_path, description,
                   start_date, target_date, status
            FROM roadmaps
            WHERE user_id = ?
            ORDER BY roadmap_id
            """;

    private static final String FIND_ITEMS_FOR_USER = """
            SELECT ri.roadmap_id, ri.item_id AS roadmap_item_id, ri.item_title,
                   ri.item_description,
                   ri.sequence_order, ri.status, ri.target_date,
                   s.skill_id, s.skill_name, s.skill_category,
                   s.description AS skill_description
            FROM roadmap_items ri
            INNER JOIN roadmaps r
                ON ri.roadmap_id = r.roadmap_id
            LEFT JOIN skills s
                ON ri.skill_id = s.skill_id
            WHERE r.user_id = ?
            ORDER BY ri.roadmap_id, ri.sequence_order
            """;

    private final JdbcTemplate jdbcTemplate;

    public RoadmapDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<RoadmapResponse> findByUserId(long userId) {
        List<RoadmapRow> roadmapRows = jdbcTemplate.query(
                FIND_ROADMAPS_FOR_USER,
                (resultSet, rowNumber) -> new RoadmapRow(
                        resultSet.getInt("roadmap_id"),
                        resultSet.getString("roadmap_title"),
                        resultSet.getString("career_path"),
                        resultSet.getString("description"),
                        resultSet.getString("start_date"),
                        resultSet.getString("target_date"),
                        resultSet.getString("status")
                ),
                userId
        );

        List<RoadmapItemRow> itemRows = jdbcTemplate.query(
                FIND_ITEMS_FOR_USER,
                (resultSet, rowNumber) -> {
                    int skillId = resultSet.getInt("skill_id");
                    RoadmapResponse.Skill skill = resultSet.wasNull()
                            ? null
                            : new RoadmapResponse.Skill(
                                    skillId,
                                    resultSet.getString("skill_name"),
                                    resultSet.getString("skill_category"),
                                    resultSet.getString("skill_description")
                            );

                    return new RoadmapItemRow(
                            resultSet.getInt("roadmap_id"),
                            new RoadmapResponse.Item(
                                    resultSet.getInt("roadmap_item_id"),
                                    resultSet.getString("item_title"),
                                    resultSet.getString("item_description"),
                                    resultSet.getInt("sequence_order"),
                                    resultSet.getString("status"),
                                    resultSet.getString("target_date"),
                                    skill
                            )
                    );
                },
                userId
        );

        Map<Integer, List<RoadmapResponse.Item>> itemsByRoadmap =
                new HashMap<>();
        for (RoadmapItemRow itemRow : itemRows) {
            itemsByRoadmap
                    .computeIfAbsent(
                            itemRow.roadmapId(),
                            ignored -> new ArrayList<>()
                    )
                    .add(itemRow.item());
        }

        return roadmapRows.stream()
                .map(roadmap -> new RoadmapResponse(
                        roadmap.roadmapId(),
                        roadmap.roadmapTitle(),
                        roadmap.careerPath(),
                        roadmap.description(),
                        roadmap.startDate(),
                        roadmap.targetDate(),
                        roadmap.status(),
                        List.copyOf(itemsByRoadmap.getOrDefault(
                                roadmap.roadmapId(),
                                List.of()
                        ))
                ))
                .toList();
    }

    private record RoadmapRow(
            int roadmapId,
            String roadmapTitle,
            String careerPath,
            String description,
            String startDate,
            String targetDate,
            String status
    ) {
    }

    private record RoadmapItemRow(
            int roadmapId,
            RoadmapResponse.Item item
    ) {
    }
}
