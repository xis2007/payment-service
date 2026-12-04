package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.model.AuthorizationRequestEntity;
import com.demo.payment_service.backend.repository.AuthorizationRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuthorizationRequestRepository authRepository;

    @InjectMocks
    private AuditService auditService;

    @Captor
    private ArgumentCaptor<AuthorizationRequestEntity> entityCaptor;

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
}
