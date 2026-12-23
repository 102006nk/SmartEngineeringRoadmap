package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.StudentProfileApiService.StudentSkill;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MyProgressSupportTest {

    @Test
    void ranksTrackedSkillsByTheirRecordedProficiencyWithoutPercentages() {
        assertEquals(
                List.of("Architecture", "Java", "Testing", "Algorithms"),
                MyProgressSupport.topSkills(List.of(
                                skill("Java", "INTERMEDIATE", "LEARNING"),
                                skill("Algorithms", "BEGINNER", "NOT_STARTED"),
                                skill("Testing", "INTERMEDIATE", "COMPLETED"),
                                skill("Architecture", "ADVANCED", "LEARNING"),
                                skill("Cloud", "BEGINNER", "NOT_STARTED")
                        )).stream()
                        .map(StudentSkill::skillName)
                        .toList()
        );
    }

    @Test
    void mapsOnlyRecordedSkillCategoriesAndStatuses() {
        assertEquals("Advanced",
                MyProgressSupport.displayProficiency("advanced"));
        assertEquals("Not recorded",
                MyProgressSupport.displayProficiency("EXPERT"));
        assertEquals("Not started",
                MyProgressSupport.displayLearningStatus("NOT_STARTED"));
        assertEquals("Completed",
                MyProgressSupport.displayLearningStatus("COMPLETED"));
    }

    @Test
    void emptySkillsRemainEmpty() {
        assertEquals(List.of(), MyProgressSupport.topSkills(List.of()));
    }

    private StudentSkill skill(
            String name,
            String proficiency,
            String learningStatus) {
        return new StudentSkill(1, name, "Technical", proficiency, learningStatus);
    }
}
