package com.example.cinema.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    AdminBootstrap(AppUserRepository users, PasswordEncoder passwordEncoder,
                   @Value("${app.admin.username:}") String username,
                   @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() || password.isBlank()) {
            log.info("No bootstrap admin configured (ADMIN_USERNAME / ADMIN_PASSWORD not set).");
            return;
        }
        if (users.existsByRole(Role.ADMIN)) {
            return;                                   // already set up; changing config won't overwrite it
        }
        if (password.length() < 10) {
            throw new IllegalStateException("app.admin.password must be at least 10 characters");
        }
        users.save(new AppUser(username.trim(), passwordEncoder.encode(password), Role.ADMIN));
        log.info("Created bootstrap admin '{}'", username.trim());   // never log the password
    }
}