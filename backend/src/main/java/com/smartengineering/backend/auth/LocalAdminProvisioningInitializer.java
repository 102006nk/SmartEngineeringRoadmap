package com.smartengineering.backend.auth;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

final class LocalAdminProvisioningInitializer
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        LocalAdminProvisioningGuard.validate(
                applicationContext.getEnvironment(),
                applicationContext
        );
    }
}
