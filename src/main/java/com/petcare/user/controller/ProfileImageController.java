
package com.petcare.user.controller;

import com.petcare.storage.service.MinioStorageService;
import com.petcare.user.model.UserProfile;
import com.petcare.user.repository.UserProfileRepository;
import com.petcare.user.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.petcare.user.dto.response.ProfileImageUrlResponse;
import com.petcare.user.service.UserProfileService;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/me/profile-image")
@RequiredArgsConstructor
public class ProfileImageController {

    private final MinioStorageService storageService;
    private final UserProfileRepository userProfileRepository;
    private final UserProfileService userProfileService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadProfileImage(
            Authentication authentication,
            @RequestParam("file") MultipartFile file) throws Exception {

        UUID userId = UUID.fromString(authentication.getName());

        if (file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select an image"
            );
        }

        String contentType = file.getContentType();

        if (contentType == null ||
                !contentType.matches("image/(jpeg|png|webp)")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only JPEG, PNG and WebP images are allowed"
            );
        }

        UserProfile profile = userProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User profile not found"
                ));

        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported image format"
            );
        };

        String objectKey = "users/" + userId +
                "/profile/" + UUID.randomUUID() + extension;

        try {
            storageService.uploadFile(objectKey, file);
        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to upload profile image"
            );
        }

        String oldImageKey = profile.getProfileImageUrl();

        profile.setProfileImageUrl(objectKey);
        userProfileRepository.save(profile);

        // Delete previous image after new image has been saved
        if (oldImageKey != null && !oldImageKey.isBlank()) {
            try {
                storageService.deleteFile(oldImageKey);
            } catch (Exception ignored) {
                // Log this failure in production for cleanup
            }
        }

        return ResponseEntity.ok(
                Map.of(
                        "message", "Profile image uploaded successfully",
                        "objectKey", objectKey
                )
        );
    }


    @GetMapping
    public ResponseEntity<ProfileImageUrlResponse> getProfileImageUrl(
            Authentication authentication) {

        UUID userId = UUID.fromString(authentication.getName());

        ProfileImageUrlResponse response =
                userProfileService.getMyProfileImageUrl(userId);

        return ResponseEntity.ok(response);
    }

}
