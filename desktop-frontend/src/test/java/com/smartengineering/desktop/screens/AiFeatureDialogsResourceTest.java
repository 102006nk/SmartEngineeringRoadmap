package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.service.AiApiService.ResourceItem;
import com.smartengineering.desktop.service.AiApiService.ResourceRecommendRequest;
import com.smartengineering.desktop.service.AiApiService.ResourceRecommendResponse;
import com.smartengineering.desktop.service.AiApiService.AssistantChatRequest;
import com.smartengineering.desktop.service.StudentProfileApiService.SubjectOption;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiFeatureDialogsResourceTest {

    @BeforeAll
    static void startJavaFx() throws InterruptedException {
        CountDownLatch initialized = new CountDownLatch(1);
        try {
            Platform.startup(initialized::countDown);
        } catch (IllegalStateException alreadyInitialized) {
            initialized.countDown();
        }
        assertTrue(initialized.await(10, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    @Test
    void rendersAllSixCategoriesWithHelpfulEmptyStates() throws Exception {
        List<String> labels = onJavaFxThread(() -> {
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(
                    container,
                    new ResourceRecommendResponse(
                            "DATABASE", false, false, null, List.of(), List.of(), null),
                    null,
                    null,
                    null
            );
            return labelsIn(container);
        });

        assertTrue(labels.containsAll(List.of(
                "Video Tutorials",
                "PDF / Study Notes",
                "Books",
                "Official Documentation",
                "Online Courses",
                "Coding Practice Platforms"
        )));
        assertTrue(labels.stream().anyMatch(label ->
                label.contains("No video tutorials available")));
        assertTrue(labels.stream().anyMatch(label ->
                label.contains("No coding practice platforms available")));
    }

    @Test
    void recommendationRequestKeepsSelectedSubjectAndTopicTogether() {
        SubjectOption subject = new SubjectOption(
                42,
                3,
                5,
                "CS301",
                "Data Structures",
                BigDecimal.valueOf(4),
                "Core data structures."
        );

        ResourceRecommendRequest request =
                AiFeatureDialogs.buildResourceRecommendRequest(
                        subject,
                        "  Binary Trees  ",
                        "BEGINNER",
                        null
                );

        assertEquals(42, request.subjectId());
        assertEquals("Binary Trees", request.topic());
        assertEquals("BEGINNER", request.difficulty());
        assertEquals(8, request.maxItems());
    }

    @Test
    void academicContextConsentStartsUncheckedAndControlsAssistantRequest() throws Exception {
        ConsentUiResult result = onJavaFxThread(() -> {
            CheckBox consent = AiFeatureDialogs.createAcademicContextConsentControl();
            boolean selectedByDefault = consent.isSelected();
            AssistantChatRequest withoutConsent =
                    AiFeatureDialogs.buildAssistantChatRequest(
                            12L, "What should I study?", consent.isSelected());
            consent.setSelected(true);
            AssistantChatRequest withConsent =
                    AiFeatureDialogs.buildAssistantChatRequest(
                            12L, "What should I study?", consent.isSelected());
            return new ConsentUiResult(
                    selectedByDefault,
                    AiFeatureDialogs.createAcademicContextPrivacyDisclosure().getText(),
                    withoutConsent,
                    withConsent
            );
        });

        assertFalse(result.selectedByDefault());
        assertFalse(result.withoutConsent().includeProgressContext());
        assertTrue(result.withConsent().includeProgressContext());
        assertTrue(result.disclosure().contains("Google Gemini"));
        assertTrue(result.disclosure().contains("branch/semester"));
    }

    @Test
    void distinguishesReachableAiSuggestionsFromVerifiedResources() throws Exception {
        List<String> labels = onJavaFxThread(() -> {
            ResourceItem verified = new ResourceItem(
                    1,
                    "Official Java reference",
                    "DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "https://docs.oracle.com/en/java/",
                    "Reference documentation.",
                    "ADVANCED",
                    30,
                    true,
                    true,
                    true,
                    "Official reference.",
                    true,
                    false,
                    "NOT_STARTED",
                    "DATABASE"
            );
            ResourceItem suggested = new ResourceItem(
                    null,
                    "Java video search",
                    "VIDEO",
                    "VIDEO_TUTORIALS",
                    "YOUTUBE",
                    "https://www.youtube.com/results?search_query=java",
                    "Topic-scoped platform search.",
                    "BEGINNER",
                    20,
                    true,
                    true,
                    true,
                    "Searches for Java tutorials.",
                    false,
                    false,
                    "NOT_STARTED",
                    "GEMINI_AI"
            );
            ResourceItem unreachable = new ResourceItem(
                    null,
                    "Unavailable Java reference",
                    "DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "OFFICIAL_DOCUMENTATION",
                    "https://docs.oracle.com/en/java/unavailable",
                    "A reference URL that did not respond.",
                    "BEGINNER",
                    20,
                    true,
                    true,
                    false,
                    "Java reference.",
                    false,
                    false,
                    "NOT_STARTED",
                    "GEMINI_AI"
            );
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(
                    container,
                    new ResourceRecommendResponse(
                            "DATABASE_PLUS_AI",
                            false,
                            true,
                            "test-model",
                            List.of(verified),
                            List.of(suggested, unreachable),
                            null
                    ),
                    null,
                    null,
                    null
            );
            return labelsIn(container);
        });

        assertTrue(labels.contains("Content Verified"));
        assertTrue(labels.contains("AI Suggested"));
        assertTrue(labels.contains("URL Reachability Checked · reachable"));
        assertTrue(labels.contains("URL Reachability Checked · unavailable"));
        assertTrue(labels.contains("Content not verified"));
    }

    @Test
    void deduplicatesTrackingUrlVariantsAndKeepsPracticeIndependentOfLearnType()
            throws Exception {
        List<String> allLabels = onJavaFxThread(() -> {
            ResourceItem firstVideo = resource(
                    "Java video search",
                    "VIDEO",
                    "VIDEO_TUTORIALS",
                    "YOUTUBE",
                    "https://www.youtube.com/results?search_query=java",
                    "GEMINI_AI"
            );
            ResourceItem duplicateVideo = resource(
                    "Different label, same video search",
                    "VIDEO",
                    "VIDEO_TUTORIALS",
                    "YOUTUBE",
                    "https://www.youtube.com/results?search_query=java&utm_source=mail",
                    "PLATFORM_FALLBACK"
            );
            ResourceItem book = resource(
                    "Python book search",
                    "BOOK",
                    "BOOKS",
                    "GOOGLE_BOOKS",
                    "https://books.google.com/books?q=python",
                    "PLATFORM_FALLBACK"
            );
            ResourceItem coding = resource(
                    "Python practice",
                    "CODING_CHALLENGE",
                    "CODING_PRACTICE",
                    "LEETCODE",
                    "https://leetcode.com/tag/array/",
                    "PLATFORM_FALLBACK"
            );
            ResourceRecommendResponse response = new ResourceRecommendResponse(
                    "DATABASE_PLUS_AI",
                    false,
                    true,
                    "test-model",
                    List.of(),
                    List.of(firstVideo, duplicateVideo, book, coding),
                    null
            );
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(container, response, null, null, null);
            return labelsIn(container);
        });

        assertEquals(1, allLabels.stream()
                .filter("Java video search"::equals)
                .count());
        assertFalse(allLabels.contains("Different label, same video search"));

        List<String> bookFilterLabels = onJavaFxThread(() -> {
            ResourceRecommendResponse response = new ResourceRecommendResponse(
                    "DATABASE_PLUS_AI",
                    false,
                    true,
                    "test-model",
                    List.of(),
                    List.of(
                            resource(
                                    "Python book search",
                                    "BOOK",
                                    "BOOKS",
                                    "GOOGLE_BOOKS",
                                    "https://books.google.com/books?q=python",
                                    "PLATFORM_FALLBACK"
                            ),
                            resource(
                                    "Python video search",
                                    "VIDEO",
                                    "VIDEO_TUTORIALS",
                                    "YOUTUBE",
                                    "https://www.youtube.com/results?search_query=python",
                                    "PLATFORM_FALLBACK"
                            ),
                            resource(
                                    "Python practice",
                                    "CODING_CHALLENGE",
                                    "CODING_PRACTICE",
                                    "LEETCODE",
                                    "https://leetcode.com/tag/array/",
                                    "PLATFORM_FALLBACK"
                            )
                    ),
                    null
            );
            VBox container = new VBox();
            AiFeatureDialogs.renderResources(container, response, "Google Books", null, "BOOK");
            return labelsIn(container);
        });

        assertTrue(bookFilterLabels.contains("Python book search"));
        assertFalse(bookFilterLabels.contains("Python video search"));
        assertTrue(bookFilterLabels.contains("Python practice"));
    }

    private static ResourceItem resource(
            String title,
            String type,
            String category,
            String platform,
            String url,
            String source) {
        return new ResourceItem(
                null,
                title,
                type,
                category,
                platform,
                url,
                "Description for " + title,
                "BEGINNER",
                20,
                true,
                false,
                false,
                title,
                false,
                false,
                "NOT_STARTED",
                source
        );
    }

    private static List<String> labelsIn(Node node) {
        List<String> labels = new ArrayList<>();
        if (node instanceof Label label) {
            labels.add(label.getText());
        }
        if (node instanceof javafx.scene.Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> labels.addAll(labelsIn(child)));
        }
        return labels;
    }

    private record ConsentUiResult(
            boolean selectedByDefault,
            String disclosure,
            AssistantChatRequest withoutConsent,
            AssistantChatRequest withConsent) {
    }

    private static <T> T onJavaFxThread(java.util.concurrent.Callable<T> callable)
            throws Exception {
        FutureTask<T> task = new FutureTask<>(callable);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }
}
