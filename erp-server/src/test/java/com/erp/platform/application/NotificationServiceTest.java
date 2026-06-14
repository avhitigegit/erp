package com.erp.platform.application;

import com.erp.platform.domain.AppSetting;
import com.erp.platform.domain.AppUser;
import com.erp.platform.domain.Notification;
import com.erp.platform.infrastructure.AppSettingRepository;
import com.erp.platform.infrastructure.AppUserRepository;
import com.erp.platform.infrastructure.EmailNotificationAdapter;
import com.erp.platform.infrastructure.NotificationRepository;
import com.erp.platform.infrastructure.SmsNotificationAdapter;
import com.erp.platform.web.dto.NotificationRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock NotificationRepository notificationRepo;
    @Mock AppUserRepository userRepo;
    @Mock AppSettingRepository settingRepo;
    @Mock EmailNotificationAdapter emailAdapter;
    @Mock SmsNotificationAdapter smsAdapter;
    @Mock CurrentUser currentUser;

    @InjectMocks NotificationService service;

    private final UUID companyId   = UUID.randomUUID();
    private final UUID recipientId = UUID.randomUUID();
    private final UUID notifId     = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        // ObjectMapper needs manual injection (not mocked)
        // ReflectionTestUtils is not needed — Mockito @InjectMocks handles it,
        // but ObjectMapper is not a mock, so inject via field directly.
        try {
            var field = NotificationService.class.getDeclaredField("objectMapper");
            field.setAccessible(true);
            field.set(service, new ObjectMapper());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        when(currentUser.getCompanyId()).thenReturn(companyId);
        when(notificationRepo.save(any())).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setId(notifId);
            return n;
        });
    }

    // ── email notifications ───────────────────────────────────────────────────────

    @Test
    void send_persistsNotification_andDispatchesEmail() {
        AppUser user = userWithEmail("alice@example.com");
        when(userRepo.findById(recipientId)).thenReturn(Optional.of(user));
        when(settingRepo.findByCompanyIdAndKey(eq(companyId), anyString()))
                .thenReturn(Optional.empty());

        service.send(new NotificationRequest(recipientId, "email", "approval.pending", Map.of()));

        ArgumentCaptor<Notification> cap = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepo).save(cap.capture());
        assertThat(cap.getValue().getChannel()).isEqualTo("email");
        assertThat(cap.getValue().getStatus()).isEqualTo("pending");
        assertThat(cap.getValue().getCompanyId()).isEqualTo(companyId);

        verify(emailAdapter).send(eq(notifId), eq("alice@example.com"), anyString(), anyString());
        verifyNoInteractions(smsAdapter);
    }

    @Test
    void send_usesTemplateFromSettings_withVariableInterpolation() {
        AppUser user = userWithEmail("bob@example.com");
        when(userRepo.findById(recipientId)).thenReturn(Optional.of(user));

        AppSetting template = new AppSetting();
        template.setValue("PR {docNumber} needs your approval");
        when(settingRepo.findByCompanyIdAndKey(companyId, "template.approval.pending"))
                .thenReturn(Optional.of(template));

        service.send(new NotificationRequest(
                recipientId, "email", "approval.pending",
                Map.of("docNumber", "PR-2026-0001")));

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailAdapter).send(any(), any(), any(), bodyCaptor.capture());
        assertThat(bodyCaptor.getValue()).isEqualTo("PR PR-2026-0001 needs your approval");
    }

    @Test
    void send_usesFallbackTemplate_whenSettingNotFound() {
        AppUser user = userWithEmail("carol@example.com");
        when(userRepo.findById(recipientId)).thenReturn(Optional.of(user));
        when(settingRepo.findByCompanyIdAndKey(eq(companyId), anyString()))
                .thenReturn(Optional.empty());

        service.send(new NotificationRequest(
                recipientId, "email", "approval.pending",
                Map.of("docNumber", "PR-2026-0001")));

        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailAdapter).send(any(), any(), any(), bodyCaptor.capture());
        assertThat(bodyCaptor.getValue())
                .contains("approval.pending")
                .contains("PR-2026-0001");
    }

    @Test
    void send_skipsEmailDispatch_whenUserHasNoEmail() {
        AppUser user = new AppUser();
        user.setEmail(null);
        when(userRepo.findById(recipientId)).thenReturn(Optional.of(user));
        when(settingRepo.findByCompanyIdAndKey(eq(companyId), anyString()))
                .thenReturn(Optional.empty());

        service.send(new NotificationRequest(recipientId, "email", "approval.pending", Map.of()));

        verify(notificationRepo).save(any());
        verifyNoInteractions(emailAdapter);
    }

    // ── sms notifications ─────────────────────────────────────────────────────────

    @Test
    void send_dispatchesSms_whenChannelIsSms() {
        when(settingRepo.findByCompanyIdAndKey(eq(companyId), anyString()))
                .thenReturn(Optional.empty());

        service.send(new NotificationRequest(recipientId, "sms", "approval.pending", Map.of()));

        verify(smsAdapter).send(eq(notifId), anyString());
        verifyNoInteractions(emailAdapter);
        verifyNoInteractions(userRepo);
    }

    // ── helpers ───────────────────────────────────────────────────────────────────

    private AppUser userWithEmail(String email) {
        AppUser u = new AppUser();
        u.setId(recipientId);
        u.setEmail(email);
        u.setUsername("testuser");
        u.setPasswordHash("hash");
        u.setStatus("active");
        u.setCompanyId(companyId);
        return u;
    }
}
