package com.erp.platform.application;

import com.erp.platform.domain.Attachment;
import com.erp.platform.infrastructure.AttachmentRepository;
import com.erp.platform.infrastructure.storage.StoragePort;
import com.erp.platform.web.dto.UploadUrlRequest;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    @Mock AttachmentRepository attachmentRepo;
    @Mock StoragePort storagePort;
    @Mock CurrentUser currentUser;

    @InjectMocks AttachmentService service;

    private final UUID companyId = UUID.randomUUID();
    private final UUID userId    = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(currentUser.getCompanyId()).thenReturn(companyId);
        lenient().when(currentUser.getUserId()).thenReturn(userId);
    }

    // ── generateUploadUrl ─────────────────────────────────────────────────────────

    @Test
    void generateUploadUrl_createsAttachment_andReturnsPresignedUrl() {
        when(storagePort.presignedPut(anyString(), eq("application/pdf")))
                .thenReturn("https://s3.example.com/put-url");
        when(attachmentRepo.save(any())).thenAnswer(inv -> {
            Attachment a = inv.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });

        var result = service.generateUploadUrl(
                new UploadUrlRequest("PURCHASE_REQUISITION", UUID.randomUUID(),
                        "invoice.pdf", "application/pdf"));

        assertThat(result.presignedPutUrl()).isEqualTo("https://s3.example.com/put-url");
        assertThat(result.attachmentId()).isNotNull();
        assertThat(result.s3Key()).contains(companyId.toString());
        assertThat(result.s3Key()).contains("PURCHASE_REQUISITION");
        assertThat(result.s3Key()).endsWith("invoice.pdf");

        ArgumentCaptor<Attachment> cap = ArgumentCaptor.forClass(Attachment.class);
        verify(attachmentRepo).save(cap.capture());
        assertThat(cap.getValue().getCompanyId()).isEqualTo(companyId);
        assertThat(cap.getValue().getUploadedBy()).isEqualTo(userId);
        assertThat(cap.getValue().getSizeBytes()).isNull();
    }

    @Test
    void generateUploadUrl_sanitizesFilename() {
        when(storagePort.presignedPut(anyString(), anyString())).thenReturn("url");
        when(attachmentRepo.save(any())).thenAnswer(inv -> {
            Attachment a = inv.getArgument(0);
            a.setId(UUID.randomUUID());
            return a;
        });

        var result = service.generateUploadUrl(
                new UploadUrlRequest("PR", UUID.randomUUID(), "my file (1).pdf", "application/pdf"));

        assertThat(result.s3Key()).doesNotContain(" ").doesNotContain("(").doesNotContain(")");
    }

    // ── confirmUpload ─────────────────────────────────────────────────────────────

    @Test
    void confirmUpload_updatesSizeBytes() {
        Attachment a = attachment();
        when(attachmentRepo.findById(a.getId())).thenReturn(Optional.of(a));
        when(attachmentRepo.save(a)).thenReturn(a);

        var result = service.confirmUpload(a.getId(), 204_800L);

        assertThat(result.sizeBytes()).isEqualTo(204_800L);
        assertThat(a.getSizeBytes()).isEqualTo(204_800L);
        verify(attachmentRepo).save(a);
    }

    // ── generateDownloadUrl ───────────────────────────────────────────────────────

    @Test
    void generateDownloadUrl_returnsPresignedGetUrl() {
        Attachment a = attachment();
        when(attachmentRepo.findById(a.getId())).thenReturn(Optional.of(a));
        when(storagePort.presignedGet(a.getS3Key())).thenReturn("https://s3.example.com/get-url");

        String url = service.generateDownloadUrl(a.getId());

        assertThat(url).isEqualTo("https://s3.example.com/get-url");
    }

    // ── listAttachments ───────────────────────────────────────────────────────────

    @Test
    void listAttachments_returnsDtosForOwner() {
        UUID ownerId = UUID.randomUUID();
        when(attachmentRepo.findByOwnerTypeAndOwnerId("PR", ownerId))
                .thenReturn(List.of(attachment(), attachment()));

        var result = service.listAttachments("PR", ownerId);

        assertThat(result).hasSize(2);
        assertThat(result).allSatisfy(dto -> assertThat(dto.companyId()).isEqualTo(companyId));
    }

    // ── deleteAttachment ──────────────────────────────────────────────────────────

    @Test
    void deleteAttachment_removesFromStorageAndRepo() {
        Attachment a = attachment();
        when(attachmentRepo.findById(a.getId())).thenReturn(Optional.of(a));

        service.deleteAttachment(a.getId());

        verify(storagePort).delete(a.getS3Key());
        verify(attachmentRepo).delete(a);
    }

    @Test
    void deleteAttachment_throwsEntityNotFound_whenAttachmentNotFound() {
        UUID unknown = UUID.randomUUID();
        when(attachmentRepo.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteAttachment(unknown))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void deleteAttachment_throwsEntityNotFound_whenBelongsToDifferentCompany() {
        Attachment a = attachment();
        a.setCompanyId(UUID.randomUUID());  // different company
        when(attachmentRepo.findById(a.getId())).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> service.deleteAttachment(a.getId()))
                .isInstanceOf(EntityNotFoundException.class);
    }

    // ── helpers ───────────────────────────────────────────────────────────────────

    private Attachment attachment() {
        Attachment a = new Attachment();
        a.setId(UUID.randomUUID());
        a.setCompanyId(companyId);
        a.setOwnerType("PURCHASE_REQUISITION");
        a.setOwnerId(UUID.randomUUID());
        a.setS3Key(companyId + "/PURCHASE_REQUISITION/" + UUID.randomUUID() + "-doc.pdf");
        a.setOriginalFilename("doc.pdf");
        a.setContentType("application/pdf");
        a.setUploadedBy(userId);
        a.setUploadedAt(Instant.now());
        return a;
    }
}
