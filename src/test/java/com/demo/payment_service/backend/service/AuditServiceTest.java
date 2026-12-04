package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.model.AuthorizationRequestEntity;
import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.backend.repository.AuthorizationRequestRepository;
import com.demo.payment_service.backend.repository.AuthorizationTransactionRepository;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.TransactionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuthorizationRequestRepository authRepository;

    @Mock
    private AuthorizationTransactionRepository authTransactionRepository;

    @InjectMocks
    private AuditService auditService;

    @Captor
    private ArgumentCaptor<AuthorizationRequestEntity> entityCaptor;

    private AuthorizationTransactionEntity sampleEntity;

    @BeforeEach
    void setUp() {
        sampleEntity = AuthorizationTransactionEntity.builder()
                .transactionId(UUID.randomUUID())
                .requestId("req-12345")
                .correlationId("corr-67890")
                .merchantId("merch-001")
                .terminalId("term-001")
                .amount(new BigDecimal("100.50"))
                .currency("USD")
                .maskedPan("1234")
                .transactionStatus(TransactionStatus.CREATED)
                .authStatus(AuthStatus.INITIATED)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void recordNewRequest_ValidInputs_SavesExpectedEntity() {
        // Arrange
        String requestId = "req-12345";
        String correlationId = "corr-67890";
        String encryptedPayload = "eyJhbGciOiJSU0EtT0FFUCIsImVuYyI6IkEyNTZHQ00ifQ...";

        // Act
        auditService.recordNewAuthRequest(requestId, correlationId, encryptedPayload);

        // Assert
        verify(authRepository).save(entityCaptor.capture());
        AuthorizationRequestEntity savedEntity = entityCaptor.getValue();

        assertThat(savedEntity.getRequestId()).isEqualTo(requestId);
        assertThat(savedEntity.getCorrelationId()).isEqualTo(correlationId);
        assertThat(savedEntity.getEncryptedPayload()).isEqualTo(encryptedPayload);
    }

    @Test
    void recordNewRequest_InvalidInputs_RepositoryThrowsException() {
        // Arrange
        when(authRepository.save(any(AuthorizationRequestEntity.class)))
                .thenThrow(new DataAccessResourceFailureException("Database connection failed"));

        // Act & Assert
        assertThatThrownBy(() -> auditService.recordNewAuthRequest(
                "req-1",
                "corr-1",
                "encrypted-data")
        )
                .isInstanceOf(DataAccessResourceFailureException.class)
                .hasMessageContaining("Database connection failed");
    }

    @Test
    void recordNewAuthTransaction_shouldSaveEntityViaRepository() {
        // Arrange
        ArgumentCaptor<AuthorizationTransactionEntity> entityCaptor =
                ArgumentCaptor.forClass(AuthorizationTransactionEntity.class);

        // Act
        auditService.recordNewAuthTransaction(sampleEntity);

        // Assert
        verify(authTransactionRepository, times(1)).save(entityCaptor.capture());
        AuthorizationTransactionEntity capturedEntity = entityCaptor.getValue();
        assertSame(sampleEntity, capturedEntity);
        assertEquals("req-12345", capturedEntity.getRequestId());
    }

    @Test
    void recordNewAuthTransaction_whenRepositoryThrowsException_shouldPropagateException() {
        // Arrange
        when(authTransactionRepository.save(sampleEntity))
                .thenThrow(new DataIntegrityViolationException("Duplicate request_id"));

        // Act & Assert
        assertThrows(DataIntegrityViolationException.class, () -> {
            auditService.recordNewAuthTransaction(sampleEntity);
        });
        verify(authTransactionRepository, times(1)).save(sampleEntity);
    }

    @Test
    void recordNewAuthTransaction_shouldHaveRequiresNewTransactionalAnnotation() throws NoSuchMethodException {
        // Arrange
        Method method = AuditService.class.getMethod(
                "recordNewAuthTransaction", AuthorizationTransactionEntity.class);

        // Act
        Transactional transactional = method.getAnnotation(Transactional.class);

        // Assert
        assertEquals(Propagation.REQUIRES_NEW, transactional.propagation());
    }
}
