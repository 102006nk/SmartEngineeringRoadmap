package com.smartengineering.desktop.model;

public record SkillNavigationContext(
        int stepId,
        int skillId,
        String skillName,
        String skillCode,
        String category,
        String description
) {
    public boolean hasSkillId() {
        return skillId > 0;
    }

    public boolean hasSkillName() {
        return skillName != null && !skillName.isBlank();
    }
}
