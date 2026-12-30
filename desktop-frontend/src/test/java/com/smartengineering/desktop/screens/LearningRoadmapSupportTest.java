package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Roadmap;
import com.smartengineering.desktop.model.SkillNavigationContext;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LearningRoadmapSupportTest {

    @Test
    void createsNavigationContextWithActualStepAndSkillValues() {
        Roadmap.Item item = new Roadmap.Item(
                42,
                "Learn React",
                "Build components",
                3,
                "PENDING",
                null,
                new Roadmap.Skill(
                        15,
                        "React",
                        "Programming",
                        "React skill description"
                )
        );

        SkillNavigationContext context =
                LearningRoadmapSupport.createSkillContext(item);

        assertEquals(42, context.stepId());
        assertEquals(15, context.skillId());
        assertEquals("React", context.skillName());
        assertEquals("Programming", context.category());
        assertEquals("React skill description", context.description());
    }

    @Test
    void usesStepDescriptionWhenSkillDescriptionIsMissing() {
        Roadmap.Item item = new Roadmap.Item(
                42,
                "Learn React",
                "Build components",
                3,
                "PENDING",
                null,
                new Roadmap.Skill(15, "React", "Programming", " ")
        );

        assertEquals(
                "Build components",
                LearningRoadmapSupport.createSkillContext(item).description()
        );
    }

    @Test
    void progressUsesReturnedStepStatusesAndCountsUnknownAsRemaining() {
        Roadmap roadmap = roadmap(5, List.of(
                item(1, "COMPLETED"),
                item(2, "IN_PROGRESS"),
                item(3, "PENDING"),
                item(4, "CUSTOM_STATUS")
        ));

        assertEquals(
                new LearningRoadmapSupport.Progress(1, 3, 4, 25),
                LearningRoadmapSupport.calculateProgress(roadmap)
        );
    }

    @Test
    void emptyOrMissingStepsHaveZeroProgress() {
        assertEquals(
                new LearningRoadmapSupport.Progress(0, 0, 0, 0),
                LearningRoadmapSupport.calculateProgress(roadmap(1, List.of()))
        );
        assertEquals(
                new LearningRoadmapSupport.Progress(0, 0, 0, 0),
                LearningRoadmapSupport.calculateProgress(roadmap(1, null))
        );
    }

    @Test
    void selectsExistingRoadmapOrFallsBackToNewestAvailable() {
        Roadmap older = roadmap(3, List.of());
        Roadmap selected = roadmap(7, List.of());
        Roadmap newest = roadmap(9, List.of());

        assertEquals(
                selected,
                LearningRoadmapSupport.selectRoadmap(
                        List.of(older, selected, newest),
                        7
                )
        );
        assertEquals(
                newest,
                LearningRoadmapSupport.selectRoadmap(
                        List.of(older, selected, newest),
                        null
                )
        );
        assertNull(LearningRoadmapSupport.selectRoadmap(List.of(), null));
    }

    @Test
    void ordersStepsAndKeepsActualStatusMeaningForDisplay() {
        Roadmap roadmap = roadmap(1, List.of(
                item(3, "PENDING"),
                item(1, "COMPLETED"),
                item(2, "IN_PROGRESS")
        ));

        assertEquals(
                List.of(1, 2, 3),
                LearningRoadmapSupport.orderedItems(roadmap).stream()
                        .map(Roadmap.Item::sequenceOrder)
                        .toList()
        );
        assertEquals("IN PROGRESS",
                LearningRoadmapSupport.displayStatus("IN_PROGRESS"));
        assertEquals(
                "roadmap-step-status-completed",
                LearningRoadmapSupport.statusStyleClass("COMPLETED")
        );
        assertEquals(
                "roadmap-step-status-active",
                LearningRoadmapSupport.statusStyleClass("IN_PROGRESS")
        );
        assertEquals(
                "roadmap-step-status-pending",
                LearningRoadmapSupport.statusStyleClass("PENDING")
        );
        assertEquals(
                "roadmap-step-status-unknown",
                LearningRoadmapSupport.statusStyleClass("CUSTOM_STATUS")
        );
    }

    private Roadmap roadmap(int id, List<Roadmap.Item> items) {
        return new Roadmap(
                id,
                "Roadmap " + id,
                "Software Engineer",
                "Roadmap description",
                null,
                null,
                "ACTIVE",
                items
        );
    }

    private Roadmap.Item item(int sequence, String status) {
        return new Roadmap.Item(
                "Step " + sequence,
                "Description " + sequence,
                sequence,
                status,
                null,
                null
        );
    }
}
