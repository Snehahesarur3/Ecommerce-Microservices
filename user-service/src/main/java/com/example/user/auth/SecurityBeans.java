package com.example.user.auth;

import com.example.user.user.User;
import com.example.user.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class SecurityBeans {

    private static final Logger log = LoggerFactory.getLogger(SecurityBeans.class);

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Creates the demo admin account on first start, so the storefront's Admin tab can be used. */
    @Bean
    public ApplicationRunner seedAdmin(UserRepository users, BCryptPasswordEncoder encoder,
                                       @Value("${app.admin.email}") String email,
                                       @Value("${app.admin.password}") String password) {
        return args -> {
            String normalized = email.trim().toLowerCase();
            if (!users.existsByEmail(normalized)) {
                users.save(new User(normalized, "Store Admin", encoder.encode(password), "USER,ADMIN"));
                log.info("Created demo admin account {}", normalized);
            }
        };
    }
}
