package com.roadmap.api.profile;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@org.springframework.context.annotation.Profile("roadmap")
public class StudentProfileController {
    private final StudentProfileApiService profileService;

    public StudentProfileController(StudentProfileApiService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public StudentProfileDto getProfile() {
        return profileService.getCurrentProfile();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public StudentProfileDto saveProfile(@Valid @RequestBody StudentProfileRequest request) {
        return profileService.save(request);
    }
}
