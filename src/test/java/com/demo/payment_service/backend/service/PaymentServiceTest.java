package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.common.constants.*;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.ApiResponse;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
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
    private AuditService auditService;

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
        String plainJson = objectMapper.writeValueAsString(request);
        String encryptedString = CryptoUtil.encryptPayload(requestId, plainJson, testPublicKey);
        String expectedKey = "idem:MERCH-12345:IDEM0001";
        MerchantEntity mockMerchant = MerchantEntity.builder()
                .merchantId("MER123456")
                .merchantName("Test Merchant")
                .status(MerchantStatus.ACTIVE)
                .mcc(MerchantCategoryCode.RESTAURANTS)
                .currency(Currency.USD)
                .build();
        when(idempotencyService.generateKey(anyString(), any(AuthorizationRequest.class))).thenReturn(expectedKey);
        when(idempotencyService.checkAndLock(anyString(), anyString())).thenReturn(Optional.empty());
        when(merchantValidationService.validate(anyString(), any(AuthorizationRequest.class)))
                .thenReturn(mockMerchant);
        when(cardValidationService.validate(anyString(), any(AuthorizationRequest.class))).thenReturn(new ValidatedCardInfo(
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
        assertThat(authorizationResponse.transactionId()).isEqualTo("T123"); // Adjust getter if not a record
        assertThat(authorizationResponse.status()).isEqualTo(AuthStatus.AUTHORIZED.toString());
        assertThat(authorizationResponse.responseCode()).isEqualTo(AuthResponseCode.APPROVED.getCode());
        assertThat(authorizationResponse.authCode()).isEqualTo("A48291");
        assertThat(authorizationResponse.message()).isEqualTo(AuthResponseCode.APPROVED.getDefaultMessage());
        assertThat(authorizationResponse.amount()).isEqualByComparingTo(new BigDecimal("29"));
        assertThat(authorizationResponse.currency()).isEqualTo(Currency.USD.toString());
        assertThat(authorizationResponse.maskedCardNumber()).isEqualTo("****-****-****-1234");
        assertThat(authorizationResponse.timestamp()).isNotNull();
        verify(auditService).recordNewAuthRequest(anyString(), anyString(), eq(encryptedString));
    }
}