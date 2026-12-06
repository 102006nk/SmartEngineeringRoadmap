package com.smartengineering.backend.career.controller;

import com.smartengineering.backend.career.model.Career;
import com.smartengineering.backend.career.service.CareerService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/careers")
@org.springframework.context.annotation.Profile("!roadmap")
public class CareerController {

    private final CareerService careerService;

    public CareerController(CareerService careerService) {
        this.careerService = careerService;
    }

    @GetMapping
    public List<Career> getCareers() {
        return careerService.getCareers();
    }
}
