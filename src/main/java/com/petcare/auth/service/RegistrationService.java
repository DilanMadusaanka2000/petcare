package com.petcare.auth.service;

import com.petcare.auth.dto.request.RegistrationRequest;
import com.petcare.auth.dto.response.RegistrationResponse;
import com.petcare.user.model.User;
import com.petcare.user.model.UserStatus;
import com.petcare.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;

    @Transactional
    public RegistrationResponse register(RegistrationRequest request) {

        // Normalize email
        String email = request.getEmail()
                .trim()
                .toLowerCase();

        // Normalize phone number formatting
        String phoneNumber = request.getPhoneNumber()
                .trim();

        // Check existing email
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        // Check existing phone number
        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Phone number is already registered"
            );
        }

        // Create new user
        User user = new User();

        user.setEmail(email);
        user.setPhoneNumber(phoneNumber);

        user.setStatus(UserStatus.PENDING_VERIFICATION);
        user.setEmailVerified(false);

        // Save user in PostgreSQL
        User savedUser = userRepository.save(user);

        // Return response
        return new RegistrationResponse(
                savedUser.getId(),
                "Registration initiated successfully"
        );
    }
}