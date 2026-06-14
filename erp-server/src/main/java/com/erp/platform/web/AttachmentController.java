package com.erp.platform.web;

import com.erp.platform.application.AttachmentService;
import com.erp.platform.web.dto.AttachmentDto;
import com.erp.platform.web.dto.ConfirmUploadRequest;
import com.erp.platform.web.dto.UploadUrlRequest;
import com.erp.platform.web.dto.UploadUrlResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping("/upload-url")
    public ResponseEntity<UploadUrlResponse> generateUploadUrl(
            @Valid @RequestBody UploadUrlRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(attachmentService.generateUploadUrl(request));
    }

    @PostMapping("/{id}/confirm")
    public AttachmentDto confirmUpload(
            @PathVariable UUID id,
            @Valid @RequestBody ConfirmUploadRequest request) {
        return attachmentService.confirmUpload(id, request.sizeBytes());
    }

    @GetMapping("/{id}/download-url")
    public Map<String, String> downloadUrl(@PathVariable UUID id) {
        return Map.of("url", attachmentService.generateDownloadUrl(id));
    }

    @GetMapping
    public List<AttachmentDto> list(
            @RequestParam String ownerType,
            @RequestParam UUID ownerId) {
        return attachmentService.listAttachments(ownerType, ownerId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        attachmentService.deleteAttachment(id);
    }
}
