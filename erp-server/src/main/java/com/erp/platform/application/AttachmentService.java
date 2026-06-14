package com.erp.platform.application;

import com.erp.platform.domain.Attachment;
import com.erp.platform.infrastructure.AttachmentRepository;
import com.erp.platform.infrastructure.storage.StoragePort;
import com.erp.platform.web.dto.AttachmentDto;
import com.erp.platform.web.dto.UploadUrlRequest;
import com.erp.platform.web.dto.UploadUrlResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final AttachmentRepository attachmentRepo;
    private final StoragePort storagePort;
    private final CurrentUser currentUser;

    @Transactional
    public UploadUrlResponse generateUploadUrl(UploadUrlRequest request) {
        UUID companyId = currentUser.getCompanyId();
        String s3Key = companyId + "/" + request.ownerType() + "/" + request.ownerId()
                       + "/" + UUID.randomUUID() + "-" + sanitizeFilename(request.filename());

        String putUrl = storagePort.presignedPut(s3Key, request.contentType());

        Attachment attachment = new Attachment();
        attachment.setCompanyId(companyId);
        attachment.setOwnerType(request.ownerType());
        attachment.setOwnerId(request.ownerId());
        attachment.setS3Key(s3Key);
        attachment.setOriginalFilename(request.filename());
        attachment.setContentType(request.contentType());
        attachment.setUploadedBy(currentUser.getUserId());
        attachment.setUploadedAt(Instant.now());
        attachment = attachmentRepo.save(attachment);

        return new UploadUrlResponse(putUrl, attachment.getId(), s3Key);
    }

    @Transactional
    public AttachmentDto confirmUpload(UUID attachmentId, Long sizeBytes) {
        Attachment attachment = findOwned(attachmentId);
        attachment.setSizeBytes(sizeBytes);
        return toDto(attachmentRepo.save(attachment));
    }

    public String generateDownloadUrl(UUID attachmentId) {
        Attachment attachment = findOwned(attachmentId);
        return storagePort.presignedGet(attachment.getS3Key());
    }

    public List<AttachmentDto> listAttachments(String ownerType, UUID ownerId) {
        return attachmentRepo.findByOwnerTypeAndOwnerId(ownerType, ownerId)
                .stream().map(this::toDto).toList();
    }

    @Transactional
    public void deleteAttachment(UUID attachmentId) {
        Attachment attachment = findOwned(attachmentId);
        storagePort.delete(attachment.getS3Key());
        attachmentRepo.delete(attachment);
    }

    private Attachment findOwned(UUID attachmentId) {
        Attachment attachment = attachmentRepo.findById(attachmentId)
                .orElseThrow(() -> new EntityNotFoundException("Attachment not found: " + attachmentId));
        if (!attachment.getCompanyId().equals(currentUser.getCompanyId())) {
            throw new EntityNotFoundException("Attachment not found: " + attachmentId);
        }
        return attachment;
    }

    private AttachmentDto toDto(Attachment a) {
        return new AttachmentDto(
                a.getId(), a.getCompanyId(), a.getOwnerType(), a.getOwnerId(),
                a.getS3Key(), a.getOriginalFilename(), a.getContentType(),
                a.getSizeBytes(), a.getUploadedBy(), a.getUploadedAt());
    }

    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
