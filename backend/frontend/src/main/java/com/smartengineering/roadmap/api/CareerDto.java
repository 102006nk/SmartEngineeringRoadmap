package com.smartengineering.roadmap.api;

public record CareerDto(int careerId, String careerName, String description) {
    @Override
    public String toString() {
        return careerName;
    }
}
