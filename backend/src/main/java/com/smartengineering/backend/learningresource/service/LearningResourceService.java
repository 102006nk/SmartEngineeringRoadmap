package com.smartengineering.backend.learningresource.service;

import com.smartengineering.backend.learningresource.dao.LearningResourceDAO;
import com.smartengineering.backend.learningresource.model.LearningResourceResponse;
import com.smartengineering.backend.learningresource.model.ResourceCompletionStatus;
import com.smartengineering.backend.learningresource.model.ResourceProgressResponse;
import com.smartengineering.backend.tracking.ActivityHistoryService;
import com.smartengineering.backend.tracking.SkillTrackingService;

import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@org.springframework.context.annotation.Profile("!roadmap")
public class LearningResourceService {

    private final LearningResourceDAO learningResourceDAO;
    private final ActivityHistoryService activityHistoryService;
    private final SkillTrackingService skillTrackingService;

    @Autowired
    public LearningResourceService(
            LearningResourceDAO learningResourceDAO,
            ActivityHistoryService activityHistoryService,
            SkillTrackingService skillTrackingService) {
        this.learningResourceDAO = learningResourceDAO;
        this.activityHistoryService = activityHistoryService;
        this.skillTrackingService = skillTrackingService;
    }

    public LearningResourceService(LearningResourceDAO learningResourceDAO) {
        this(learningResourceDAO, null, null);
    }

    public List<LearningResourceResponse> getResources(long userId) {
        requirePositiveId(userId, "userId");
        return learningResourceDAO.findAllForUser(userId);
    }

    public ResourceProgressResponse updateProgress(
            long userId,
            int resourceId,
            boolean isBookmarked,
            ResourceCompletionStatus completionStatus) {

        requirePositiveId(userId, "userId");
        requirePositiveId(resourceId, "resourceId");

        if (!learningResourceDAO.userExists(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User was not found."
            );
        }
        if (!learningResourceDAO.resourceExists(resourceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Learning resource was not found."
            );
        }

        ResourceProgressResponse result = learningResourceDAO.saveProgress(
                userId,
                resourceId,
                isBookmarked,
                completionStatus
        );
        if (completionStatus == ResourceCompletionStatus.COMPLETED
                && activityHistoryService != null
                && activityHistoryService.recordResourceCompletion(userId, resourceId)) {
            skillTrackingService.trackDirectSkill(
                    userId, learningResourceDAO.findSkillId(resourceId));
            skillTrackingService.trackSubjectSkills(
                    userId, learningResourceDAO.findSubjectId(resourceId));
        }
        return result;
    }

    private void requirePositiveId(long id, String parameterName) {
        if (id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    parameterName + " must be a positive number."
            );
        }
    }
}
