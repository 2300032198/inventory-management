package com.stockflow.product.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ProductImageStorage {

    StoredImage store(String productId, MultipartFile file);

    Resource load(String storageKey);

    void delete(String storageKey);

    record StoredImage(
            String storageKey,
            String url,
            String contentType,
            String fileName,
            long sizeBytes
    ) {
    }
}
