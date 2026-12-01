package com.demo.payment_service.backend.service;

import com.demo.payment_service.common.dto.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private ApiResponse mockResponse;

    private IdempotencyService idempotencyService;

    private static final String TEST_KEY = "idem:MERCH_01:UUID_123";
    private static final Duration EXPECTED_IN_PROGRESS_TTL = Duration.ofSeconds(60);
    private static final Duration EXPECTED_IDEMPOTENCY_TTL = Duration.ofHours(24);

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        idempotencyService = new IdempotencyService(redisTemplate, objectMapper);
    }

    @Test
    void generateKey_shouldFormatKeyWithPrefixMerchantIdAndTerminalKey() {
        // Arrange
        String merchantId = "MERCH_01";
        String terminalKey = "UUID_123";

        // Act
        String key = idempotencyService.generateKey(merchantId, terminalKey);

        // Assert
        assertEquals("idem:MERCH_01:UUID_123", key);
    }

    @Test
    void checkAndLock_whenFirstRequest_shouldAcquireLockAndReturnEmpty() {
        // Arrange
        when(valueOperations.setIfAbsent(TEST_KEY, "IN_PROGRESS", EXPECTED_IN_PROGRESS_TTL))
                .thenReturn(true);

        // Act
        Optional<ApiResponse> result = idempotencyService.checkAndLock(TEST_KEY);

        // Assert
        assertTrue(result.isEmpty());
        verify(valueOperations, never()).get(anyString());
    }

    @Test
    void checkAndLock_whenDuplicateAndAlreadyCompleted_shouldReturnCachedResponseImmediately() {
        // Arrange
        String cachedJson = "{\"status\":\"APPROVED\"}";
        when(valueOperations.setIfAbsent(TEST_KEY, "IN_PROGRESS", EXPECTED_IN_PROGRESS_TTL))
                .thenReturn(false);
        when(valueOperations.get(TEST_KEY)).thenReturn(cachedJson);
        when(objectMapper.readValue(cachedJson, ApiResponse.class)).thenReturn(mockResponse);

        // Act
        Optional<ApiResponse> result = idempotencyService.checkAndLock(TEST_KEY);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(mockResponse, result.get());
        verify(valueOperations, times(1)).get(TEST_KEY);
    }

    @Test
    void checkAndLock_whenDuplicateInitiallyInProgressThenCompletes_shouldCheckAndReturnResponse() {
        // Arrange
        String cachedJson = "{\"status\":\"APPROVED\"}";
        when(valueOperations.setIfAbsent(TEST_KEY, "IN_PROGRESS", EXPECTED_IN_PROGRESS_TTL))
                .thenReturn(false);
        when(valueOperations.get(TEST_KEY)).thenReturn("IN_PROGRESS", cachedJson);
        when(objectMapper.readValue(cachedJson, ApiResponse.class)).thenReturn(mockResponse);

        // Act
        Optional<ApiResponse> result = idempotencyService.checkAndLock(TEST_KEY);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(mockResponse, result.get());
        verify(valueOperations, times(2)).get(TEST_KEY);
    }

    @Test
    void checkAndLock_whenDuplicateStaysInProgressUntilTimeout_shouldThrowIllegalStateException() {
        // Arrange
        when(valueOperations.setIfAbsent(TEST_KEY, "IN_PROGRESS", EXPECTED_IN_PROGRESS_TTL))
                .thenReturn(false);
        when(valueOperations.get(TEST_KEY)).thenReturn("IN_PROGRESS");

        // Act & Assert
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> idempotencyService.checkAndLock(TEST_KEY)
        );
        assertEquals("Transaction is still processing", exception.getMessage());
        verify(valueOperations, times(10)).get(TEST_KEY);
    }

    @Test
    void checkAndLock_whenDeserializationFails_shouldThrowRuntimeException() {
        // Arrange
        String corruptJson = "{bad-json";
        when(valueOperations.setIfAbsent(TEST_KEY, "IN_PROGRESS", EXPECTED_IN_PROGRESS_TTL))
                .thenReturn(false);
        when(valueOperations.get(TEST_KEY)).thenReturn(corruptJson);
        when(objectMapper.readValue(corruptJson, ApiResponse.class))
                .thenThrow(mock(JacksonException.class));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> idempotencyService.checkAndLock(TEST_KEY)
        );
        assertEquals("Failed to deserialize cached response", exception.getMessage());
    }

    @Test
    void saveResult_shouldSerializeAndStoreResponseWith24HourTtl() {
        // Arrange
        String serializedJson = "{\"status\":\"APPROVED\"}";
        when(objectMapper.writeValueAsString(mockResponse)).thenReturn(serializedJson);

        // Act
        idempotencyService.saveResult(TEST_KEY, mockResponse);

        // Assert
        verify(valueOperations).set(TEST_KEY, serializedJson, EXPECTED_IDEMPOTENCY_TTL);
    }

    @Test
    void saveResult_whenSerializationFails_shouldThrowRuntimeException() {
        // Arrange
        when(objectMapper.writeValueAsString(mockResponse))
                .thenThrow(mock(JacksonException.class));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> idempotencyService.saveResult(TEST_KEY, mockResponse)
        );
        assertEquals("Failed to serialize idempotent response", exception.getMessage());
        verify(valueOperations, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void releaseLock_shouldDeleteKeyFromRedis() {
        // Arrange
        // TEST_KEY is already defined as a constant

        // Act
        idempotencyService.releaseLock(TEST_KEY);

        // Assert
        verify(redisTemplate).delete(TEST_KEY);
    }
}

