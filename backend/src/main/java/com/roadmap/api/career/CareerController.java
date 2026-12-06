package com.roadmap.api.career;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.roadmap.api.reference.SkillOption;
import com.roadmap.api.roadmap.CareerRoadmapApiService;

@RestController
@RequestMapping("/api/careers")
@org.springframework.context.annotation.Profile("roadmap")
public class CareerController {
    private final CareerRoadmapApiService service;

    public CareerController(CareerRoadmapApiService service) {
        this.service = service;
    }

    @GetMapping
    public List<CareerDto> careers() {
        return service.getCareers();
    }

    @GetMapping("/{careerId}/skills")
    public List<SkillOption> requiredSkills(@PathVariable int careerId) {
        return service.getRequiredSkills(careerId);
    }
}
