package com.stockflow.procurement.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.procurement.entity.PoIdempotencyRecord;
import com.stockflow.procurement.exception.ProcurementException;
import com.stockflow.procurement.repository.PoIdempotencyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class PoIdempotencyService {

    private final PoIdempotencyRepository repo;
    private final ObjectMapper objectMapper;

    public PoIdempotencyService(PoIdempotencyRepository repo, ObjectMapper objectMapper) {
        this.repo = repo;
        this.objectMapper = objectMapper;
    }

    public String hashRequest(Object payload) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(payload);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(json);
            return HexFormat.of().formatHex(digest);
        } catch (JsonProcessingException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Failed to hash request payload", e);
        }
    }

    public <T> Optional<T> findReplay(String key, String operationType, String requestHash, Class<T> responseType) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        Optional<PoIdempotencyRecord> existing = repo.findByIdempotencyKeyAndOperationType(key.trim(), operationType);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        PoIdempotencyRecord rec = existing.get();
        if (!rec.getRequestHash().equals(requestHash)) {
            throw new ProcurementException(
                    "IDEMPOTENCY_CONFLICT",
                    "Idempotency-Key was already used with a different request payload",
                    HttpStatus.CONFLICT
            );
        }
        try {
            return Optional.of(objectMapper.readValue(rec.getResponsePayload(), responseType));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize cached idempotent response", e);
        }
    }

    public void saveRecord(String key, String operationType, String requestHash, int status, Object response) {
        if (key == null || key.isBlank()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(response);
            repo.save(new PoIdempotencyRecord(key.trim(), operationType, requestHash, status, json, Instant.now().plus(Duration.ofHours(24))));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize idempotent response", e);
        }
    }
}
