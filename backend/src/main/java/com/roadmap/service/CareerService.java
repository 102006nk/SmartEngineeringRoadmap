
package com.roadmap.service;

import com.roadmap.dao.CareerDAO;
import com.roadmap.dao.SkillDAO;
import com.roadmap.model.Career;
import com.roadmap.model.Skill;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CareerService {

    private final CareerDAO careerDAO = new CareerDAO();
    private final SkillDAO skillDAO = new SkillDAO();

    public List<Career> getAllCareers() throws SQLException {
        return careerDAO.getAllCareers();
    }

    public Career getCareerById(int careerId)
            throws SQLException {
        return careerDAO.getCareerById(careerId);
    }

    private static final Map<String, List<String>> CAREER_SKILLS =
            Map.ofEntries(

        Map.entry("java developer",
                List.of("Java", "OOP", "SQL",
                        "Data Structures")),

        Map.entry("data analyst",
                List.of("Python", "SQL", "Statistics",
                        "Data Visualization")),

        Map.entry("web developer",
                List.of("HTML", "CSS", "JavaScript",
                        "React", "Responsive Design",
                        "Git")),

        Map.entry("full stack developer",
                List.of("HTML", "CSS", "JavaScript",
                        "React", "Node.js", "Express.js",
                        "REST API", "SQL", "Git")),

        Map.entry("full stack engineer",
                List.of("HTML", "CSS", "JavaScript",
                        "React", "Node.js", "Express.js",
                        "REST API", "SQL", "Git")),

        Map.entry("frontend developer",
                List.of("HTML", "CSS", "JavaScript",
                        "React", "Responsive Design",
                        "Git")),

        Map.entry("backend developer",
                List.of("Java", "Python", "Node.js",
                        "SQL", "REST API", "Git")),

        Map.entry("software engineer",
                List.of("Programming", "Data Structures",
                        "Algorithms", "OOP", "Git",
                        "SQL")),

        Map.entry("data scientist",
                List.of("Python", "Statistics",
                        "Machine Learning", "SQL",
                        "Data Visualization")),

        Map.entry("machine learning engineer",
                List.of("Python", "Machine Learning",
                        "Deep Learning", "Statistics",
                        "Data Structures")),

        Map.entry("devops engineer",
                List.of("Linux", "Git", "Docker",
                        "CI/CD", "Cloud Computing",
                        "Networking")),

        Map.entry("cloud engineer",
                List.of("Linux", "Networking",
                        "Cloud Computing", "Docker",
                        "Security")),

        Map.entry("mobile app developer",
                List.of("Java", "Kotlin", "Swift",
                        "Mobile Development", "Git")),

        Map.entry("qa engineer",
                List.of("Software Testing",
                        "Test Automation", "Java",
                        "Python", "SQL")),

        Map.entry("cybersecurity engineer",
                List.of("Networking", "Linux", "Security")),

        Map.entry("mechanical design engineer",
                List.of("CAD", "Engineering Drawing",
                        "SolidWorks", "Mechanical Design")),

        Map.entry("electronics design engineer",
                List.of("Electronics", "Circuit Design",
                        "PCB Design")),

        Map.entry("cad engineer",
                List.of("CAD", "Engineering Drawing",
                        "SolidWorks")),

        Map.entry("civil design engineer",
                List.of("AutoCAD", "Structural Analysis",
                        "Civil Engineering")),

        Map.entry("electrical design engineer",
                List.of("Electrical Engineering",
                        "Circuit Design", "Electrical Design")),

        Map.entry("robotics engineer",
                List.of("Robotics", "Python",
                        "C++", "Control Systems")),

        Map.entry("vlsi design engineer",
                List.of("VLSI", "Verilog",
                        "Digital Electronics"))
    );

    public List<Skill> getRequiredSkillsForCareer(
            String careerName) throws SQLException {

        List<Skill> matchedSkills = new ArrayList<>();

        if (careerName == null
                || careerName.trim().isEmpty()) {
            return matchedSkills;
        }

        List<String> keywords = getRequiredSkillNamesForCareer(careerName);
        if (keywords.isEmpty()) {
            return matchedSkills;
        }

        List<Skill> allSkills = skillDAO.getAllSkills();
        List<String> normalizedKeywords = keywords.stream()
                .map(CareerService::normalize)
                .toList();

        for (Skill skill : allSkills) {
            String skillName = normalize(skill.getSkillName());
            if (normalizedKeywords.contains(skillName)) {
                matchedSkills.add(skill);
            }
        }

        return matchedSkills;
    }

    public static List<String> getRequiredSkillNamesForCareer(String careerName) {
        if (careerName == null || careerName.isBlank()) {
            return List.of();
        }
        String normalizedCareer = normalize(careerName);

        List<String> mappedSkills = CAREER_SKILLS.entrySet().stream()
                .filter(entry ->
                        normalizedCareer.contains(
                                normalize(entry.getKey())))
                .max((first, second) ->
                        Integer.compare(
                                normalize(first.getKey()).length(),
                                normalize(second.getKey()).length()))
                .map(Map.Entry::getValue)
                .orElse(List.of());
        return mappedSkills.stream()
                .map(CareerService::canonicalSkillName)
                .distinct()
                .toList();
    }

    private static String canonicalSkillName(String skillName) {
        return switch (normalize(skillName)) {
            case "data structures", "algorithms" -> "Data Structures and Algorithms";
            case "networking" -> "Computer Networks";
            default -> skillName;
        };
    }

    private static String normalize(String value) {
        if (value == null) {
            return "";
        }

        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9+#]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }
}
