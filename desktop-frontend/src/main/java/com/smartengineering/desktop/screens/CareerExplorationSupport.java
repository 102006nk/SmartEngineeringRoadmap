package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Career;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class CareerExplorationSupport {

    private static final List<QuizQuestion> QUIZ_QUESTIONS = List.of(
            question("Which problems interest you most?",
                    answer("Creating software and digital products",
                            categories(Category.SOFTWARE_ENGINEERING,
                                    Category.WEB_APP_DEVELOPMENT),
                            "software", "programming", "apps", "digital products"),
                    answer("Finding patterns in data and intelligent systems",
                            categories(Category.DATA_SCIENCE_AI_ML,
                                    Category.EMERGING_TECHNOLOGIES),
                            "data", "analytics", "artificial intelligence",
                            "machine learning"),
                    answer("Keeping computers, networks, and information secure",
                            categories(Category.CYBERSECURITY),
                            "cybersecurity", "security", "networks",
                            "information security"),
                    answer("Designing electronics and connected devices",
                            categories(Category.ELECTRONICS_COMMUNICATION,
                                    Category.ELECTRICAL_ENGINEERING),
                            "electronics", "circuits", "hardware",
                            "communication"),
                    answer("Improving machines, structures, or transport",
                            categories(Category.MECHANICAL_ENGINEERING,
                                    Category.CIVIL_ENGINEERING,
                                    Category.AEROSPACE_AERONAUTICAL),
                            "mechanical", "structures", "construction",
                            "aerospace", "transport")),
            question("What kind of work would you most enjoy?",
                    answer("Building and improving applications",
                            categories(Category.SOFTWARE_ENGINEERING,
                                    Category.WEB_APP_DEVELOPMENT),
                            "developer", "software", "web", "applications"),
                    answer("Analyzing information to make predictions",
                            categories(Category.DATA_SCIENCE_AI_ML),
                            "data", "scientist", "analytics", "machine learning"),
                    answer("Testing systems and preventing security risks",
                            categories(Category.CYBERSECURITY),
                            "security", "cyber", "network", "penetration"),
                    answer("Prototyping circuits, devices, or control systems",
                            categories(Category.ELECTRONICS_COMMUNICATION,
                                    Category.ELECTRICAL_ENGINEERING),
                            "electronics", "electrical", "embedded", "circuits"),
                    answer("Designing physical products or infrastructure",
                            categories(Category.MECHANICAL_ENGINEERING,
                                    Category.CIVIL_ENGINEERING,
                                    Category.AEROSPACE_AERONAUTICAL),
                            "mechanical", "civil", "aerospace", "structural")),
            question("How do you usually approach a difficult problem?",
                    answer("Break it into logical steps and test a solution",
                            categories(Category.SOFTWARE_ENGINEERING),
                            "software", "programming", "algorithm", "developer"),
                    answer("Look for patterns, evidence, and measurable results",
                            categories(Category.DATA_SCIENCE_AI_ML),
                            "data", "analysis", "analytics", "research"),
                    answer("Investigate weaknesses and consider how to prevent them",
                            categories(Category.CYBERSECURITY),
                            "security", "cyber", "risk", "network"),
                    answer("Build a prototype and learn by experimenting",
                            categories(Category.ELECTRONICS_COMMUNICATION,
                                    Category.EMERGING_TECHNOLOGIES),
                            "hardware", "electronics", "robotics", "prototype"),
                    answer("Sketch the system and reason about how its parts interact",
                            categories(Category.MECHANICAL_ENGINEERING,
                                    Category.CIVIL_ENGINEERING,
                                    Category.AEROSPACE_AERONAUTICAL),
                            "mechanical", "civil", "aerospace", "systems")),
            question("Which technical strength sounds most like you?",
                    answer("Programming, logic, and debugging",
                            categories(Category.SOFTWARE_ENGINEERING,
                                    Category.WEB_APP_DEVELOPMENT),
                            "software", "developer", "programming", "web"),
                    answer("Mathematics, statistics, and interpreting data",
                            categories(Category.DATA_SCIENCE_AI_ML),
                            "data", "statistic", "machine learning", "analytics"),
                    answer("Electronics, circuits, and communication systems",
                            categories(Category.ELECTRONICS_COMMUNICATION,
                                    Category.ELECTRICAL_ENGINEERING),
                            "electronic", "electrical", "circuit", "communication"),
                    answer("Visual design, user experience, and creative building",
                            categories(Category.WEB_APP_DEVELOPMENT,
                                    Category.SOFTWARE_ENGINEERING),
                            "web", "frontend", "user experience", "developer"),
                    answer("Physics, mechanics, or spatial design",
                            categories(Category.MECHANICAL_ENGINEERING,
                                    Category.CIVIL_ENGINEERING,
                                    Category.AEROSPACE_AERONAUTICAL),
                            "mechanical", "civil", "structural", "aerospace")),
            question("Which engineering domain would you like to explore?",
                    answer("Software engineering and web/app development",
                            categories(Category.SOFTWARE_ENGINEERING,
                                    Category.WEB_APP_DEVELOPMENT),
                            "software", "web", "app", "developer"),
                    answer("Data science, AI, and machine learning",
                            categories(Category.DATA_SCIENCE_AI_ML,
                                    Category.EMERGING_TECHNOLOGIES),
                            "data", "artificial intelligence", "machine learning"),
                    answer("Cybersecurity and digital protection",
                            categories(Category.CYBERSECURITY),
                            "cybersecurity", "security", "network"),
                    answer("Electronics, communication, and electrical systems",
                            categories(Category.ELECTRONICS_COMMUNICATION,
                                    Category.ELECTRICAL_ENGINEERING),
                            "electronic", "communication", "electrical", "power"),
                    answer("Mechanical, civil, aerospace, or aeronautical engineering",
                            categories(Category.MECHANICAL_ENGINEERING,
                                    Category.CIVIL_ENGINEERING,
                                    Category.AEROSPACE_AERONAUTICAL),
                            "mechanical", "civil", "aerospace", "aeronautical"),
                    answer("Emerging technologies and interdisciplinary innovation",
                            categories(Category.EMERGING_TECHNOLOGIES),
                            "robotics", "blockchain", "quantum", "emerging",
                            "innovation"))
    );

    private CareerExplorationSupport() {
    }

    static List<Career> filterCareers(
            List<Career> careers,
            Category category,
            String searchText) {
        Category selectedCategory = category == null
                ? Category.ALL_CAREERS
                : category;
        String query = normalize(searchText);
        return careers.stream()
                .filter(career -> career != null)
                .filter(career -> selectedCategory == Category.ALL_CAREERS
                        || categoryOf(career) == selectedCategory)
                .filter(career -> query.isEmpty()
                        || normalize(career.careerName()).contains(query)
                        || normalize(career.description()).contains(query))
                .toList();
    }

    static Category categoryOf(Career career) {
        String text = normalize(career.careerName()) + " "
                + normalize(career.description());
        if (hasAny(text, "cybersecurity", "cyber security",
                "information security", "network security",
                "penetration testing")) {
            return Category.CYBERSECURITY;
        }
        if (hasAny(text, "data science", "data scientist", "data analyst",
                "machine learning", "artificial intelligence", "analytics",
                "big data", " ai ")) {
            return Category.DATA_SCIENCE_AI_ML;
        }
        if (hasAny(text, "full stack", "frontend", "front end", "web developer",
                "web development", "mobile app", "app developer")) {
            return Category.WEB_APP_DEVELOPMENT;
        }
        if (hasAny(text, "aerospace", "aeronautical", "aviation",
                "aircraft", "space engineer")) {
            return Category.AEROSPACE_AERONAUTICAL;
        }
        if (hasAny(text, "electronics", "electronic", "communication engineering",
                "telecommunications", "embedded systems", "circuit design")) {
            return Category.ELECTRONICS_COMMUNICATION;
        }
        if (hasAny(text, "electrical", "power systems", "electric power",
                "control systems", "electrical engineer")) {
            return Category.ELECTRICAL_ENGINEERING;
        }
        if (hasAny(text, "civil engineering", "civil engineer", "structural",
                "construction", "infrastructure", "transportation engineer")) {
            return Category.CIVIL_ENGINEERING;
        }
        if (hasAny(text, "mechanical", "automotive", "manufacturing",
                "thermal engineering", "mechatronics")) {
            return Category.MECHANICAL_ENGINEERING;
        }
        if (hasAny(text, "robotics", "blockchain", "quantum", "biotechnology",
                "nanotechnology", "autonomous systems")) {
            return Category.EMERGING_TECHNOLOGIES;
        }
        if (hasAny(text, "software", "programming", "computer science",
                "backend", "back end", "systems developer")) {
            return Category.SOFTWARE_ENGINEERING;
        }
        return Category.OTHER_CAREERS;
    }

    static List<QuizQuestion> quizQuestions() {
        return QUIZ_QUESTIONS;
    }

    static boolean hasAllAnswers(
            int questionCount,
            Map<Integer, QuizAnswer> answers) {
        for (int question = 0; question < questionCount; question++) {
            if (answers.get(question) == null) {
                return false;
            }
        }
        return true;
    }

    static List<Recommendation> recommend(
            List<Career> careers,
            Map<Integer, QuizAnswer> answers) {
        List<Recommendation> recommendations = new ArrayList<>();
        for (Career career : careers) {
            if (career == null) {
                continue;
            }
            Category careerCategory = categoryOf(career);
            String careerText = normalize(career.careerName()) + " "
                    + normalize(career.description());
            int score = 0;
            List<String> reasons = new ArrayList<>();
            for (QuizAnswer answer : answers.values()) {
                boolean categoryMatch = answer.categories().contains(careerCategory);
                int keywordMatches = 0;
                for (String keyword : answer.keywords()) {
                    if (containsPhrase(careerText, keyword)) {
                        keywordMatches++;
                        if (keywordMatches == 2) {
                            break;
                        }
                    }
                }
                if (categoryMatch) {
                    score += 3;
                    reasons.add(answer.label());
                }
                score += keywordMatches;
                if (!categoryMatch && keywordMatches > 0) {
                    reasons.add(answer.label());
                }
            }
            if (score > 0) {
                recommendations.add(new Recommendation(
                        career,
                        score,
                        reasons.stream().distinct().limit(3).toList()
                ));
            }
        }

        return recommendations.stream()
                .sorted(Comparator.comparingInt(Recommendation::score)
                        .reversed()
                        .thenComparing(
                                recommendation -> normalize(
                                        recommendation.career().careerName()
                                ))
                        .thenComparingInt(
                                recommendation -> recommendation.career().careerId()
                        ))
                .limit(3)
                .toList();
    }

    private static boolean containsPhrase(String normalizedText, String phrase) {
        return (" " + normalizedText + " ")
                .contains(" " + normalize(phrase) + " ");
    }

    private static boolean hasAny(String text, String... phrases) {
        for (String phrase : phrases) {
            if (containsPhrase(text, phrase)) {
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
                .replaceAll("[^\\p{Alnum}]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private static QuizQuestion question(String prompt, QuizAnswer... answers) {
        return new QuizQuestion(prompt, List.of(answers));
    }

    private static QuizAnswer answer(
            String label,
            Set<Category> categories,
            String... keywords) {
        return new QuizAnswer(label, categories, Set.of(keywords));
    }

    private static Set<Category> categories(Category... categories) {
        return Set.of(categories);
    }

    enum Category {
        ALL_CAREERS("All Careers"),
        SOFTWARE_ENGINEERING("Software Engineering"),
        DATA_SCIENCE_AI_ML("Data Science and AI/ML"),
        CYBERSECURITY("Cybersecurity"),
        WEB_APP_DEVELOPMENT("Web and App Development"),
        ELECTRONICS_COMMUNICATION("Electronics and Communication"),
        ELECTRICAL_ENGINEERING("Electrical Engineering"),
        MECHANICAL_ENGINEERING("Mechanical Engineering"),
        CIVIL_ENGINEERING("Civil Engineering"),
        AEROSPACE_AERONAUTICAL("Aerospace and Aeronautical Engineering"),
        EMERGING_TECHNOLOGIES("Emerging Technologies"),
        OTHER_CAREERS("Other Careers");

        private final String label;

        Category(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    record QuizAnswer(
            String label,
            Set<Category> categories,
            Set<String> keywords) {
    }

    record QuizQuestion(String prompt, List<QuizAnswer> answers) {
    }

    record Recommendation(Career career, int score, List<String> reasons) {
    }
}
