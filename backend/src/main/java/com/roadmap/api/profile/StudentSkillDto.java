package com.roadmap.api.profile;

public record StudentSkillDto(
        int skillId,
        String skillName,
        String skillCategory,
        String proficiency,
        String learningStatus) {
}
