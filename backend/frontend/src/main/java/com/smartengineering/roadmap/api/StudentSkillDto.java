package com.smartengineering.roadmap.api;

public record StudentSkillDto(
        int skillId,
        String skillName,
        String skillCategory,
        String proficiency,
        String learningStatus) {
}
