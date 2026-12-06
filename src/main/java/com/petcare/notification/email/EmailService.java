package com.petcare.notification.email;

import com.petcare.notification.template.EmailTemplates;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.email.from-address}")
    private String fromAddress;

    @Value("${app.email.from-name}")
    private String fromName;

    public void sendVerificationOtp(String recipient, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(fromName + " <" + fromAddress + ">");
        message.setTo(recipient);

        message.setSubject(
                EmailTemplates.verificationSubject()
        );

        message.setText(
                EmailTemplates.verificationOtp(otp, fromName)
        );

        mailSender.send(message);
    }
}
