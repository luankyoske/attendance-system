package com.example.attendance.config;

import java.util.Set;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.attendance.domain.Role;
import com.example.attendance.domain.User;
import com.example.attendance.repository.RoleRepository;
import com.example.attendance.repository.UserRepository;

@Configuration
public class InitData {

    @Bean
    CommandLineRunner seed(RoleRepository roles, UserRepository users, PasswordEncoder enc) {
        return args -> {
            var rUser = roles.findByName("ROLE_USER").orElseGet(() -> roles.save(Role.builder().name("ROLE_USER").build()));
            var rAdmin = roles.findByName("ROLE_ADMIN").orElseGet(() -> roles.save(Role.builder().name("ROLE_ADMIN").build()));

            if (users.findByUsername("admin@example.com").isEmpty()) {
                users.save(User.builder()
                        .username("admin@example.com")
                        .password(enc.encode("Admin123!"))
                        .fullName("Administrator")
                        .roles(Set.of(rAdmin, rUser))
                        .build());
            }
            if (users.findByUsername("user@example.com").isEmpty()) {
                users.save(User.builder()
                        .username("user@example.com")
                        .password(enc.encode("User123!"))
                        .fullName("Normal User")
                        .roles(Set.of(rUser))
                        .build());
            }
        };
    }
}
