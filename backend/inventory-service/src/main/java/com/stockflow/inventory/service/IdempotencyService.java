package com.stockflow.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.inventory.entity.IdempotencyRecord;
import com.stockflow.inventory.exception.InventoryException;
import com.stockflow.inventory.repository.IdempotencyRecordRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class IdempotencyService {
    private final IdempotencyRecordRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyRecordRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public String computeHash(Object payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(json.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalStateException("Failed to hash request payload", ex);
        }
    }

    public <T> Optional<T> checkExisting(String key, String operationType, String requestHash, Class<T> type) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        Optional<IdempotencyRecord> existing = repository.findByIdempotencyKeyAndOperationType(key.trim(), operationType);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        IdempotencyRecord record = existing.get();
        if (!record.getRequestHash().equals(requestHash)) {
            throw new InventoryException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED_DIFFERENT_PAYLOAD",
                    "Idempotency-Key was already used with a different request payload.");
        }
        try {
            return Optional.of(objectMapper.readValue(record.getResponsePayload(), type));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to deserialize cached idempotency response", ex);
        }
    }

    public void saveResult(String key, String operationType, String requestHash, int status, Object response) {
        if (key == null || key.isBlank()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(response);
            repository.save(new IdempotencyRecord(
                    key.trim(), operationType, requestHash, status, json,
                    Instant.now().plus(24, ChronoUnit.HOURS)
            ));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to save idempotency response", ex);
        }
    }
}
