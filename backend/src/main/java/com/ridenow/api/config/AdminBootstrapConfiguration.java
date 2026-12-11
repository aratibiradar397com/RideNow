package com.ridenow.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.ridenow.api.service.AdminBootstrapService;

@Component
@ConditionalOnProperty(name = "ridenow.admin.bootstrap.enabled", havingValue = "true")
public class AdminBootstrapConfiguration implements ApplicationRunner {
    private final AdminBootstrapService bootstrapService;
    private final String fullName;
    private final String email;
    private final String phoneNumber;
    private final String password;

    public AdminBootstrapConfiguration(
            AdminBootstrapService bootstrapService,
            @Value("${BOOTSTRAP_ADMIN_FULL_NAME:}") String fullName,
            @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String email,
            @Value("${BOOTSTRAP_ADMIN_PHONE:}") String phoneNumber,
            @Value("${BOOTSTRAP_ADMIN_PASSWORD:}") String password) {
        this.bootstrapService = bootstrapService;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        bootstrapService.createInitialAdmin(fullName, email, phoneNumber, password);
    }
}
