package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.helper.AuthPayloadParser;
import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.common.constants.*;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.ApiResponse;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import com.demo.payment_service.common.mapper.AuthorizationTransactionMapper;
import com.demo.payment_service.common.mapper.NetworkAuthorizationMapper;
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

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    private RSAPublicKey testPublicKey;
    private ObjectMapper objectMapper;
    private final String requestId = "REQ123456789";

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private MerchantValidationService merchantValidationService;

    @Mock
    private CardValidationService cardValidationService;

    @Mock
    private AuthPayloadParser authPayloadParser;

    @Mock
    private AuditService auditService;

    @Mock
    private AuthorizationTransactionMapper authTransactionMapper;

    @Mock
    private NetworkAuthorizationMapper networkAuthorizationMapper;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void authorize_shouldReturnApprovedPaymentResponse() {
        // Arrange
        String encryptedString = "dummy.encrypted.jwe.payload";
        AuthorizationRequest request = new AuthorizationRequest(
                "4111111111111234",
                "12/99",
                "123",
                "TEST HOLDER",
                new BigDecimal("29"),
                Currency.USD.toString(),
                "TERM-001",
                "MERCH-12345",
                "IDEM0001"
        );
        String expectedKey = "idem:MERCH-12345:IDEM0001";
        MerchantEntity mockMerchant = MerchantEntity.builder()
                .merchantId("MER123456")
                .merchantName("Test Merchant")
                .status(MerchantStatus.ACTIVE)
                .mcc(MerchantCategoryCode.RESTAURANTS)
                .currency(Currency.USD)
                .build();

        when(authPayloadParser.decryptAndParse(anyString(), eq(encryptedString)))
                .thenReturn(request);
        when(idempotencyService.generateKey(anyString(), eq(request)))
                .thenReturn(expectedKey);
        when(idempotencyService.checkAndLock(anyString(), eq(expectedKey)))
                .thenReturn(Optional.empty());
        when(merchantValidationService.validate(anyString(), eq(request)))
                .thenReturn(mockMerchant);
        when(cardValidationService.validate(anyString(), eq(request)))
                .thenReturn(new ValidatedCardInfo(
                        "411111******1234",
                        "1234",
                        CardBrand.VISA
                ));

        // Act
        ResponseEntity<ApiResponse> response = paymentService.authorize(encryptedString);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isInstanceOf(AuthorizationResponse.class);

        AuthorizationResponse authorizationResponse = (AuthorizationResponse) response.getBody();

        assertThat(authorizationResponse).isNotNull();
        assertThat(authorizationResponse.transactionId()).isEqualTo("T123");
        assertThat(authorizationResponse.status()).isEqualTo(AuthStatus.AUTHORIZED.toString());
        assertThat(authorizationResponse.responseCode()).isEqualTo(AuthResponseCode.APPROVED.getCode());
        assertThat(authorizationResponse.authCode()).isEqualTo("A48291");
        assertThat(authorizationResponse.message()).isEqualTo(AuthResponseCode.APPROVED.getDefaultMessage());
        assertThat(authorizationResponse.amount()).isEqualByComparingTo(new BigDecimal("29"));
        assertThat(authorizationResponse.currency()).isEqualTo(Currency.USD.toString());
        assertThat(authorizationResponse.maskedCardNumber()).isEqualTo("****-****-****-1234");
        assertThat(authorizationResponse.timestamp()).isNotNull();

        verify(auditService).recordNewAuthRequest(anyString(), anyString(), eq(encryptedString));
        verify(authPayloadParser).decryptAndParse(anyString(), eq(encryptedString));
    }
}