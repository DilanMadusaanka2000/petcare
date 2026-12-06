package com.petcare.common.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class SecureTestController {

    @GetMapping("/api/v1/secure-test")
    public Map<String, String> secureTest(
            Authentication authentication) {

        return Map.of(
                "message", "You are authenticated!",
                "userId", authentication.getName()
        );
    }
}