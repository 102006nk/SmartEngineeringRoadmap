package com.smartengineering.backend.auth;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LocalAdminProvisioningIntegrationTests {

    @Autowired
    private UserAccountDAO userAccountDAO;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void provisionsNewAdminWithHashedPasswordAndPreservesExistingStudent()
            throws Exception {
        String suffix = UUID.randomUUID().toString();
        String studentEmail = "student-" + suffix + "@example.test";
        String adminEmail = "admin-" + suffix + "@example.test";
        String studentPassword = UUID.randomUUID().toString();
        String adminPassword = UUID.randomUUID().toString();

        jdbcTemplate.update(
                """
                        INSERT INTO users (name, email, password_hash, role)
                        VALUES (?, ?, ?, 'STUDENT')
                        """,
                "Existing Student",
                studentEmail,
                passwordEncoder.encode(studentPassword)
        );
        String studentBefore = studentSnapshot(studentEmail);

        char[] password = adminPassword.toCharArray();
        new LocalAdminAccountProvisioner(
                userAccountDAO,
                passwordEncoder
        ).createAdmin("Test Administrator", adminEmail, password);

        assertArrayEquals(new char[adminPassword.length()], password);
        assertEquals(studentBefore, studentSnapshot(studentEmail));
        assertEquals(
                "ADMIN",
                jdbcTemplate.queryForObject(
                        "SELECT role FROM users WHERE email = ?",
                        String.class,
                        adminEmail
                )
        );

        JsonNode adminLogin = login(adminEmail, adminPassword);
        assertEquals("ADMIN", adminLogin.path("user").path("role").asText());
        String adminToken = adminLogin.path("accessToken").asText();
        mockMvc.perform(get("/api/admin/dashboard/overview")
                        .header(
                                "Authorization",
                                "Bearer " + adminToken
                        ))
                .andExpect(status().isOk());

        JsonNode studentLogin = login(studentEmail, studentPassword);
        assertEquals(
                "STUDENT",
                studentLogin.path("user").path("role").asText()
        );
        String studentToken = studentLogin.path("accessToken").asText();
        mockMvc.perform(get("/api/admin/dashboard/overview")
                        .header(
                                "Authorization",
                                "Bearer " + studentToken
                        ))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateEmailIsRefusedWithoutChangingExistingAccount()
            throws Exception {
        String email = "student-" + UUID.randomUUID() + "@example.test";
        String password = UUID.randomUUID().toString();
        jdbcTemplate.update(
                """
                        INSERT INTO users (name, email, password_hash, role)
                        VALUES (?, ?, ?, 'STUDENT')
                        """,
                "Existing Student",
                email,
                passwordEncoder.encode(password)
        );
        String before = studentSnapshot(email);

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> new LocalAdminAccountProvisioner(
                        userAccountDAO,
                        passwordEncoder
                ).createAdmin(
                        "Replacement Name",
                        email,
                        UUID.randomUUID().toString().toCharArray()
                )
        );

        assertEquals(before, studentSnapshot(email));
        assertEquals("STUDENT", login(email, password)
                .path("user")
                .path("role")
                .asText());
    }

    @Test
    void adminEndpointRemainsUnauthorizedWithoutASession() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard/overview"))
                .andExpect(status().isUnauthorized());
    }

    private JsonNode login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginPayload(email, password)
                        )))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(
                result.getResponse().getContentAsString()
        );
    }

    private String studentSnapshot(String email) {
        return jdbcTemplate.queryForObject(
                """
                        SELECT CONCAT(user_id, '|', name, '|', email, '|', role)
                        FROM users
                        WHERE email = ?
                        """,
                String.class,
                email
        );
    }

    private record LoginPayload(String email, String password) {
    }
}
