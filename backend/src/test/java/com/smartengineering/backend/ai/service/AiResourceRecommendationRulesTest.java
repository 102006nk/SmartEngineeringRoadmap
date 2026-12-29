package com.smartengineering.backend.ai.service;

import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiResourceRecommendationRulesTest {

    @Test
    void enforcesKnownPlatformResourceTypeCompatibility() {
        assertTrue(AiResourceRecommendationRules.platformSupportsType("YOUTUBE", "VIDEO"));
        assertFalse(AiResourceRecommendationRules.platformSupportsType("YOUTUBE", "PDF"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType(
                "HACKERRANK", "CODING_CHALLENGE"));
        assertFalse(AiResourceRecommendationRules.platformSupportsType("HACKERRANK", "COURSE"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("COURSERA", "COURSE"));
        assertFalse(AiResourceRecommendationRules.platformSupportsType(
                "COURSERA", "CODING_CHALLENGE"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("OTHER", "BOOK"));
        assertFalse(AiResourceRecommendationRules.platformSupportsType("OTHER", "VIDEO"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("GEEKSFORGEEKS", "TUTORIAL"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("GEEKSFORGEEKS", "EXERCISE"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("FREECODECAMP", "COURSE"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("FREECODECAMP", "EXERCISE"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("W3SCHOOLS", "TUTORIAL"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("MDN_WEB_DOCS", "DOCUMENTATION"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("EDX", "COURSE"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("GOOGLE_BOOKS", "BOOK"));
        assertFalse(AiResourceRecommendationRules.platformSupportsType("GOOGLE_BOOKS", "PDF"));
        assertTrue(AiResourceRecommendationRules.platformSupportsType("GITHUB", "REPOSITORY"));
    }

    @Test
    void categorizesSplitRolePlatformsByResourceType() {
        assertFalse(AiResourceRecommendationRules.isPracticeResource("GEEKSFORGEEKS", "TUTORIAL"));
        assertTrue(AiResourceRecommendationRules.isPracticeResource("GEEKSFORGEEKS", "EXERCISE"));
        assertFalse(AiResourceRecommendationRules.isPracticeResource("FREECODECAMP", "COURSE"));
        assertTrue(AiResourceRecommendationRules.isPracticeResource("FREECODECAMP", "EXERCISE"));
        assertFalse(AiResourceRecommendationRules.isCodingPracticeResource("FREECODECAMP", "TUTORIAL"));
        assertFalse(AiResourceRecommendationRules.isPracticeResource("KHAN_ACADEMY", "VIDEO"));
        assertTrue(AiResourceRecommendationRules.isPracticeResource("PHET", "SIMULATION"));
    }

    @Test
    void rejectsPlatformHomepagesButKeepsDirectResourcePages() {
        assertTrue(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.youtube.com/"), "YOUTUBE"));
        assertTrue(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.youtube.com/watch"), "YOUTUBE"));
        assertFalse(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.youtube.com/watch?v=video123"), "YOUTUBE"));
        assertTrue(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.youtube.com/results"), "YOUTUBE"));
        assertFalse(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.youtube.com/results?search_query=java"), "YOUTUBE"));
        assertFalse(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://youtu.be/video123"), "YOUTUBE"));
        assertTrue(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.coursera.org/learn"), "COURSERA"));
        assertTrue(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.coursera.org/search"), "COURSERA"));
        assertFalse(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.coursera.org/search?query=java"), "COURSERA"));
        assertFalse(AiResourceRecommendationRules.isGenericHomepage(
                URI.create("https://www.coursera.org/learn/java-programming"), "COURSERA"));
    }

    @Test
    void canonicalizesDuplicateUrlsAndDropsTrackingParameters() {
        String first = AiResourceRecommendationRules.canonicalUrl(
                URI.create("https://leetcode.com/problems/two-sum/?utm_source=mail&x=1"));
        String duplicate = AiResourceRecommendationRules.canonicalUrl(
                URI.create("https://LEETCODE.com/problems/two-sum?x=1"));

        assertEquals(first, duplicate);
    }
}
