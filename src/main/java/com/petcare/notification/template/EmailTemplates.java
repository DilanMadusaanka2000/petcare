package com.petcare.notification.template;

public class EmailTemplates {

    private EmailTemplates() {
        // Prevent object creation
    }

    public static String verificationOtp(String otp, String appName) {

        return """
                Hello,

                Welcome to %s!

                Your email verification code is:

                %s

                This code expires in 5 minutes.

                If you did not request this code, please ignore this email.

                Regards,
                %s Team
                """.formatted(appName, otp, appName);
    }

    public static String verificationSubject() {
        return "PetCare - Email Verification";
    }
}