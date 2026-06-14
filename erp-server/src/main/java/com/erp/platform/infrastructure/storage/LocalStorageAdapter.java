package com.erp.platform.infrastructure.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
@Profile({"local", "test"})
public class LocalStorageAdapter implements StoragePort {

    @Value("${app.storage.local-base-url:http://localhost:8080/api}")
    private String baseUrl;

    @Override
    public String presignedPut(String s3Key, String contentType) {
        return baseUrl + "/attachments/local-upload?key=" +
               URLEncoder.encode(s3Key, StandardCharsets.UTF_8);
    }

    @Override
    public String presignedGet(String s3Key) {
        return baseUrl + "/attachments/local-download?key=" +
               URLEncoder.encode(s3Key, StandardCharsets.UTF_8);
    }

    @Override
    public void delete(String s3Key) {
        try {
            Path path = resolveStoragePath(s3Key);
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to delete local file: " + s3Key, e);
        }
    }

    public static Path resolveStoragePath(String s3Key) {
        // Replace forward slashes with system separator for local file system
        String[] parts = s3Key.split("/");
        Path base = Paths.get("uploads");
        for (String part : parts) {
            base = base.resolve(part);
        }
        return base;
    }
}
