package com.labour.placement.config;

import com.labour.placement.model.User;
import com.labour.placement.repository.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Configuration
public class AdminBootstrap {
    @Bean
    ApplicationRunner provisionAdmin(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            String password = System.getenv("LABOUR_ADMIN_PASSWORD");
            if (password == null || password.isBlank()) return;
            String username = System.getenv("LABOUR_ADMIN_USERNAME");
            if (username == null || username.isBlank()) username = "admin";
            username = username.trim().toLowerCase(Locale.ROOT);
            if (!username.matches("[a-z0-9_]{3,50}")) {
                throw new IllegalStateException("Invalid bootstrap admin username");
            }
            if (users.existsByUsername(username)) {
                if (!"ADMIN".equals(users.findByUsername(username).orElseThrow().getRole())) {
                    throw new IllegalStateException("Bootstrap username belongs to a non-admin account");
                }
                return;
            }
            if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException("Admin password must have at least 12 characters and at most 72 UTF-8 bytes");
            }
            users.saveAndFlush(new User(username, encoder.encode(password), "System Administrator", "ADMIN"));
        };
    }
}
