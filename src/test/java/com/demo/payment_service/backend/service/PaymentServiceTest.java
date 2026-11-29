package com.demo.payment_service.backend.service;

import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.dto.PaymentRequest;
import com.demo.payment_service.common.dto.PaymentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @InjectMocks
    private PaymentService paymentService;

    @Test
    void authorize_shouldReturnApprovedPaymentResponse() {
        // Arrange
        PaymentRequest request = new PaymentRequest(
                "4111111111111234",
                "12/28",
                "123",
                "Jane Doe",
                new BigDecimal("29.00"),
                "USD",
                "TERM-001",
                "MERCH-001",
                "idem-key-123"
        );

        // Act
        PaymentResponse response = paymentService.authorize(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.transactionId()).isEqualTo("T123"); // Adjust getter if not a record
        assertThat(response.status()).isEqualTo(AuthStatus.AUTHORIZED.toString());
        assertThat(response.responseCode()).isEqualTo(AuthResponseCode.APPROVED.getCode());
        assertThat(response.authCode()).isEqualTo("A48291");
        assertThat(response.message()).isEqualTo(AuthResponseCode.APPROVED.getDefaultMessage());
        assertThat(response.amount()).isEqualByComparingTo(new BigDecimal("29"));
        assertThat(response.currency()).isEqualTo(Currency.USD.toString());
        assertThat(response.maskedCardNumber()).isEqualTo("****-****-****-1234");
        assertThat(response.timestamp()).isNotNull();
    }
}