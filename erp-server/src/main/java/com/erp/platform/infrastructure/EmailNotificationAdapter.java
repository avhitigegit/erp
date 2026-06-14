package com.erp.platform.infrastructure;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationAdapter {

    private final JavaMailSender mailSender;
    private final NotificationRepository notificationRepository;

    @Value("${spring.mail.username:noreply@erp.local}")
    private String fromAddress;

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void send(UUID notificationId, String recipientEmail, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(recipientEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);

            notificationRepository.findById(notificationId).ifPresent(n -> {
                n.setStatus("sent");
                n.setSentAt(Instant.now());
                notificationRepository.save(n);
            });
        } catch (Exception e) {
            log.error("Failed to send email notification {}: {}", notificationId, e.getMessage());
            notificationRepository.findById(notificationId).ifPresent(n -> {
                n.setStatus("failed");
                n.setErrorMessage(e.getMessage());
                notificationRepository.save(n);
            });
        }
    }
}
