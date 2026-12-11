package com.petcare.user.service;

import com.petcare.auth.service.RegistrationTokenService;
import com.petcare.storage.service.MinioStorageService;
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
import com.petcare.user.dto.request.UserProfileUpdateRequest;
import com.petcare.user.dto.response.UserProfileResponse;
import com.petcare.user.model.User;
import com.petcare.user.model.UserProfile;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.petcare.storage.service.MinioStorageService;
import com.petcare.user.dto.response.ProfileImageUrlResponse;


import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;

    private final UserProfileRepository userProfileRepository;

    private final RegistrationTokenService registrationTokenService;

    private final MinioStorageService storageService;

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


    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(UUID userId) {

        // Find the user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        // Find the user's profile
        UserProfile profile = userProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User profile not found"
                ));

        // Convert entity data into response DTO
        return new UserProfileResponse(
                user.getId(),
                profile.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDisplayName(),
                profile.getDateOfBirth(),
                profile.getProfileImageUrl(),
                user.getStatus().name()
        );
    }


    @Transactional
    public UserProfileResponse updateMyProfile(
            UUID userId,
            UserProfileUpdateRequest request) {

        // Find the logged-in user's profile
        UserProfile profile = userProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User profile not found"
                ));

        // Update profile fields
        profile.setFirstName(request.getFirstName().trim());
        profile.setLastName(request.getLastName().trim());

        // Use full name if display name is not provided
        String displayName = request.getDisplayName();

        if (displayName == null || displayName.isBlank()) {
            displayName = request.getFirstName().trim()
                    + " " + request.getLastName().trim();
        }

        profile.setDisplayName(displayName.trim());

        profile.setDateOfBirth(request.getDateOfBirth());
        profile.setProfileImageUrl(request.getProfileImageUrl());

        // Save updated profile
        UserProfile updatedProfile = userProfileRepository.save(profile);

        // Return response DTO
        User user = updatedProfile.getUser();

        return new UserProfileResponse(
                user.getId(),
                updatedProfile.getId(),
                user.getEmail(),
                user.getPhoneNumber(),
                updatedProfile.getFirstName(),
                updatedProfile.getLastName(),
                updatedProfile.getDisplayName(),
                updatedProfile.getDateOfBirth(),
                updatedProfile.getProfileImageUrl(),
                user.getStatus().name()
        );
    }



    public ProfileImageUrlResponse getMyProfileImageUrl(UUID userId) {

        UserProfile profile = userProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User profile not found"
                ));

        String imageKey = profile.getProfileImageUrl();

        if (imageKey == null || imageKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Profile image not found"
            );
        }

        try {
            String imageUrl = storageService.generateDownloadUrl(imageKey);

            return new ProfileImageUrlResponse(
                    imageUrl,
                    900
            );

        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to generate profile image URL"
            );
        }
    }


}