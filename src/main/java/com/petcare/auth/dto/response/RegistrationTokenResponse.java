package com.petcare.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RegistrationTokenResponse {

    private String registrationToken;

    private long expiresInSeconds;

    private String message;
}