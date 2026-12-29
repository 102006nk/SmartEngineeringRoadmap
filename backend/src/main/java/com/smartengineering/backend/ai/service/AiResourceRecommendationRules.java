package com.smartengineering.backend.ai.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class AiResourceRecommendationRules {

    private static final Map<String, Set<String>> PLATFORM_TYPES = Map.ofEntries(
            Map.entry("YOUTUBE", Set.of("VIDEO")),
            Map.entry("LEETCODE", Set.of("CODING_CHALLENGE", "EXERCISE", "QUIZ")),
            Map.entry("HACKERRANK", Set.of("CODING_CHALLENGE", "EXERCISE", "QUIZ")),
            Map.entry("CODEWARS", Set.of("CODING_CHALLENGE", "EXERCISE")),
            Map.entry("EXERCISM", Set.of("CODING_CHALLENGE", "EXERCISE", "TUTORIAL")),
            Map.entry("GEEKSFORGEEKS", Set.of(
                    "WEBSITE", "TUTORIAL", "CODING_CHALLENGE", "EXERCISE")),
            Map.entry("FREECODECAMP", Set.of(
                    "WEBSITE", "TUTORIAL", "COURSE", "CODING_CHALLENGE", "EXERCISE")),
            Map.entry("W3SCHOOLS", Set.of(
                    "WEBSITE", "TUTORIAL", "DOCUMENTATION", "EXERCISE")),
            Map.entry("MDN_WEB_DOCS", Set.of("WEBSITE", "TUTORIAL", "DOCUMENTATION")),
            Map.entry("OFFICIAL_DOCUMENTATION", Set.of(
                    "WEBSITE", "TUTORIAL", "DOCUMENTATION")),
            Map.entry("COURSERA", Set.of("COURSE")),
            Map.entry("UDEMY", Set.of("COURSE")),
            Map.entry("EDX", Set.of("COURSE")),
            Map.entry("GOOGLE_BOOKS", Set.of("BOOK")),
            Map.entry("OTHER", Set.of(
                    "WEBSITE", "COURSE", "DOCUMENTATION", "TUTORIAL",
                    "BOOK", "PDF", "REPOSITORY")),
            Map.entry("PDF_NOTES", Set.of("PDF")),
            Map.entry("GITHUB", Set.of(
                    "WEBSITE", "TUTORIAL", "REPOSITORY", "CODING_CHALLENGE", "EXERCISE")),
            Map.entry("CODINGBAT", Set.of("CODING_CHALLENGE", "EXERCISE")),
            Map.entry("KHAN_ACADEMY", Set.of("VIDEO", "COURSE", "EXERCISE", "QUIZ")),
            Map.entry("PHET", Set.of("SIMULATION", "QUIZ")),
            Map.entry("BRILLIANT", Set.of("COURSE", "EXERCISE", "QUIZ")),
            Map.entry("MIT_OCW", Set.of("COURSE", "VIDEO", "PDF", "DOCUMENTATION")),
            Map.entry("NPTEL", Set.of("COURSE", "VIDEO", "PDF"))
    );

    private static final Map<String, Set<String>> GENERIC_PATHS = Map.ofEntries(
            Map.entry("LEETCODE", Set.of("/problems", "/tag", "/explore", "/studyplan")),
            Map.entry("HACKERRANK", Set.of("/domains", "/challenges", "/skills")),
            Map.entry("CODEWARS", Set.of("/kata", "/kata/search", "/collections", "/dashboard")),
            Map.entry("EXERCISM", Set.of("/tracks")),
            Map.entry("GEEKSFORGEEKS", Set.of("/practice")),
            Map.entry("FREECODECAMP", Set.of("/learn")),
            Map.entry("COURSERA", Set.of("/learn", "/browse", "/search")),
            Map.entry("UDEMY", Set.of("/course", "/courses")),
            Map.entry("EDX", Set.of("/learn", "/courses", "/search"))
    );

    private static final Set<String> ALWAYS_PRACTICE_PLATFORMS = Set.of(
            "LEETCODE", "HACKERRANK", "CODEWARS", "EXERCISM", "CODINGBAT"
    );
    private static final Set<String> SPLIT_ROLE_PLATFORMS = Set.of(
            "GEEKSFORGEEKS", "FREECODECAMP"
    );
    private static final Map<String, Set<String>> NON_CODING_PRACTICE_TYPES = Map.of(
            "KHAN_ACADEMY", Set.of("EXERCISE", "QUIZ"),
            "PHET", Set.of("SIMULATION", "QUIZ"),
            "BRILLIANT", Set.of("EXERCISE", "QUIZ")
    );
    private static final Set<String> CODING_PRACTICE_TYPES = Set.of(
            "CODING_CHALLENGE", "EXERCISE", "QUIZ"
    );
    private static final Set<String> SPLIT_ROLE_CODING_TYPES = Set.of(
            "CODING_CHALLENGE", "EXERCISE"
    );
    private static final Map<String, Set<String>> SEARCH_QUERY_KEYS = Map.ofEntries(
            Map.entry("YOUTUBE", Set.of("search_query")),
            Map.entry("COURSERA", Set.of("query")),
            Map.entry("EDX", Set.of("q")),
            Map.entry("GEEKSFORGEEKS", Set.of("s")),
            Map.entry("CODEWARS", Set.of("q"))
    );

    private static final Set<String> TRACKING_QUERY_KEYS = Set.of(
            "fbclid", "gclid", "mc_cid", "mc_eid", "ref", "source", "campaign"
    );

    private AiResourceRecommendationRules() {
    }

    static boolean platformSupportsType(String platform, String type) {
        if (platform == null || type == null) {
            return false;
        }
        Set<String> supportedTypes = PLATFORM_TYPES.get(platform);
        return supportedTypes == null || supportedTypes.contains(type);
    }

    static boolean isCodingPracticeResource(String platform, String type) {
        if (platform == null || type == null || !CODING_PRACTICE_TYPES.contains(type)) {
            return false;
        }
        return (ALWAYS_PRACTICE_PLATFORMS.contains(platform)
                && CODING_PRACTICE_TYPES.contains(type))
                || (SPLIT_ROLE_PLATFORMS.contains(platform)
                && SPLIT_ROLE_CODING_TYPES.contains(type));
    }

    static boolean isPracticeResource(String platform, String type) {
        if (platform == null || type == null) {
            return false;
        }
        return isCodingPracticeResource(platform, type)
                || NON_CODING_PRACTICE_TYPES.getOrDefault(platform, Set.of()).contains(type);
    }

    static boolean isGenericHomepage(URI uri, String platform) {
        String path = uri.getPath();
        if (path == null || path.isBlank() || "/".equals(path)) {
            return !hasTopicSearchQuery(uri, platform);
        }
        String normalizedPath = path.toLowerCase(Locale.ROOT);
        while (normalizedPath.length() > 1 && normalizedPath.endsWith("/")) {
            normalizedPath = normalizedPath.substring(0, normalizedPath.length() - 1);
        }

        if (GENERIC_PATHS.getOrDefault(platform, Set.of()).contains(normalizedPath)) {
            return !hasTopicSearchQuery(uri, platform);
        }
        if ("YOUTUBE".equals(platform)) {
            if ("youtu.be".equalsIgnoreCase(uri.getHost())) {
                return normalizedPath.split("/").length != 2;
            }
            if ("/watch".equals(normalizedPath)) {
                return !hasQueryParameter(uri, "v");
            }
            if ("/results".equals(normalizedPath)) {
                return !hasTopicSearchQuery(uri, platform);
            }
            if ("/playlist".equals(normalizedPath)) {
                return !hasQueryParameter(uri, "list");
            }
            if (normalizedPath.matches("/(?:shorts|embed)/[^/]+")) {
                return false;
            }
            return true;
        }
        return false;
    }

    private static boolean hasTopicSearchQuery(URI uri, String platform) {
        Set<String> keys = SEARCH_QUERY_KEYS.getOrDefault(platform, Set.of());
        return keys.stream().anyMatch(key -> hasQueryParameter(uri, key));
    }

    private static boolean hasQueryParameter(URI uri, String name) {
        String query = uri.getRawQuery();
        if (query == null) {
            return false;
        }
        for (String parameter : query.split("&")) {
            int separator = parameter.indexOf('=');
            if (separator > 0
                    && name.equalsIgnoreCase(parameter.substring(0, separator))
                    && parameter.length() > separator + 1) {
                return true;
            }
        }
        return false;
    }

    static String canonicalUrl(URI uri) {
        String path = uri.normalize().getRawPath();
        if (path == null || path.isBlank()) {
            path = "/";
        }
        while (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        List<String> queryParameters = new ArrayList<>();
        String rawQuery = uri.getRawQuery();
        if (rawQuery != null && !rawQuery.isBlank()) {
            for (String parameter : rawQuery.split("&")) {
                String key = parameter.contains("=")
                        ? parameter.substring(0, parameter.indexOf('='))
                        : parameter;
                String lowerKey = key.toLowerCase(Locale.ROOT);
                if (lowerKey.startsWith("utm_") || TRACKING_QUERY_KEYS.contains(lowerKey)) {
                    continue;
                }
                queryParameters.add(parameter);
            }
        }
        queryParameters.sort(Comparator.naturalOrder());

        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String port = uri.getPort() == -1 || uri.getPort() == 443
                ? ""
                : ":" + uri.getPort();
        String query = queryParameters.isEmpty()
                ? ""
                : "?" + String.join("&", queryParameters);
        return "https://" + host + port + path + query;
    }
}
