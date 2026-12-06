package com.smartengineering.backend.auth;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminSecurityTests.AdminProbeController.class)
@Import({
        SecurityConfiguration.class,
        AdminSecurityTests.TestSecurityConfiguration.class
})
class AdminSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SessionTokenService sessionTokenService;

    @MockitoBean
    private UserAccountDAO userAccountDAO;

    @BeforeEach
    void setUpTokenRoles() {
        when(sessionTokenService.findUser("student-token"))
                .thenReturn(Optional.of(new AuthenticatedUser(
                        1,
                        "Student",
                        "student@example.test",
                        "STUDENT"
                )));
        when(sessionTokenService.findUser("admin-token"))
                .thenReturn(Optional.of(new AuthenticatedUser(
                        2,
                        "Admin",
                        "admin@example.test",
                        "ADMIN"
                )));
    }

    @Test
    void unauthenticatedRequestToAdminEndpointIsUnauthorized()
            throws Exception {
        mockMvc.perform(get("/api/admin/security-probe"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentRequestToAdminEndpointIsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/security-probe")
                        .header("Authorization", "Bearer student-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminRequestToAdminEndpointIsAllowed() throws Exception {
        mockMvc.perform(get("/api/admin/security-probe")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(content().string("admin access granted"));
    }

    @RestController
    static class AdminProbeController {

        @GetMapping("/api/admin/security-probe")
        String checkAccess() {
            return "admin access granted";
        }
    }

    @TestConfiguration
    @EnableWebSecurity
    static class TestSecurityConfiguration {

        @Bean
        AdminProbeController adminProbeController() {
            return new AdminProbeController();
        }
    }
}
