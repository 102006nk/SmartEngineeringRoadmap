package com.smartengineering.backend.roadmap.controller;

import com.smartengineering.backend.auth.AuthenticatedUser;
import com.smartengineering.backend.roadmap.model.RoadmapResponse;
import com.smartengineering.backend.roadmap.service.RoadmapService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/roadmaps")
@org.springframework.context.annotation.Profile("!roadmap")
public class RoadmapController {

    private final RoadmapService roadmapService;

    public RoadmapController(RoadmapService roadmapService) {
        this.roadmapService = roadmapService;
    }

    @GetMapping("/user/{userId}")
    public List<RoadmapResponse> getRoadmapsForUser(
            @PathVariable long userId,
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        if (userId != currentUser.userId()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Roadmap was not found."
            );
        }
        return roadmapService.getRoadmapsForUser(currentUser.userId());
    }
}
