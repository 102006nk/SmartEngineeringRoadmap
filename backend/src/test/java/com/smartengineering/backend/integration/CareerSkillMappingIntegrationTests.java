package com.smartengineering.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.http.HttpResponse;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CareerSkillMappingIntegrationTests extends ApiIntegrationTestSupport {

    @Test
    void adminsManageCareerSkillMappingsAndStudentsAreDenied() throws Exception {
        Account student = login(registerAccount());
        Account adminRegistration = registerAccount();
        jdbcTemplate.update(
                "UPDATE users SET role = 'ADMIN' WHERE user_id = ?",
                adminRegistration.userId()
        );
        Account admin = login(adminRegistration);
        String suffix = UUID.randomUUID().toString();

        HttpResponse<String> careerResponse = send(
                admin.token(),
                "POST",
                "/api/admin/content/careers",
                """
                {"name":"Mapping Career %s","description":"Mapping test career."}
                """.formatted(suffix)
        );
        assertEquals(200, careerResponse.statusCode());
        int careerId = readJson(careerResponse.body()).asInt();
        trackCareer(careerId);

        int firstSkillId = createSkill(admin, "Mapping Skill A " + suffix);
        int secondSkillId = createSkill(admin, "Mapping Skill B " + suffix);
        String collection = "/api/admin/content/careers/"
                + careerId + "/skills";

        assertEquals(401, send(null, "GET", collection, null).statusCode());
        assertEquals(403, send(student.token(), "GET", collection, null).statusCode());
        assertEquals(
                403,
                send(
                        student.token(),
                        "POST",
                        collection,
                        "{\"skillId\":" + firstSkillId + "}"
                ).statusCode()
        );
        assertEquals(
                403,
                send(
                        student.token(),
                        "PUT",
                        collection,
                        "{\"skillIds\":[" + firstSkillId + "]}"
                ).statusCode()
        );
        assertEquals(
                403,
                send(
                        student.token(),
                        "DELETE",
                        collection + "/" + firstSkillId,
                        null
                ).statusCode()
        );

        assertEquals(
                404,
                send(
                        admin.token(),
                        "GET",
                        "/api/admin/content/careers/999999/skills",
                        null
                ).statusCode()
        );
        assertEquals(
                404,
                send(
                        admin.token(),
                        "POST",
                        "/api/admin/content/careers/999999/skills",
                        "{\"skillId\":" + firstSkillId + "}"
                ).statusCode()
        );
        assertEquals(
                404,
                send(
                        admin.token(),
                        "POST",
                        collection,
                        "{\"skillId\":999999}"
                ).statusCode()
        );

        HttpResponse<String> assigned = send(
                admin.token(),
                "POST",
                collection,
                "{\"skillId\":" + firstSkillId + "}"
        );
        assertEquals(201, assigned.statusCode());
        assertEquals(firstSkillId, readJson(assigned.body())
                .path("skillId").asInt());

        HttpResponse<String> retrieved = send(
                admin.token(),
                "GET",
                collection,
                null
        );
        assertEquals(200, retrieved.statusCode());
        assertEquals(1, readJson(retrieved.body()).size());
        assertEquals(
                firstSkillId,
                readJson(retrieved.body()).get(0).path("skillId").asInt()
        );
        HttpResponse<String> duplicate = send(
                admin.token(),
                "POST",
                collection,
                "{\"skillId\":" + firstSkillId + "}"
        );
        assertEquals(409, duplicate.statusCode());
        assertTrue(readJson(duplicate.body()).path("detail").asText()
                .contains("already associated"));

        jdbcTemplate.update("""
                UPDATE career_skills
                SET importance = 'ESSENTIAL'
                WHERE career_id = ? AND skill_id = ?
                """, careerId, firstSkillId);
        HttpResponse<String> replaced = send(
                admin.token(),
                "PUT",
                collection,
                "{\"skillIds\":[" + firstSkillId + ","
                        + secondSkillId + "]}"
        );
        assertEquals(200, replaced.statusCode());
        assertEquals(2, readJson(replaced.body()).size());
        assertEquals(
                "ESSENTIAL",
                jdbcTemplate.queryForObject("""
                        SELECT importance FROM career_skills
                        WHERE career_id = ? AND skill_id = ?
                        """, String.class, careerId, firstSkillId)
        );
        assertEquals(
                400,
                send(
                        admin.token(),
                        "PUT",
                        collection,
                        "{\"skillIds\":[" + firstSkillId + ","
                                + firstSkillId + "]}"
                ).statusCode()
        );

        assertEquals(
                404,
                send(
                        admin.token(),
                        "DELETE",
                        collection + "/999999",
                        null
                ).statusCode()
        );
        assertEquals(
                204,
                send(
                        admin.token(),
                        "DELETE",
                        collection + "/" + firstSkillId,
                        null
                ).statusCode()
        );
        JsonNode remaining = readJson(send(
                admin.token(),
                "GET",
                collection,
                null
        ).body());
        assertEquals(1, remaining.size());
        assertEquals(secondSkillId, remaining.get(0).path("skillId").asInt());
    }

    private int createSkill(Account admin, String name) throws Exception {
        HttpResponse<String> response = send(
                admin.token(),
                "POST",
                "/api/admin/skills",
                """
                {"name":"%s","category":"Integration","description":"Mapping test skill."}
                """.formatted(name)
        );
        assertEquals(200, response.statusCode());
        int skillId = readJson(response.body()).asInt();
        trackSkill(skillId);
        return skillId;
    }
}
