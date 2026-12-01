package com.demo.payment_service.backend.service;

import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.ApiResponse;
import com.demo.payment_service.common.dto.PaymentRequest;
import com.demo.payment_service.common.dto.PaymentResponse;
import com.nimbusds.jose.JOSEException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    private RSAPublicKey testPublicKey;
    private ObjectMapper objectMapper;

    @Mock
    private IdempotencyService idempotencyService;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        KeyPair keyPair = keyGen.generateKeyPair();

        RSAPrivateKey testPrivateKey = (RSAPrivateKey) keyPair.getPrivate();
        testPublicKey = (RSAPublicKey) keyPair.getPublic();
        objectMapper = new ObjectMapper();

        // Assign the real objects into paymentService after @InjectMocks creates it
        ReflectionTestUtils.setField(paymentService, "backendPrivateKey", testPrivateKey);
        ReflectionTestUtils.setField(paymentService, "objectMapper", objectMapper);
    }

    @Test
    void authorize_shouldReturnApprovedPaymentResponse() throws JOSEException {
        // Arrange
        PaymentRequest request = new PaymentRequest(
                "4111111111111234",
                "12/99",
                "123",
                "TEST HOLDER",
                new BigDecimal("29"),
                Currency.USD.toString(),
                "TERM-001",
                "MERCH-12345",
                UUID.randomUUID().toString()
        );
        String plainJson = objectMapper.writeValueAsString(request);
        String encryptedString = CryptoUtil.encryptPayload(plainJson, testPublicKey);
        String expectedKey = "idem:MERCHANT0001:IDEM0001";
        when(idempotencyService.generateKey(anyString(), anyString())).thenReturn(expectedKey);
        when(idempotencyService.checkAndLock(expectedKey)).thenReturn(Optional.empty());

        // Act
        ResponseEntity<ApiResponse> response = paymentService.authorize(encryptedString);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(PaymentResponse.class);

        PaymentResponse paymentResponse = (PaymentResponse) response.getBody();

        assertThat(paymentResponse).isNotNull();
        assertThat(paymentResponse.transactionId()).isEqualTo("T123"); // Adjust getter if not a record
        assertThat(paymentResponse.status()).isEqualTo(AuthStatus.AUTHORIZED.toString());
        assertThat(paymentResponse.responseCode()).isEqualTo(AuthResponseCode.APPROVED.getCode());
        assertThat(paymentResponse.authCode()).isEqualTo("A48291");
        assertThat(paymentResponse.message()).isEqualTo(AuthResponseCode.APPROVED.getDefaultMessage());
        assertThat(paymentResponse.amount()).isEqualByComparingTo(new BigDecimal("29"));
        assertThat(paymentResponse.currency()).isEqualTo(Currency.USD.toString());
        assertThat(paymentResponse.maskedCardNumber()).isEqualTo("****-****-****-1234");
        assertThat(paymentResponse.timestamp()).isNotNull();
    }
}