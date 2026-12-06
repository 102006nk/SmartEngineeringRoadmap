package com.roadmap.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.roadmap.model.LearningResource;
import com.roadmap.service.LearningResourceService;

@RestController
@RequestMapping("/api/resources")
@org.springframework.context.annotation.Profile("roadmap")
public class ResourceController {
    private final LearningResourceService learningResourceService;

    public ResourceController(LearningResourceService learningResourceService) {
        this.learningResourceService = learningResourceService;
    }

    @GetMapping
    public List<LearningResource> getResources(
            @RequestParam(required = false) Integer subjectId,
            @RequestParam(required = false) Integer skillId,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type) {
        return learningResourceService.filterResources(
                subjectId, skillId, difficulty, search, type);
    }

    @GetMapping("/by-skill/{skillId}")
    public List<LearningResource> getBySkill(@PathVariable int skillId) {
        return learningResourceService.getResourcesBySkillId(skillId);
    }
}
