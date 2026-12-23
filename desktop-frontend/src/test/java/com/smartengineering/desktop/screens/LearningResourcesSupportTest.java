package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.screens.LearningResourcesSupport.Category;
import com.smartengineering.desktop.screens.LearningResourcesSupport.SortOrder;
import com.smartengineering.desktop.screens.LearningResourcesSupport.SummaryCounts;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LearningResourcesSupportTest {

    @Test
    void categorizesKnownTypesAndKeepsUnknownResourcesInAll() {
        LearningResource video = resource(
                1, "Java lecture", "VIDEO", "A recorded class."
        );
        LearningResource course = resource(
                2, "Java course", "COURSE", "A structured learning course."
        );
        LearningResource documentation = resource(
                3, "Java reference", "DOCUMENTATION", "API reference."
        );
        LearningResource pdf = resource(
                4, "Data structures notes", "PDF", "Reference notes."
        );
        LearningResource tutorial = resource(
                5, "Python tutorial", "WEBSITE", "A practical walkthrough."
        );
        LearningResource book = resource(
                6, "Engineering handbook", "BOOK", "A reference book."
        );
        LearningResource practice = resource(
                7, "Python exercises", "WEBSITE", "Practice problems."
        );
        LearningResource unknown = resource(
                8, "General engineering notes", "WEBSITE", "Reference material."
        );
        List<LearningResource> resources = List.of(
                video, course, documentation, pdf, tutorial, book, practice, unknown
        );

        assertEquals(Category.VIDEO_LECTURES,
                LearningResourcesSupport.categoryOf(video));
        assertEquals(Category.ONLINE_COURSES,
                LearningResourcesSupport.categoryOf(course));
        assertEquals(Category.DOCUMENTATION,
                LearningResourcesSupport.categoryOf(documentation));
        assertEquals(Category.DOCUMENTATION,
                LearningResourcesSupport.categoryOf(pdf));
        assertEquals(Category.TUTORIALS,
                LearningResourcesSupport.categoryOf(tutorial));
        assertEquals(Category.BOOKS_ARTICLES,
                LearningResourcesSupport.categoryOf(book));
        assertEquals(Category.PRACTICE_MATERIALS,
                LearningResourcesSupport.categoryOf(practice));
        assertEquals(Category.ALL_RESOURCES,
                LearningResourcesSupport.categoryOf(unknown));
        assertEquals(List.of(unknown), LearningResourcesSupport.filterResources(
                List.of(unknown),
                Category.ALL_RESOURCES,
                ""
        ));
        assertEquals(List.of(video), LearningResourcesSupport.filterResources(
                resources,
                Category.VIDEO_LECTURES,
                ""
        ));
        assertEquals(List.of(tutorial), LearningResourcesSupport.filterResources(
                resources,
                Category.TUTORIALS,
                ""
        ));
    }

    @Test
    void searchesTitlesAndDescriptionsIgnoringCaseAndExtraWhitespace() {
        LearningResource titleMatch = resource(
                1, "  Java  Programming  ", "COURSE", "A complete course."
        );
        LearningResource descriptionMatch = resource(
                2, "Reference Guide", "DOCUMENTATION",
                "Detailed   API documentation for Java."
        );
        List<LearningResource> resources =
                List.of(titleMatch, descriptionMatch);

        assertEquals(
                List.of(titleMatch),
                LearningResourcesSupport.filterResources(
                        resources,
                        Category.ALL_RESOURCES,
                        " java   programming "
                )
        );
        assertEquals(
                List.of(descriptionMatch),
                LearningResourcesSupport.filterResources(
                        resources,
                        Category.ALL_RESOURCES,
                        "API   DOCUMENTATION"
                )
        );
    }

    @Test
    void appliesSearchAndCategoryFiltersTogether() {
        LearningResource matching = resource(
                1, "Java language reference", "DOCUMENTATION",
                "Syntax and API documentation."
        );
        LearningResource otherDocumentation = resource(
                2, "Python language reference", "DOCUMENTATION",
                "Syntax and API documentation."
        );
        LearningResource matchingCourse = resource(
                3, "Java course", "COURSE", "Learn Java."
        );

        assertEquals(
                List.of(matching),
                LearningResourcesSupport.filterResources(
                        List.of(matching, otherDocumentation, matchingCourse),
                        Category.DOCUMENTATION,
                        "Java"
                )
        );
    }

    @Test
    void sortsFilteredResourcesByTitleAndPreservesDefaultOrder() {
        LearningResource java = resource(
                1, "Java", "COURSE", "Java fundamentals."
        );
        LearningResource c = resource(
                2, "C Programming", "COURSE", "C fundamentals."
        );
        LearningResource python = resource(
                3, "Python", "COURSE", "Python fundamentals."
        );
        List<LearningResource> apiOrder = List.of(java, c, python);

        assertEquals(apiOrder, LearningResourcesSupport.sortResources(
                apiOrder,
                SortOrder.DEFAULT
        ));
        assertEquals(List.of(c, java, python),
                LearningResourcesSupport.sortResources(
                        apiOrder,
                        SortOrder.TITLE_ASC
                ));
        assertEquals(List.of(python, java, c),
                LearningResourcesSupport.sortResources(
                        apiOrder,
                        SortOrder.TITLE_DESC
                ));
    }

    @Test
    void calculatesSummaryCountsFromAvailableResourceTypes() {
        SummaryCounts counts = LearningResourcesSupport.countResources(List.of(
                resource(1, "Video", "VIDEO", "Lecture."),
                resource(2, "Course", "COURSE", "Learning course."),
                resource(3, "PDF", "PDF", "Document."),
                resource(4, "Docs", "DOCUMENTATION", "Documentation."),
                resource(5, "Book", "BOOK", "Reference book."),
                resource(6, "Website", "WEBSITE", "Other resource.")
        ));

        assertEquals(new SummaryCounts(1, 1, 2, 1), counts);
        assertEquals(new SummaryCounts(0, 0, 0, 0),
                LearningResourcesSupport.countResources(null));
    }

    @Test
    void emptySearchResultsAndEmptyCatalogReturnNoResources() {
        LearningResource resource =
                resource(1, "C++ guide", "BOOK", "Language reference.");

        assertEquals(
                List.of(),
                LearningResourcesSupport.filterResources(
                        List.of(resource),
                        Category.ALL_RESOURCES,
                        "not present"
                )
        );
        assertEquals(
                List.of(),
                LearningResourcesSupport.filterResources(
                        List.of(),
                        Category.ALL_RESOURCES,
                        ""
                )
        );
        assertEquals(
                List.of(),
                LearningResourcesSupport.filterResources(
                        null,
                        Category.ALL_RESOURCES,
                        ""
                )
        );
    }

    private LearningResource resource(
            int id,
            String title,
            String type,
            String description) {
        return new LearningResource(
                id,
                title,
                type,
                null,
                description,
                null,
                null,
                null,
                null,
                null,
                false,
                "NOT_STARTED",
                null
        );
    }
}
