package com.petcare.auth.service;

import com.petcare.auth.dto.request.RegistrationRequest;
import com.petcare.auth.dto.response.RegistrationResponse;
import com.petcare.user.model.User;
import com.petcare.user.model.UserStatus;
import com.petcare.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;

    private final EmailVerificationService emailVerificationService;

    public RegistrationResponse register(RegistrationRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase();

        String phoneNumber = request.getPhoneNumber().trim();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        if (userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Phone number is already registered"
            );
        }

        User user = new User();

        user.setEmail(email);
        user.setPhoneNumber(phoneNumber);
        user.setStatus(UserStatus.PENDING_VERIFICATION);
        user.setEmailVerified(false);

        // Save the pending user first.
        User savedUser = userRepository.save(user);

        // Generate and send the email OTP.
        emailVerificationService.sendInitialOtp(savedUser);

        return new RegistrationResponse(
                savedUser.getId(),
                "Verification OTP sent successfully"
        );
    }
}