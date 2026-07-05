package com.miniarm.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Wires shared infrastructure beans (password encoder + JWT properties). */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class AppConfig {

    /** BCrypt strength 10 - good default; upgrade to 12 in prod when CPU permits. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
