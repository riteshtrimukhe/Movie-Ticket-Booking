package com.example.moviebooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

import org.springframework.scheduling.annotation.EnableScheduling;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.example.moviebooking.repository.UserRepository;
import com.example.moviebooking.entity.User;
import com.example.moviebooking.entity.Role;

@SpringBootApplication
@EnableCaching
@EnableScheduling
public class MovieBookingApplication {
    public static void main(String[] args) {
        SpringApplication.run(MovieBookingApplication.class, args);
    }

    @Bean
    public CommandLineRunner initAdminUser(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            userRepository.findByUsername("admin").ifPresentOrElse(
                existingUser -> {
                    existingUser.setPassword(passwordEncoder.encode("password"));
                    existingUser.setRole(Role.ROLE_ADMIN);
                    userRepository.save(existingUser);
                    System.out.println(">>> Existing 'admin' user updated with correct password and ROLE_ADMIN!");
                },
                () -> {
                    User admin = User.builder()
                            .username("admin")
                            .email("admin@gmail.com")
                            .password(passwordEncoder.encode("password"))
                            .role(Role.ROLE_ADMIN)
                            .build();
                    userRepository.save(admin);
                    System.out.println(">>> New admin user 'admin' created successfully on startup!");
                }
            );
        };
    }
}
