package com.smartengineering.backend;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@org.springframework.context.annotation.Profile("!roadmap")
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "Smart Engineering Roadmap Backend is Running!";
    }
}