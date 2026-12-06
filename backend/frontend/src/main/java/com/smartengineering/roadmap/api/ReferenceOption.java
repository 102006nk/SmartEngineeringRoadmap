package com.smartengineering.roadmap.api;

public record ReferenceOption(int id, String name) {
    @Override
    public String toString() {
        return name;
    }
}
