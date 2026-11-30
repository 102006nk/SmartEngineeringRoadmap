package com.smartengineering.backend;

import com.smartengineering.backend.career.dao.CareerDAO;
import com.smartengineering.backend.career.model.Career;
import com.smartengineering.backend.learningresource.dao.LearningResourceDAO;
import com.smartengineering.backend.learningresource.model.LearningResourceResponse;
import com.smartengineering.backend.roadmap.dao.RoadmapDAO;
import com.smartengineering.backend.roadmap.model.RoadmapResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BackendApplicationTests {

	@Autowired
	private CareerDAO careerDAO;

	@Autowired
	private RoadmapDAO roadmapDAO;

	@Autowired
	private LearningResourceDAO learningResourceDAO;

	@Test
	void contextLoads() {
	}

	@Test
	void readsCareersFromTheExistingCareersTable() {
		List<Career> careers = careerDAO.findAll();

		assertNotNull(careers);
		assertTrue(careers.stream().allMatch(
				career -> career.careerId() > 0
						&& career.careerName() != null
		));
	}

	@Test
	void readsRoadmapsAndItemsForTheRequestedUser() {
		List<RoadmapResponse> roadmaps = roadmapDAO.findByUserId(1L);

		assertNotNull(roadmaps);
		assertTrue(roadmaps.stream().allMatch(
				roadmap -> roadmap.roadmapId() > 0
						&& roadmap.roadmapTitle() != null
						&& roadmap.items() != null
		));
	}

	@Test
	void readsResourcesAndTheirProgressForTheRequestedUser() {
		List<LearningResourceResponse> resources =
				learningResourceDAO.findAllForUser(1L);

		assertNotNull(resources);
		assertTrue(resources.stream().allMatch(
				resource -> resource.resourceId() > 0
						&& resource.resourceTitle() != null
						&& resource.completionStatus() != null
		));
	}
}
