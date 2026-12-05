package com.petcare.user.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class UserProfileResponse {

    private UUID userId;

    private UUID profileId;

    private String email;

    private String phoneNumber;

    private String firstName;

    private String lastName;

    private String displayName;

    private LocalDate dateOfBirth;

    private String profileImageUrl;

    private String status;
}