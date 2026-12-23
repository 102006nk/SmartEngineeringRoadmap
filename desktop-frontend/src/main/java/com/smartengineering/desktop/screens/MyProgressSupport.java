package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.StudentProfileApiService.StudentSkill;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

final class MyProgressSupport {

    private MyProgressSupport() {
    }

    static List<StudentSkill> topSkills(List<StudentSkill> skills) {
        return orderedSkills(skills).stream()
                .limit(4)
                .toList();
    }

    static List<StudentSkill> orderedSkills(List<StudentSkill> skills) {
        List<StudentSkill> validatedSkills = List.copyOf(
                Objects.requireNonNull(skills, "skills")
        );
        return validatedSkills.stream()
                .sorted(
                        Comparator.comparingInt(
                                        (StudentSkill skill) ->
                                                proficiencyRank(skill.proficiency())
                                )
                                .reversed()
                                .thenComparing(
                                        StudentSkill::skillName,
                                        String.CASE_INSENSITIVE_ORDER
                                )
                )
                .toList();
    }

    static String displayProficiency(String proficiency) {
        return switch (normalized(proficiency)) {
            case "BEGINNER" -> "Beginner";
            case "INTERMEDIATE" -> "Intermediate";
            case "ADVANCED" -> "Advanced";
            default -> "Not recorded";
        };
    }

    static String displayLearningStatus(String learningStatus) {
        return switch (normalized(learningStatus)) {
            case "NOT_STARTED" -> "Not started";
            case "LEARNING" -> "Learning";
            case "COMPLETED" -> "Completed";
            default -> "Not recorded";
        };
    }

    private static int proficiencyRank(String proficiency) {
        return switch (normalized(proficiency)) {
            case "BEGINNER" -> 1;
            case "INTERMEDIATE" -> 2;
            case "ADVANCED" -> 3;
            default -> 0;
        };
    }

    private static String normalized(String value) {
        return value == null
                ? ""
                : value.trim().toUpperCase(Locale.ROOT);
    }
}
