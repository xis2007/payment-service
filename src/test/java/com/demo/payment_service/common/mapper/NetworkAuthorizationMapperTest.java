package com.demo.payment_service.common.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.constants.TransactionType;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.NetworkAuthorizationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NetworkAuthorizationMapperTest {
    private NetworkAuthorizationMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new NetworkAuthorizationMapper();
    }

    @Test
    void toNetworkRequest_shouldMapAllFieldsAccurately() {
        // Arrange
        String requestId = "REQ-98765";
        String correlationId = "CORR-54321";
        UUID transactionId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

        AuthorizationTransactionEntity transaction = AuthorizationTransactionEntity.builder()
                .transactionId(transactionId)
                .build();

        AuthorizationRequest request = new AuthorizationRequest(
                "4111111111111234",
                "12/99",
                "123",
                "TEST HOLDER",
                new BigDecimal("29.50"),
                Currency.USD.toString(),
                "TERM-001",
                "MERCH-12345",
                "IDEM0001"
        );

        // Act
        NetworkAuthorizationRequest result = mapper.toNetworkRequest(
                requestId,
                correlationId,
                transaction,
                request
        );

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.requestId()).isEqualTo(requestId);
        assertThat(result.transactionId()).isEqualTo(transactionId.toString());
        assertThat(result.cardNumber()).isEqualTo("4111111111111234");
        assertThat(result.expiryDate()).isEqualTo("12/99");
        assertThat(result.cardholderName()).isEqualTo("TEST HOLDER");
        assertThat(result.amount()).isEqualByComparingTo(new BigDecimal("29.50"));
        assertThat(result.currency()).isEqualTo("USD");
        assertThat(result.terminalId()).isEqualTo("TERM-001");
        assertThat(result.merchantId()).isEqualTo("MERCH-12345");
        assertThat(result.correlationId()).isEqualTo(correlationId);
        assertThat(result.transactionType()).isEqualTo(TransactionType.PURCHASE.toString());
    }

    @Test
    void toNetworkRequest_whenTransactionIdIsNull_shouldThrowNullPointerException() {
        // Arrange
        AuthorizationTransactionEntity transactionWithoutId = AuthorizationTransactionEntity.builder()
                .transactionId(null)
                .build();

        AuthorizationRequest request = new AuthorizationRequest(
                "4111111111111234",
                "12/99",
                "123",
                "TEST HOLDER",
                new BigDecimal("29.50"),
                "USD",
                "TERM-001",
                "MERCH-12345",
                "IDEM0001"
        );

        // Act & Assert
        assertThatThrownBy(() -> mapper.toNetworkRequest(
                "REQ-98765",
                "CORR-54321",
                transactionWithoutId,
                request
        )).isInstanceOf(NullPointerException.class);
    }
}