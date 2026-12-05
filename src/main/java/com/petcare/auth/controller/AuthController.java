package com.petcare.auth.controller;

import com.petcare.auth.dto.request.RegistrationRequest;
import com.petcare.auth.dto.response.RegistrationResponse;
import com.petcare.auth.service.RegistrationService;
import com.petcare.auth.dto.request.EmailVerificationRequest;
import com.petcare.auth.dto.response.RegistrationTokenResponse;
import com.petcare.auth.service.EmailVerificationService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegistrationService registrationService;
    private final EmailVerificationService emailVerificationService;

    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(
            @Valid @RequestBody RegistrationRequest request) {

        RegistrationResponse response =
                registrationService.register(request);

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(response);
    }

    @PostMapping("/verify-email")
    public ResponseEntity<RegistrationTokenResponse> verifyEmail(
            @Valid @RequestBody EmailVerificationRequest request) {

        String token = emailVerificationService.verifyEmail(
                request.getEmail(),
                request.getOtp()
        );

        RegistrationTokenResponse response =
                new RegistrationTokenResponse(
                        token,
                        900,
                        "Email verified successfully"
                );

        return ResponseEntity.ok(response);
    }
}