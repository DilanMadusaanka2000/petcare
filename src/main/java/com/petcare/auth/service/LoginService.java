package com.petcare.auth.service;

import com.petcare.auth.dto.response.LoginResponse;

import com.petcare.auth.security.JwtService;
import com.petcare.auth.security.RefreshTokenService;

import com.petcare.user.model.User;
import com.petcare.user.model.UserStatus;
import com.petcare.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoginService {

    private final LoginOtpService loginOtpService;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    private final UserRepository userRepository;


    // Request login OTP

    public void requestOtp(String email) {

        loginOtpService.requestLoginOtp(email);
    }


    // Verify OTP and create login session

    public LoginResponse verifyOtp(String email, String otp) {

        User user = loginOtpService.verifyLoginOtp(email, otp);

        return createLoginResponse(user, "Login successful");
    }


    // Refresh access token

    public LoginResponse refresh(String oldRefreshToken) {

        // Find user using existing refresh token
        UUID userId = refreshTokenService.findUserId(oldRefreshToken);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User account not found"
                ));

        // Check user account status
        if (user.getStatus() != UserStatus.ACTIVE
                || !user.isEmailVerified()) {

            refreshTokenService.revokeRefreshToken(oldRefreshToken);

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is not active"
            );
        }

        // Rotate refresh token
        String newRefreshToken =
                refreshTokenService.rotateRefreshToken(
                        oldRefreshToken,
                        userId
                );

        // Generate new access token
        String newAccessToken = jwtService.generateAccessToken(
                user.getId(),
                user.getEmail()
        );

        return new LoginResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                jwtService.getAccessTokenExpirySeconds(),
                refreshTokenService.getRefreshTokenExpirySeconds(),
                "Token refreshed successfully"
        );
    }


    // Logout

    public void logout(String refreshToken) {

        refreshTokenService.revokeRefreshToken(refreshToken);
    }


    private LoginResponse createLoginResponse(
            User user,
            String message
    ) {

        String accessToken = jwtService.generateAccessToken(
                user.getId(),
                user.getEmail()
        );

        String refreshToken =
                refreshTokenService.createRefreshToken(user.getId());

        return new LoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessTokenExpirySeconds(),
                refreshTokenService.getRefreshTokenExpirySeconds(),
                message
        );
    }
}