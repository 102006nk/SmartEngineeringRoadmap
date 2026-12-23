package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.LearningResource;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class LearningResourcesSupport {

    private LearningResourcesSupport() {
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
        String type = normalize(resource.resourceType());
        String content = normalize(resource.resourceTitle()) + " "
                + normalize(resource.description());

        if (type.contains("course")) {
            return Category.ONLINE_COURSES;
        }
        if (type.contains("documentation")
                || type.equals("docs")
                || type.equals("pdf")
                || type.equals("document")) {
            return Category.DOCUMENTATION;
        }
        if (type.contains("book")
                || containsAny(content, "book", "books", "article",
                        "articles", "journal")) {
            return Category.BOOKS_ARTICLES;
        }
        if (type.contains("video")) {
            return Category.VIDEO_LECTURES;
        }
        if (isPractice(resource)) {
            return Category.PRACTICE_MATERIALS;
        }
        if (isTutorial(resource)) {
            return Category.TUTORIALS;
        }
        return Category.ALL_RESOURCES;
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
        return switch (category) {
            case ALL_RESOURCES -> true;
            case VIDEO_LECTURES -> isType(resource, "video")
                    || isType(resource, "video lecture");
            case ONLINE_COURSES -> isType(resource, "course")
                    || isType(resource, "online course");
            case DOCUMENTATION -> isType(resource, "documentation")
                    || isType(resource, "docs")
                    || isType(resource, "pdf")
                    || isType(resource, "document");
            case TUTORIALS -> isTutorial(resource);
            case BOOKS_ARTICLES -> isType(resource, "book")
                    || containsAny(resourceText(resource),
                            "book", "books", "article", "articles", "journal");
            case PRACTICE_MATERIALS -> isPractice(resource);
        };
    }

    private static boolean isTutorial(LearningResource resource) {
        return isType(resource, "tutorial")
                || containsAny(resourceText(resource),
                        "tutorial", "tutorials", "walkthrough", "how to");
    }

    private static boolean isPractice(LearningResource resource) {
        return isType(resource, "practice")
                || containsAny(resourceText(resource),
                        "practice", "exercise", "exercises", "problem set",
                        "problem sets", "coding challenge", "coding challenges",
                        "quiz", "quizzes");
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
        VIDEO_LECTURES("▶", "Video Lectures"),
        ONLINE_COURSES("♟", "Online Courses"),
        DOCUMENTATION("▤", "Documentation"),
        TUTORIALS("</>", "Tutorials"),
        BOOKS_ARTICLES("▣", "Books & Articles"),
        PRACTICE_MATERIALS("✎", "Practice Materials");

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
