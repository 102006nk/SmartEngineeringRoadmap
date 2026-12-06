package com.roadmap.api.roadmap;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@org.springframework.context.annotation.Profile("roadmap")
public class RoadmapController {
    private final CareerRoadmapApiService service;

    public RoadmapController(CareerRoadmapApiService service) {
        this.service = service;
    }

    @GetMapping("/roadmaps")
    public List<RoadmapDto> roadmaps() {
        return service.getRoadmaps();
    }

    @GetMapping("/roadmaps/active")
    public RoadmapDto activeRoadmap() {
        return service.getActiveRoadmap();
    }

    @PostMapping("/roadmaps")
    @ResponseStatus(HttpStatus.CREATED)
    public RoadmapDto generate(@Valid @RequestBody GenerateRoadmapRequest request) {
        return service.generateRoadmap(request.careerId());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleRoadmapError(
            ResponseStatusException exception) {
        String message = exception.getReason();
        if (message == null || message.isBlank()) {
            message = "The roadmap request could not be completed.";
        }
        return ResponseEntity.status(exception.getStatusCode())
                .body(Map.of("message", message));
    }

    @GetMapping("/roadmaps/{roadmapId}/items")
    public List<RoadmapItemDto> items(@PathVariable int roadmapId) {
        return service.getItems(roadmapId);
    }

    @PutMapping("/roadmap-items/{itemId}/configuration")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void configure(
            @PathVariable int itemId,
            @Valid @RequestBody ConfigureRoadmapItemRequest request) {
        service.configureItem(itemId, request);
    }

    @PutMapping("/roadmap-items/{itemId}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStatus(@PathVariable int itemId, @RequestParam String status) {
        if (!service.updateItemStatus(itemId, status)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Roadmap item not found");
        }
    }
}
