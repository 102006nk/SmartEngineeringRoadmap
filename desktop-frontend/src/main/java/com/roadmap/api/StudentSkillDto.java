package com.roadmap.api;

public record StudentSkillDto(
        int skillId,
        String skillName,
        String skillCategory,
        String proficiency,
        String learningStatus) {
    @Override
    public String toString() {
        return skillName + " (" + proficiency + ", " + learningStatus + ")";
    }
}
