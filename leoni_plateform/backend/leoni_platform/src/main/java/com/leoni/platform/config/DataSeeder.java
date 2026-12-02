package com.leoni.platform.config;

import com.leoni.platform.entity.Role;
import com.leoni.platform.entity.User;
import com.leoni.platform.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedAdmin(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            String newAdminEmail = "mahmoud.hollita@leoni.com";
            String oldAdminEmail = "admin@leoni.com";

            Optional<User> userWithNewEmail = users.findByEmailIgnoreCase(newAdminEmail);

            if (userWithNewEmail.isPresent()) {
                User admin = userWithNewEmail.get();
                admin.setRole(Role.ADMIN);
                admin.setMustChangePassword(false);

                if (admin.getPassword() == null || admin.getPassword().isBlank()) {
                    admin.setPassword(encoder.encode("Admin12345@"));
                }

                users.save(admin);
                return;
            }

            Optional<User> oldAdmin = users.findByEmailIgnoreCase(oldAdminEmail);

            if (oldAdmin.isPresent()) {
                User admin = oldAdmin.get();
                admin.setEmail(newAdminEmail);
                admin.setRole(Role.ADMIN);
                admin.setMustChangePassword(false);

                if (admin.getPassword() == null || admin.getPassword().isBlank()) {
                    admin.setPassword(encoder.encode("Admin12345@"));
                }

                users.save(admin);
                return;
            }

            User admin = new User();
            admin.setEmail(newAdminEmail);
            admin.setPassword(encoder.encode("Admin12345@"));
            admin.setRole(Role.ADMIN);
            admin.setMustChangePassword(false);
            users.save(admin);
        };
    }
}