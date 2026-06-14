package com.erp.platform.web;

import com.erp.platform.infrastructure.storage.LocalStorageAdapter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@RestController
@Profile("local")
public class LocalFileController {

    /** Handles the raw PUT that the client sends to the "presigned" upload URL. */
    @PutMapping("/attachments/local-upload")
    public ResponseEntity<Void> upload(
            @RequestParam String key,
            HttpServletRequest request) throws IOException {
        Path path = LocalStorageAdapter.resolveStoragePath(key);
        Files.createDirectories(path.getParent());
        Files.write(path, request.getInputStream().readAllBytes());
        log.debug("Local upload saved: {}", path);
        return ResponseEntity.ok().build();
    }

    /** Serves files that were uploaded via the local adapter. */
    @GetMapping("/attachments/local-download")
    public ResponseEntity<byte[]> download(@RequestParam String key) throws IOException {
        Path path = LocalStorageAdapter.resolveStoragePath(key);
        if (!Files.exists(path)) {
            return ResponseEntity.notFound().build();
        }
        byte[] data = Files.readAllBytes(path);
        String contentType = Files.probeContentType(path);
        if (contentType == null) contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header("Content-Disposition",
                        "attachment; filename=\"" + path.getFileName() + "\"")
                .body(data);
    }
}
