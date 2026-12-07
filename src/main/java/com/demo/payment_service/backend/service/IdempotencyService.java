package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;

/**
 * Manages distributed idempotency for incoming payment requests using Redis.
 * <p>
 * Prevents duplicate transaction processing caused by terminal retries or network timeouts
 * by atomically locking a composite idempotency key for 24 hours and caching the resulting
 * AuthorizationResponse for subsequent identical requests.
 */
@Service
public class IdempotencyService {

    private static final Duration IN_PROGRESS_TTL = Duration.ofSeconds(60);
    private static final Duration IDEMPOTENCY_TTL = Duration.ofHours(24);
    private static final String IN_PROGRESS = "IN_PROGRESS";
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public IdempotencyService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * Build the idempotency key for Redis based on the format: idem:{merchantId}:{terminalIdempotencyKey}
     *
     * @return string that matches the format
     */
    public String generateKey(String requestId, AuthorizationRequest request) {
        boolean isIdemCheckInfoAvailable = request != null &&
                request.merchantId() != null && !request.merchantId().isBlank() &&
                request.idempotencyKey() != null && !request.idempotencyKey().isBlank();
        if (!isIdemCheckInfoAvailable) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.FORMAT_ERROR,
                    requestId,
                    "Invalid or incomplete request format"
            );
        }
        return "idem:" + request.merchantId() + ":" + request.idempotencyKey();
    }

    /**
     * Atomically attempts to acquire an idempotency lock for the given key.
     * If the key does not exist in Redis, it is set to "IN_PROGRESS" with a 60-second short TTL.
     * 60-second short TTL is used to cope with the case when a request sets a lock for a given key but never
     * finishes the process and never releases the lock, which will prevent later retries from working.
     * A 24-hour lock will be set once the process is completed using the saveResult() method.
     * and empty Optional is returned so the caller can proceed with processing.
     * If the key already exists, this method blocks and polls until the original request finishes
     * and returns its cached AuthorizationResponse.
     *
     * @param key the Redis idempotency key generated via generateKey(String, String)
     * @return empty Optional if this is the first request and the lock was acquired;
     * otherwise an Optional containing the cached AuthorizationResponse from the original request
     * @throws IllegalStateException if the original request does not complete within the polling window
     *                               or the waiting thread is interrupted
     */
    public Optional<AuthorizationResponse> checkAndLock(String requestId, String key) {
        Boolean isSet = redisTemplate.opsForValue()
                .setIfAbsent(key, IN_PROGRESS, IN_PROGRESS_TTL);

        if (Boolean.TRUE.equals(isSet)) {
            return Optional.empty();
        }

        // Duplicate request: wait for the first one to finish and return its saved response
        return Optional.of(waitForExistingResult(requestId, key));
    }

    /**
     * Stores the final serialized AuthorizationResponse in Redis under the idempotency key,
     * replacing the "IN_PROGRESS" marker for 24 hours.
     *
     * @param key      the Redis idempotency key
     * @param response the final payment or error response to cache for duplicate retries
     * @throws RuntimeException if serializing the response to JSON fails
     */
    public void saveResult(String key, AuthorizationResponse response) {
        try {
            redisTemplate.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(response),
                    IDEMPOTENCY_TTL
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize idempotent response", e);
        }
    }

    /**
     * Deletes the idempotency key from Redis to release the lock.
     * Should only be called when processing fails with an unexpected exception before an external
     * authorization request to external systems is fired, allowing the terminal to retry cleanly.
     *
     * @param key the Redis idempotency key to remove
     */
    public void releaseLock(String key) {
        redisTemplate.delete(key);
    }

    /**
     * Check Redis with the key up to 10 times for a duplicate request if the original request is still "IN_PROGRESS".
     *
     * @param key the Redis idempotency key to check
     * @return the deserialized AuthorizationResponse produced by the original request
     * @throws IllegalStateException if the original request is still processing after all retries
     *                               or the current thread is interrupted while sleeping
     * @throws RuntimeException      if deserializing the cached JSON response fails
     */
    private AuthorizationResponse waitForExistingResult(String requestId, String key) {
        for (int i = 0; i < 10; i++) {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null && !IN_PROGRESS.equals(cached)) {
                try {
                    return objectMapper.readValue(cached, AuthorizationResponse.class);
                } catch (JacksonException e) {
                    throw new AuthorizationException(
                            HttpStatus.OK,
                            AuthResponseCode.DUPLICATE_TRANSMISSION,
                            requestId,
                            "Failed to deserialize cached response"
                    );
                }
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AuthorizationException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        AuthResponseCode.SYSTEM_MALFUNCTION,
                        requestId,
                        "Interrupted while waiting for duplicate request"
                );
            }
        }
        throw new AuthorizationException(
                HttpStatus.CONFLICT,
                AuthResponseCode.DUPLICATE_TRANSMISSION,
                requestId,
                "Transaction is still processing. Please retry shortly."
        );
    }
}




