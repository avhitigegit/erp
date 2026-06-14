package com.erp.platform.infrastructure;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SmsNotificationAdapter {

    private final NotificationRepository notificationRepository;

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void send(UUID notificationId, String body) {
        // SMS provider pluggable later — log only for now
        log.info("[SMS stub] notification={} body={}", notificationId, body);

        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setStatus("sent");
            n.setSentAt(Instant.now());
            notificationRepository.save(n);
        });
    }
}
