package com.erp.platform.infrastructure;

import com.erp.platform.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    List<Notification> findByStatus(String status);

    Page<Notification> findByRecipientUserId(UUID recipientUserId, Pageable pageable);
}
