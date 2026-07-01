package com.taskflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public void sendPasswordResetEmail(String toEmail, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Reset your TaskFlow password");
        message.setText(
                "Click the link below to reset your password (valid for 1 hour):\n\n"
                        + frontendUrl + "/reset-password?token=" + token
                        + "\n\nIf you didn't request this, you can safely ignore this email."
        );
        mailSender.send(message);
    }
}
