package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.model.SkillNavigationContext;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class LearningResourcesSupport {

    private LearningResourcesSupport() {
    }

    static SkillMatch matchSkill(
            List<LearningResource> resources,
            SkillNavigationContext context) {
        if (resources == null || context == null) {
            return new SkillMatch(List.of(), List.of());
        }
        String name = normalizeSkill(context.skillName());
        String code = normalizeSkill(context.skillCode());
        String category = normalizeSkill(context.category());
        List<LearningResource> exact = resources.stream()
                .filter(resource -> resource != null)
                .filter(resource -> matchesExactSkill(
                        resource, context, name, code))
                .toList();
        List<LearningResource> alternatives = resources.stream()
                .filter(resource -> resource != null)
                .filter(resource -> !exact.contains(resource))
                .filter(resource -> matchesAlternativeSkill(
                        resource, name, code, category))
                .toList();
        return new SkillMatch(exact, alternatives);
    }

    private static boolean matchesExactSkill(
            LearningResource resource,
            SkillNavigationContext context,
            String name,
            String code) {
        if (context.hasSkillId()
                && resource.skillId() != null
                && resource.skillId() == context.skillId()) {
            return true;
        }
        if (!name.isEmpty()
                && name.equals(normalizeSkill(resource.skillName()))) {
            return true;
        }
        return !code.isEmpty()
                && (code.equals(normalizeSkill(resource.skillCode()))
                || code.equals(normalizeSkill(resource.subjectCode())));
    }

    private static boolean matchesAlternativeSkill(
            LearningResource resource,
            String name,
            String code,
            String category) {
        String resourceText = normalizeSkill(
                resource.resourceTitle() + " " + resource.description()
        );
        if (!name.isEmpty()
                && (resourceText.contains(name)
                || normalizeSkill(resource.skillName()).contains(name)
                || normalizeSkill(resource.subjectName()).contains(name))) {
            return true;
        }
        if (!code.isEmpty()
                && (normalizeSkill(resource.skillCode()).contains(code)
                || normalizeSkill(resource.subjectCode()).contains(code))) {
            return true;
        }
        return !category.isEmpty()
                && (normalizeSkill(resource.skillCategory()).equals(category)
                || normalizeSkill(resource.subjectName()).equals(category));
    }

    private static String normalizeSkill(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "");
    }

    static List<LearningResource> filterResources(
            List<LearningResource> resources,
            Category category,
            String searchText) {
        Category selectedCategory = category == null
                ? Category.ALL_RESOURCES
                : category;
        String query = normalize(searchText);
        if (resources == null) {
            return List.of();
        }
        return resources.stream()
                .filter(resource -> resource != null)
                .filter(resource -> matchesCategory(resource, selectedCategory))
                .filter(resource -> query.isEmpty()
                        || normalize(resource.resourceTitle()).contains(query)
                        || normalize(resource.description()).contains(query))
                .toList();
    }

    static List<LearningResource> sortResources(
            List<LearningResource> resources,
            SortOrder sortOrder) {
        if (resources == null) {
            return List.of();
        }
        SortOrder selectedOrder = sortOrder == null
                ? SortOrder.DEFAULT
                : sortOrder;
        List<LearningResource> nonNullResources = resources.stream()
                .filter(resource -> resource != null)
                .toList();
        Comparator<LearningResource> comparator =
                Comparator.comparing(resource ->
                        normalize(resource.resourceTitle()));
        return switch (selectedOrder) {
            case DEFAULT -> nonNullResources;
            case TITLE_ASC -> nonNullResources.stream()
                    .sorted(comparator)
                    .toList();
            case TITLE_DESC -> nonNullResources.stream()
                    .sorted(comparator.reversed())
                    .toList();
        };
    }

    static SummaryCounts countResources(List<LearningResource> resources) {
        if (resources == null) {
            return new SummaryCounts(0, 0, 0, 0);
        }
        int videos = 0;
        int courses = 0;
        int documents = 0;
        int books = 0;

        for (LearningResource resource : resources) {
            if (resource == null) {
                continue;
            }
            String type = normalize(resource.resourceType());
            if (type.equals("video") || type.equals("video lecture")) {
                videos++;
            } else if (type.equals("course") || type.equals("online course")) {
                courses++;
            } else if (type.equals("pdf")
                    || type.equals("documentation")
                    || type.equals("document")) {
                documents++;
            } else if (type.equals("book")) {
                books++;
            }
        }
        return new SummaryCounts(videos, courses, documents, books);
    }

    static Category categoryOf(LearningResource resource) {
        if (resource == null) {
            return Category.OTHERS;
        }
        String type = normalize(resource.resourceType());
        String content = normalize(resource.resourceTitle()) + " "
                + normalize(resource.description());

        if (type.contains("video")) {
            return Category.VIDEOS;
        }
        if (isEbook(type, content)) {
            return Category.EBOOKS;
        }
        if (isNotes(type, content)) {
            return Category.NOTES;
        }
        if (isPractice(resource)) {
            return Category.PRACTICE_SITES;
        }
        if (isTool(resource)) {
            return Category.TOOLS;
        }
        return Category.OTHERS;
    }

    static String displayStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Not available";
        }
        return status.trim()
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("\\s+", " ");
    }

    private static boolean matchesCategory(
            LearningResource resource,
            Category category) {
        return category == Category.ALL_RESOURCES
                || categoryOf(resource) == category;
    }

    private static boolean isEbook(String type, String content) {
        return type.contains("ebook")
                || type.contains("e-book")
                || type.equals("book")
                || type.equals("books")
                || containsAny(content,
                        "ebook", "e-book", "book", "books", "article",
                        "articles", "journal");
    }

    private static boolean isNotes(String type, String content) {
        return type.equals("note")
                || type.equals("notes")
                || type.equals("pdf")
                || type.equals("document")
                || type.equals("documentation")
                || type.equals("doc")
                || type.equals("docs")
                || containsAny(content,
                        "notes", "note", "documentation", "document",
                        "handout", "reference guide");
    }

    private static boolean isPractice(LearningResource resource) {
        return isType(resource, "practice")
                || containsAny(resourceText(resource),
                        "practice", "exercise", "exercises", "problem set",
                        "problem sets", "coding challenge", "coding challenges",
                        "quiz", "quizzes");
    }

    private static boolean isTool(LearningResource resource) {
        return isType(resource, "tool")
                || isType(resource, "tools")
                || containsAny(resourceText(resource),
                        "tool", "tools", "software", "calculator", "ide",
                        "cad", "simulation");
    }

    private static boolean isType(
            LearningResource resource,
            String expectedType) {
        return normalize(resource.resourceType()).equals(expectedType);
    }

    private static String resourceText(LearningResource resource) {
        return normalize(resource.resourceTitle()) + " "
                + normalize(resource.description());
    }

    private static boolean containsAny(String text, String... phrases) {
        for (String phrase : phrases) {
            if ((" " + text + " ").contains(" " + phrase + " ")) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    enum Category {
        ALL_RESOURCES("▦", "All Resources"),
        NOTES("▤", "Notes"),
        VIDEOS("▶", "Videos"),
        EBOOKS("▣", "E-Books"),
        PRACTICE_SITES("✎", "Practice Sites"),
        TOOLS("⚒", "Tools"),
        OTHERS("•••", "Others");

        private final String icon;
        private final String label;

        Category(String icon, String label) {
            this.icon = icon;
            this.label = label;
        }

        String icon() {
            return icon;
        }

        String label() {
            return label;
        }
    }

    record SkillMatch(
            List<LearningResource> exact,
            List<LearningResource> alternatives) {
    }

    enum SortOrder {
        DEFAULT("Default order"),
        TITLE_ASC("Title: A-Z"),
        TITLE_DESC("Title: Z-A");

        private final String label;

        SortOrder(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    record SummaryCounts(int videos, int courses, int documents, int books) {
    }
}
