package com.miniarm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * MiniARM - Lightweight Automated Release Management System.
 * <p>
 * Entry point. Enables JPA auditing so {@code @CreatedDate} and
 * {@code @LastModifiedDate} timestamps are populated automatically.
 */
@SpringBootApplication
@EnableJpaAuditing
public class MiniArmApplication {

    public static void main(String[] args) {
        SpringApplication.run(MiniArmApplication.class, args);
    }
}
