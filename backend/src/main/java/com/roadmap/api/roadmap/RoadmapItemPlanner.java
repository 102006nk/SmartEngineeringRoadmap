package com.roadmap.api.roadmap;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.roadmap.api.reference.SkillOption;
import com.roadmap.model.Subject;

@Service
@org.springframework.context.annotation.Profile("roadmap")
public class RoadmapItemPlanner {
    private static final Set<String> COMMON_WORDS = Set.of(
            "a", "an", "and", "for", "from", "in", "of", "on", "the", "to", "with",
            "engineering", "fundamentals", "introduction", "systems", "system");

    public Plan plan(SkillOption skill, List<Subject> subjects) {
        if (subjects == null || subjects.isEmpty()) {
            throw new IllegalArgumentException("At least one branch-semester subject is required");
        }

        Subject selected = subjects.stream()
                .sorted(Comparator
                        .comparingInt((Subject subject) -> relevance(skill, subject)).reversed()
                        .thenComparing(
                                subject -> subject.getCredits() == null
                                        ? BigDecimal.ZERO : subject.getCredits(),
                                Comparator.reverseOrder())
                        .thenComparingInt(Subject::getSubjectId))
                .findFirst()
                .orElseThrow();
        boolean usedFallback = relevance(skill, selected) == 0;
        return new Plan(
                selected.getSubjectId(),
                selected.getSubjectName(),
                estimateMinutes(selected.getCredits()),
                usedFallback);
    }

    private int relevance(SkillOption skill, Subject subject) {
        if (skill == null) {
            return 0;
        }
        Set<String> skillName = terms(skill.skillName());
        Set<String> skillDescription = terms(skill.description());
        Set<String> category = categoryTerms(skill.skillCategory());
        Set<String> subjectName = terms(subject.getSubjectName());
        Set<String> subjectDescription = terms(subject.getDescription());
        return overlap(skillName, subjectName) * 5
                + overlap(skillName, subjectDescription) * 2
                + overlap(skillDescription, subjectName) * 2
                + overlap(skillDescription, subjectDescription)
                + overlap(category, subjectName) * 3
                + overlap(category, subjectDescription);
    }

    private Set<String> categoryTerms(String category) {
        Set<String> terms = terms(category);
        String normalized = category == null
                ? "" : category.toLowerCase(Locale.ROOT);
        if (normalized.contains("program")) {
            terms.addAll(Set.of("programming", "software", "coding"));
        }
        if (normalized.contains("database")) {
            terms.addAll(Set.of("database", "sql", "query"));
        }
        if (normalized.contains("computer science")) {
            terms.addAll(Set.of("algorithm", "data", "computer", "programming"));
        }
        if (normalized.contains("web")) {
            terms.addAll(Set.of("web", "frontend", "interface"));
        }
        if (normalized.contains("ai") || normalized.contains("machine learning")) {
            terms.addAll(Set.of("artificial", "intelligence", "machine", "learning"));
        }
        return terms;
    }

    private Set<String> terms(String value) {
        Set<String> result = new HashSet<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String term : value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9+#]+", " ")
                .trim()
                .split("\\s+")) {
            if (term.length() > 1 && !COMMON_WORDS.contains(term)) {
                result.add(term);
            }
        }
        return result;
    }

    private int overlap(Set<String> first, Set<String> second) {
        return (int) first.stream().filter(second::contains).count();
    }

    private int estimateMinutes(BigDecimal credits) {
        if (credits == null || credits.compareTo(BigDecimal.ZERO) <= 0) {
            return 180;
        }
        int estimate = credits.multiply(BigDecimal.valueOf(45))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
        return Math.max(90, Math.min(360, estimate));
    }

    public record Plan(int subjectId, String subjectName, int estimatedMinutes, boolean usedFallback) {
    }
}
