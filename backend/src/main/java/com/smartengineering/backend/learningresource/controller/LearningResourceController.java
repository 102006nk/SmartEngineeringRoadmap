package com.smartengineering.backend.learningresource.controller;

import com.smartengineering.backend.learningresource.model.LearningResourceResponse;
import com.smartengineering.backend.learningresource.model.ResourceProgressResponse;
import com.smartengineering.backend.learningresource.model.ResourceProgressUpdateRequest;
import com.smartengineering.backend.learningresource.service.LearningResourceService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/resources")
public class LearningResourceController {

    private final LearningResourceService learningResourceService;

    public LearningResourceController(
            LearningResourceService learningResourceService) {
        this.learningResourceService = learningResourceService;
    }

    @GetMapping("/user/{userId}")
    public List<LearningResourceResponse> getResources(
            @PathVariable @Positive long userId) {
        return learningResourceService.getResources(userId);
    }

    @PutMapping("/user/{userId}/{resourceId}/progress")
    public ResourceProgressResponse updateProgress(
            @PathVariable @Positive long userId,
            @PathVariable @Positive int resourceId,
            @Valid @RequestBody ResourceProgressUpdateRequest request) {
        return learningResourceService.updateProgress(
                userId,
                resourceId,
                request.isBookmarked(),
                request.completionStatus()
        );
    }
}
