package com.smartengineering.backend.career.controller;

import com.roadmap.api.reference.SkillOption;
import com.roadmap.api.roadmap.CareerRoadmapApiService;
import com.smartengineering.backend.career.model.Career;
import com.smartengineering.backend.career.service.CareerService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/careers")
@org.springframework.context.annotation.Profile("!roadmap")
public class CareerController {

    private final CareerService careerService;
    private final CareerRoadmapApiService roadmapApiService;

    public CareerController(
            CareerService careerService,
            CareerRoadmapApiService roadmapApiService) {
        this.careerService = careerService;
        this.roadmapApiService = roadmapApiService;
    }

    @GetMapping
    public List<Career> getCareers() {
        return careerService.getCareers();
    }

    @GetMapping("/{careerId}/skills")
    public List<SkillOption> getRequiredSkills(
            @PathVariable int careerId) {
        return roadmapApiService.getRequiredSkills(careerId);
    }
}
