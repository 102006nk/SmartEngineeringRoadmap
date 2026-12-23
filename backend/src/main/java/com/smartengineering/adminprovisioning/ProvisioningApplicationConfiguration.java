package com.smartengineering.adminprovisioning;

import com.smartengineering.backend.auth.PasswordEncoderConfiguration;
import com.smartengineering.backend.auth.UserAccountDAO;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration(
        exclude = HibernateJpaAutoConfiguration.class,
        excludeName = {
                "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration",
                "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration",
                "org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration"
        }
)
@Import({
        UserAccountDAO.class,
        PasswordEncoderConfiguration.class
})
public class ProvisioningApplicationConfiguration {
}
