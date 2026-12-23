package com.smartengineering.desktop.screens;

import com.smartengineering.desktop.model.Career;
import com.smartengineering.desktop.screens.CareerExplorationSupport.Category;
import com.smartengineering.desktop.screens.CareerExplorationSupport.QuizAnswer;
import com.smartengineering.desktop.screens.CareerExplorationSupport.QuizQuestion;
import com.smartengineering.desktop.screens.CareerExplorationSupport.Recommendation;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CareerExplorationSupportTest {

    @Test
    void filtersAcrossTitleAndDescriptionIgnoringCaseAndExtraWhitespace() {
        List<Career> careers = List.of(
                new Career(1, "Software Engineer", "Build distributed systems."),
                new Career(2, "Data Scientist", "Explore predictive analytics.")
        );

        assertEquals(
                List.of(careers.get(0)),
                CareerExplorationSupport.filterCareers(
                        careers,
                        Category.ALL_CAREERS,
                        "  sOFTWARE    ENGINEER "
                )
        );
        assertEquals(
                List.of(careers.get(0)),
                CareerExplorationSupport.filterCareers(
                        careers,
                        Category.ALL_CAREERS,
                        "  DISTRIBUTED   systems "
                )
        );
    }

    @Test
    void categoryAndSearchFiltersAreAppliedTogether() {
        List<Career> careers = List.of(
                new Career(1, "Data Scientist", "Predictive analytics"),
                new Career(2, "Software Engineer", "Data tools"),
                new Career(3, "Data Analyst", "Business reports")
        );

        assertEquals(
                List.of(careers.get(0), careers.get(2)),
                CareerExplorationSupport.filterCareers(
                        careers,
                        Category.DATA_SCIENCE_AI_ML,
                        "data"
                )
        );
    }

    @Test
    void unclassifiedCareersRemainInOtherAndAllCategories() {
        Career career = new Career(1, "Engineering Consultant", "Cross-sector planning");

        assertEquals(
                Category.OTHER_CAREERS,
                CareerExplorationSupport.categoryOf(career)
        );
        assertEquals(
                List.of(career),
                CareerExplorationSupport.filterCareers(
                        List.of(career),
                        Category.OTHER_CAREERS,
                        ""
                )
        );
        assertEquals(
                List.of(career),
                CareerExplorationSupport.filterCareers(
                        List.of(career),
                        Category.ALL_CAREERS,
                        ""
                )
        );
    }

    @Test
    void validatesRequiredQuizAnswers() {
        List<QuizQuestion> questions =
                CareerExplorationSupport.quizQuestions();
        Map<Integer, QuizAnswer> answers = new LinkedHashMap<>();
        answers.put(0, questions.get(0).answers().get(0));
        assertFalse(CareerExplorationSupport.hasAllAnswers(
                questions.size(),
                answers
        ));

        for (int i = 1; i < questions.size(); i++) {
            answers.put(i, questions.get(i).answers().get(0));
        }
        assertTrue(CareerExplorationSupport.hasAllAnswers(
                questions.size(),
                answers
        ));
    }

    @Test
    void scoresRealCareersAndReturnsAtMostThreeWithReasons() {
        List<Career> careers = List.of(
                new Career(1, "Software Engineer", "Build applications"),
                new Career(2, "Full Stack Developer", "Create web applications"),
                new Career(3, "Backend Developer", "Build APIs"),
                new Career(4, "Data Scientist", "Analyze statistics"),
                new Career(5, "Civil Engineer", "Plan structures")
        );
        List<QuizQuestion> questions =
                CareerExplorationSupport.quizQuestions();
        Map<Integer, QuizAnswer> answers = new LinkedHashMap<>();
        for (int i = 0; i < questions.size(); i++) {
            answers.put(i, questions.get(i).answers().get(0));
        }

        List<Recommendation> recommendations =
                CareerExplorationSupport.recommend(careers, answers);

        assertEquals(3, recommendations.size());
        assertEquals(1, recommendations.get(0).career().careerId());
        assertTrue(recommendations.stream().allMatch(result ->
                result.score() > 0 && !result.reasons().isEmpty()
        ));
    }

    @Test
    void returnsNoRecommendationsWhenNoCareerMatchesAnswers() {
        QuizAnswer softwareAnswer =
                CareerExplorationSupport.quizQuestions()
                        .get(0).answers().get(0);

        assertTrue(CareerExplorationSupport.recommend(
                List.of(new Career(1, "Engineering Consultant", "Cross-sector planning")),
                Map.of(0, softwareAnswer)
        ).isEmpty());
    }
}
