package com.petcare.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class RegistrationResponse {

    private UUID registrationId;

    private String message;
}