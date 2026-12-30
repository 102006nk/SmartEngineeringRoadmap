package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Roadmap;
import com.smartengineering.desktop.model.SkillNavigationContext;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

final class LearningRoadmapSupport {

    private LearningRoadmapSupport() {
    }

    static List<Roadmap.Item> orderedItems(Roadmap roadmap) {
        if (roadmap == null || roadmap.items() == null) {
            return List.of();
        }
        return roadmap.items().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(Roadmap.Item::sequenceOrder))
                .toList();
    }

    static Progress calculateProgress(Roadmap roadmap) {
        List<Roadmap.Item> items = orderedItems(roadmap);
        int completed = (int) items.stream()
                .filter(item -> isCompleted(item.status()))
                .count();
        int total = items.size();
        int remaining = total - completed;
        int percentage = total == 0
                ? 0
                : Math.round(completed * 100.0f / total);
        return new Progress(completed, remaining, total, percentage);
    }

    static SkillNavigationContext createSkillContext(Roadmap.Item item) {
        if (item == null) {
            return new SkillNavigationContext(
                    0, 0, null, null, null, null
            );
        }
        Roadmap.Skill skill = item.skill();
        return new SkillNavigationContext(
                item.itemId(),
                skill == null ? 0 : skill.skillId(),
                skill == null ? null : skill.skillName(),
                null,
                skill == null ? null : skill.skillCategory(),
                skill != null && skill.description() != null
                        && !skill.description().isBlank()
                        ? skill.description()
                        : item.itemDescription()
        );
    }

    static Roadmap selectRoadmap(
            List<Roadmap> roadmaps,
            Integer selectedRoadmapId) {
        if (roadmaps == null || roadmaps.isEmpty()) {
            return null;
        }
        if (selectedRoadmapId != null) {
            Roadmap selected = roadmaps.stream()
                    .filter(Objects::nonNull)
                    .filter(roadmap -> roadmap.roadmapId() == selectedRoadmapId)
                    .findFirst()
                    .orElse(null);
            if (selected != null) {
                return selected;
            }
        }
        return roadmaps.stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparingInt(Roadmap::roadmapId))
                .orElse(null);
    }

    static String displayStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Unknown";
        }
        return status.trim()
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("\\s+", " ");
    }

    static String statusStyleClass(String status) {
        String normalized = displayStatus(status)
                .toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "COMPLETED" -> "roadmap-step-status-completed";
            case "IN PROGRESS", "ACTIVE" -> "roadmap-step-status-active";
            case "PENDING", "UPCOMING", "NOT STARTED" ->
                    "roadmap-step-status-pending";
            default -> "roadmap-step-status-unknown";
        };
    }

    private static boolean isCompleted(String status) {
        return status != null
                && "COMPLETED".equals(
                        status.trim().replace('-', '_')
                                .toUpperCase(Locale.ROOT)
                );
    }

    record Progress(
            int completed,
            int remaining,
            int total,
            int percentage) {
    }
}
