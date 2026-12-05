package com.petcare.user.controller;

import com.petcare.user.dto.request.UserProfileCreateRequest;
import com.petcare.user.dto.response.UserProfileResponse;
import com.petcare.user.service.UserProfileService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @PostMapping("/profile")
    public ResponseEntity<UserProfileResponse> createProfile(

            @RequestHeader("Authorization") String authorizationHeader,

            @Valid @RequestBody UserProfileCreateRequest request) {

        // Extract token from Authorization header
        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authorization header"
            );
        }

        String registrationToken =
                authorizationHeader.substring(7).trim();

        UserProfileResponse response =
                userProfileService.createProfile(
                        registrationToken,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}