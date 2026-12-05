package com.roadmap.api;

public record SkillOption(
        int skillId,
        String skillName,
        String skillCategory,
        String description) {
    @Override
    public String toString() {
        return skillName;
    }
}
