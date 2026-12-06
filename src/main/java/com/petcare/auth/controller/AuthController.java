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
import com.petcare.auth.dto.request.LoginOtpRequest;
import com.petcare.auth.dto.request.LoginOtpVerificationRequest;
import com.petcare.auth.dto.response.LoginResponse;
import com.petcare.auth.service.LoginService;
import com.petcare.auth.dto.request.RefreshTokenRequest;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegistrationService registrationService;
    private final EmailVerificationService emailVerificationService;
    private final LoginService loginService;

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

    // Request login OTP

    @PostMapping("/login/request-otp")
    public ResponseEntity<String> requestLoginOtp(
            @Valid @RequestBody LoginOtpRequest request) {

        loginService.requestOtp(request.getEmail());

        return ResponseEntity.ok(
                "If the account is eligible, a login OTP will be sent."
        );
    }


// Verify login OTP

    @PostMapping("/login/verify-otp")
    public ResponseEntity<LoginResponse> verifyLoginOtp(
            @Valid @RequestBody LoginOtpVerificationRequest request) {

        LoginResponse response = loginService.verifyOtp(
                request.getEmail(),
                request.getOtp()
        );

        return ResponseEntity.ok(response);
    }
    // Refresh access token

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {

        LoginResponse response = loginService.refresh(
                request.getRefreshToken()
        );

        return ResponseEntity.ok(response);
    }


// Logout

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody RefreshTokenRequest request) {

        loginService.logout(request.getRefreshToken());

        return ResponseEntity.noContent().build();
    }
}