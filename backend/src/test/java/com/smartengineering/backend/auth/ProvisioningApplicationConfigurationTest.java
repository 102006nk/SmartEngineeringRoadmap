package com.smartengineering.backend.auth;

import javax.sql.DataSource;

import com.smartengineering.adminprovisioning.ProvisioningApplicationConfiguration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(
        classes = ProvisioningApplicationConfiguration.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("local-admin-provisioning")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:local_admin_provisioning_test",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.sql.init.mode=never"
})
class ProvisioningApplicationConfigurationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private UserAccountDAO userAccountDAO;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void loadsDatabaseAndExistingPasswordEncoderWithoutStartingWebContext() {
        assertFalse(applicationContext instanceof WebApplicationContext);
        assertNotNull(dataSource);
        assertNotNull(userAccountDAO);
        assertNotNull(passwordEncoder);
    }
}
