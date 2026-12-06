package com.petcare.auth.service;

import com.petcare.auth.dto.response.LoginResponse;
import com.petcare.auth.security.JwtService;
import com.petcare.user.model.User;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginService {

    private final LoginOtpService loginOtpService;

    private final JwtService jwtService;


    public void requestOtp(String email) {

        loginOtpService.requestLoginOtp(email);
    }


    public LoginResponse verifyOtp(String email, String otp) {

        // Verify OTP and retrieve authenticated user
        User user = loginOtpService.verifyLoginOtp(email, otp);

        // Generate JWT
        String accessToken = jwtService.generateAccessToken(
                user.getId(),
                user.getEmail()
        );

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpirySeconds(),
                "Login successful"
        );
    }
}