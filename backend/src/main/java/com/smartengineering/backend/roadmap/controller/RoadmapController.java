package com.smartengineering.backend.roadmap.controller;

import com.smartengineering.backend.roadmap.model.RoadmapResponse;
import com.smartengineering.backend.roadmap.service.RoadmapService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roadmaps")
public class RoadmapController {

    private final RoadmapService roadmapService;

    public RoadmapController(RoadmapService roadmapService) {
        this.roadmapService = roadmapService;
    }

    @GetMapping("/user/{userId}")
    public List<RoadmapResponse> getRoadmapsForUser(
            @PathVariable long userId) {
        return roadmapService.getRoadmapsForUser(userId);
    }
}
