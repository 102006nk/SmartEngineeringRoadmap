package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.LearningResource;
import com.smartengineering.desktop.model.SkillNavigationContext;
import com.smartengineering.desktop.screens.LearningResourcesSupport.Category;
import com.smartengineering.desktop.screens.LearningResourcesSupport.SortOrder;
import com.smartengineering.desktop.screens.LearningResourcesSupport.SummaryCounts;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearningResourcesSupportTest {

    @Test
    void matchesExactSkillByIdOrNormalizedName() {
        LearningResource reactById = skillResource(
                1, "React course", 15, "React", "Programming"
        );
        LearningResource reactByName = skillResource(
                2, "React.js guide", 99, "React.js", "Programming"
        );
        SkillNavigationContext context = new SkillNavigationContext(
                7, 15, "React", null, "Programming", "Step description"
        );

        LearningResourcesSupport.SkillMatch idMatch =
                LearningResourcesSupport.matchSkill(
                        List.of(reactById, reactByName),
                        context
                );
        SkillNavigationContext nameContext = new SkillNavigationContext(
                8, 0, "React JS", null, "Programming", "Step"
        );
        LearningResourcesSupport.SkillMatch nameMatch =
                LearningResourcesSupport.matchSkill(
                        List.of(reactById, reactByName),
                        nameContext
                );

        assertEquals(List.of(reactById), idMatch.exact());
        assertEquals(List.of(reactByName), nameMatch.exact());
    }

    @Test
    void missingExactSkillReturnsRelevantAlternatives() {
        LearningResource gitGuide = skillResource(
                1, "Git basics", 20, "Git", "Version Control"
        );
        LearningResource reactGuide = skillResource(
                2, "React guide", 30, "React", "Programming"
        );
        SkillNavigationContext context = new SkillNavigationContext(
                9, 99, "Git & GitHub", null, "Version Control", "Learn Git"
        );

        LearningResourcesSupport.SkillMatch match =
                LearningResourcesSupport.matchSkill(
                        List.of(gitGuide, reactGuide),
                        context
                );

        assertTrue(match.exact().isEmpty());
        assertEquals(List.of(gitGuide), match.alternatives());
    }

    @Test
    void invalidSkillContextReturnsNoMatches() {
        LearningResource resource = skillResource(
                1, "Git basics", 20, "Git", "Version Control"
        );
        SkillNavigationContext invalid = new SkillNavigationContext(
                0, 0, null, null, null, null
        );

        LearningResourcesSupport.SkillMatch match =
                LearningResourcesSupport.matchSkill(List.of(resource), invalid);

        assertTrue(match.exact().isEmpty());
        assertTrue(match.alternatives().isEmpty());
    }

    @Test
    void categorizesResourcesIntoTheLearningResourceFilterGroups() {
        LearningResource video = resource(
                1, "Java lecture", "VIDEO", "A recorded class."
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
        LearningResource tool = resource(
                9, "MATLAB toolbox", "WEBSITE", "Engineering software tool."
        );
        LearningResource unknown = resource(
                8, "General engineering resource", "WEBSITE",
                "Useful links for projects and research."
        );
        List<LearningResource> resources = List.of(
                video, documentation, pdf, tutorial, book, practice, tool, unknown
        );

        assertEquals(Category.VIDEOS,
                LearningResourcesSupport.categoryOf(video));
        assertEquals(Category.NOTES,
                LearningResourcesSupport.categoryOf(documentation));
        assertEquals(Category.NOTES,
                LearningResourcesSupport.categoryOf(pdf));
        assertEquals(Category.OTHERS,
                LearningResourcesSupport.categoryOf(tutorial));
        assertEquals(Category.EBOOKS,
                LearningResourcesSupport.categoryOf(book));
        assertEquals(Category.PRACTICE_SITES,
                LearningResourcesSupport.categoryOf(practice));
        assertEquals(Category.TOOLS,
                LearningResourcesSupport.categoryOf(tool));
        assertEquals(Category.OTHERS,
                LearningResourcesSupport.categoryOf(unknown));
        assertEquals(List.of(unknown), LearningResourcesSupport.filterResources(
                List.of(unknown),
                Category.OTHERS,
                ""
        ));
        assertEquals(List.of(video), LearningResourcesSupport.filterResources(
                resources,
                Category.VIDEOS,
                ""
        ));
        assertEquals(List.of(practice),
                LearningResourcesSupport.filterResources(
                resources,
                Category.PRACTICE_SITES,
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
                        Category.NOTES,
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

    private LearningResource skillResource(
            int id,
            String title,
            int skillId,
            String skillName,
            String category) {
        return new LearningResource(
                id,
                title,
                "COURSE",
                "https://example.com/" + id,
                "Description",
                null,
                null,
                null,
                null,
                null,
                skillId,
                skillName,
                category,
                null,
                false,
                "NOT_STARTED",
                null
        );
    }
}
