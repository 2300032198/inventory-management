package com.stockflow.product.storage;

import com.stockflow.product.config.ProductProperties;
import com.stockflow.product.exception.ProductException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Local filesystem image storage adapter for development.
 * Replace with an S3/GCS adapter implementing {@link ProductImageStorage} in production.
 */
@Component
public class LocalProductImageStorage implements ProductImageStorage {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp"
    );
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path rootDir;
    private final String publicBaseUrl;

    public LocalProductImageStorage(ProductProperties properties) {
        this.rootDir = Path.of(properties.storage().localDir()).toAbsolutePath().normalize();
        String base = properties.storage().publicBaseUrl();
        this.publicBaseUrl = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    @Override
    public StoredImage store(String productId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ProductException(HttpStatus.BAD_REQUEST, "IMAGE_EMPTY", "Uploaded image file is empty.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ProductException(HttpStatus.PAYLOAD_TOO_LARGE, "IMAGE_TOO_LARGE", "Image must not exceed 5 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new ProductException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "IMAGE_TYPE_INVALID",
                    "Only JPEG, PNG, and WebP images are supported.");
        }

        String ext = switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String safeFileName = sanitizeFileName(file.getOriginalFilename(), "product" + ext);
        String storageKey = productId + "-" + UUID.randomUUID() + ext;

        try {
            Files.createDirectories(rootDir);
            Path target = rootDir.resolve(storageKey).normalize();
            if (!target.startsWith(rootDir)) {
                throw new ProductException(HttpStatus.BAD_REQUEST, "IMAGE_PATH_INVALID", "Invalid storage path.");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredImage(storageKey, publicBaseUrl + "/" + storageKey, contentType, safeFileName, file.getSize());
        } catch (IOException ex) {
            throw new ProductException(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_STORE_FAILED",
                    "Failed to store product image.");
        }
    }

    @Override
    public Resource load(String storageKey) {
        if (storageKey == null || storageKey.isBlank() || storageKey.contains("..") || storageKey.contains("/")) {
            throw new ProductException(HttpStatus.BAD_REQUEST, "IMAGE_KEY_INVALID", "Invalid image key.");
        }
        Path target = rootDir.resolve(storageKey).normalize();
        if (!target.startsWith(rootDir) || !Files.exists(target)) {
            throw new ProductException(HttpStatus.NOT_FOUND, "IMAGE_NOT_FOUND", "Product image not found.");
        }
        try {
            return new UrlResource(target.toUri());
        } catch (MalformedURLException ex) {
            throw new ProductException(HttpStatus.NOT_FOUND, "IMAGE_NOT_FOUND", "Product image not found.");
        }
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank() || storageKey.contains("..") || storageKey.contains("/")) {
            return;
        }
        try {
            Path target = rootDir.resolve(storageKey).normalize();
            if (target.startsWith(rootDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup of replaced local image file
        }
    }

    private String sanitizeFileName(String original, String fallback) {
        if (original == null || original.isBlank()) {
            return fallback;
        }
        String base = Path.of(original).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        return base.length() > 255 ? base.substring(0, 255) : base;
    }
}
