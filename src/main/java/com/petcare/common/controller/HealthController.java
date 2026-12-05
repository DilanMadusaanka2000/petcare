package com.petcare.common.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import javax.sql.DataSource;

@RestController
public class HealthController {

    @GetMapping("/api/v1/health")
    public String checkHealth() {
        return "PetCare API is running!";
    }

    @GetMapping("/api/v1/health/database")
    public String checkDatabase(
            javax.sql.DataSource dataSource) throws Exception {

        try (var connection = dataSource.getConnection()) {
            return "PostgreSQL connected successfully!";
        }
    }
}