package com.petcare.user.service;

import com.petcare.auth.service.RegistrationTokenService;

import com.petcare.user.dto.request.UserProfileCreateRequest;
import com.petcare.user.dto.response.UserProfileResponse;

import com.petcare.user.model.User;
import com.petcare.user.model.UserProfile;
import com.petcare.user.model.UserStatus;

import com.petcare.user.repository.UserProfileRepository;
import com.petcare.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;

    private final UserProfileRepository userProfileRepository;

    private final RegistrationTokenService registrationTokenService;

    @Transactional
    public UserProfileResponse createProfile(
            String registrationToken,
            UserProfileCreateRequest request) {

        // Step 1: Validate and consume registration token
        UUID userId = registrationTokenService.consumeToken(
                registrationToken
        );

        // Step 2: Find the user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User registration not found"
                ));

        // Step 3: Check email verification
        if (!user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Email verification is required"
            );
        }

        // Step 4: Check account status
        if (user.getStatus() != UserStatus.PENDING_VERIFICATION) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User account cannot be activated"
            );
        }

        // Step 5: Prevent duplicate profiles
        if (userProfileRepository.existsByUser_Id(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User profile already exists"
            );
        }

        // Step 6: Create profile
        UserProfile profile = new UserProfile();

        profile.setUser(user);
        profile.setFirstName(request.getFirstName().trim());
        profile.setLastName(request.getLastName().trim());

        String displayName = request.getDisplayName();

        if (displayName == null || displayName.isBlank()) {
            displayName = request.getFirstName().trim()
                    + " " + request.getLastName().trim();
        }

        profile.setDisplayName(displayName.trim());
        profile.setDateOfBirth(request.getDateOfBirth());
        profile.setProfileImageUrl(request.getProfileImageUrl());

        // Step 7: Save profile
        UserProfile savedProfile =
                userProfileRepository.save(profile);

        // Step 8: Activate account
        user.setStatus(UserStatus.ACTIVE);

        userRepository.save(user);

        // Step 9: Return response
        return new UserProfileResponse(
                user.getId(),
                savedProfile.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                savedProfile.getFirstName(),
                savedProfile.getLastName(),
                savedProfile.getDisplayName(),
                savedProfile.getDateOfBirth(),
                savedProfile.getProfileImageUrl(),
                user.getStatus().name()
        );
    }
}