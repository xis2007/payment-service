package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.client.network.CardNetworkClient;
import com.demo.payment_service.backend.helper.AuthPayloadParser;
import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.common.constants.*;
import com.demo.payment_service.common.dto.*;
import com.demo.payment_service.common.mapper.AuthorizationResponseMapper;
import com.demo.payment_service.common.mapper.AuthorizationTransactionMapper;
import com.demo.payment_service.common.mapper.NetworkAuthorizationMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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

    @Mock
    private CardNetworkClient cardNetworkClient;

    @Mock
    private AuthorizationResponseMapper authorizationResponseMapper;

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
        ValidatedCardInfo validatedCardInfo = new ValidatedCardInfo(
                "411111******1234",
                "1234",
                CardBrand.VISA
        );

        NetworkAuthorizationRequest networkRequest = new NetworkAuthorizationRequest(
                "req-001",
                "T123",
                "4111111111111234",
                "12/99",
                "TEST HOLDER",
                new BigDecimal("29"),
                Currency.USD.toString(),
                "TERM-001",
                "MERCH-12345",
                "corr-001",
                "PURCHASE"
        );
        Instant now = Instant.now();
        NetworkAuthorizationResponse networkResponse = new NetworkAuthorizationResponse(
                "req-001",
                "T123",
                "corr-001",
                "123456789012",
                AuthStatus.AUTHORIZED,
                AuthResponseCode.APPROVED.getCode(),
                AuthResponseCode.APPROVED.getDefaultMessage(),
                "A48291",
                new BigDecimal("29"),
                Currency.USD.toString(),
                now
        );
        AuthorizationResponse expectedTerminalResponse = new AuthorizationResponse(
                "T123",
                AuthStatus.AUTHORIZED.toString(),
                AuthResponseCode.APPROVED.getCode(),
                "A48291",
                AuthResponseCode.APPROVED.getDefaultMessage(),
                new BigDecimal("29"),
                Currency.USD.toString(),
                "411111******1234",
                now
        );

        when(authPayloadParser.decryptAndParse(anyString(), eq(encryptedString)))
                .thenReturn(request);
        when(idempotencyService.generateKey(anyString(), eq(request)))
                .thenReturn(expectedKey);
        when(idempotencyService.checkAndLock(anyString(), eq(expectedKey)))
                .thenReturn(Optional.empty());
        when(merchantValidationService.validate(anyString(), eq(request), any(Runnable.class)))
                .thenReturn(mockMerchant);
        when(cardValidationService.validate(anyString(), eq(request), any(Runnable.class)))
                .thenReturn(validatedCardInfo);
        when(networkAuthorizationMapper.toNetworkRequest(anyString(), anyString(), any(), eq(request)))
                .thenReturn(networkRequest);
        when(cardNetworkClient.authorize(networkRequest))
                .thenReturn(networkResponse);
        when(authorizationResponseMapper.toTerminalResponse(networkResponse, validatedCardInfo))
                .thenReturn(expectedTerminalResponse);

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
        assertThat(authorizationResponse.maskedCardNumber()).isEqualTo("411111******1234");
        assertThat(authorizationResponse.timestamp()).isNotNull();

        verify(auditService).recordNewAuthRequest(anyString(), anyString(), eq(encryptedString));
        verify(authPayloadParser).decryptAndParse(anyString(), eq(encryptedString));
        verify(cardNetworkClient).authorize(networkRequest);
        verify(idempotencyService).saveResult(expectedKey, expectedTerminalResponse);
        verify(idempotencyService, never()).releaseLock(anyString());
    }

    @Test
    void authorize_shouldReleaseLockAndReturnDeclinedResponse_whenIssuerDeclines() {
        // Arrange
        String encryptedString = "dummy.encrypted.jwe.payload";
        AuthorizationRequest request = new AuthorizationRequest(
                "4111111111110051",
                "12/99",
                "123",
                "TEST HOLDER",
                new BigDecimal("29"),
                Currency.USD.toString(),
                "TERM-001",
                "MERCH-12345",
                "IDEM0002"
        );
        String expectedKey = "idem:MERCH-12345:IDEM0002";
        MerchantEntity mockMerchant = MerchantEntity.builder()
                .merchantId("MER123456")
                .merchantName("Test Merchant")
                .status(MerchantStatus.ACTIVE)
                .mcc(MerchantCategoryCode.RESTAURANTS)
                .currency(Currency.USD)
                .build();
        ValidatedCardInfo validatedCardInfo = new ValidatedCardInfo(
                "411111******0051",
                "0051",
                CardBrand.VISA
        );

        NetworkAuthorizationRequest networkRequest = mock(NetworkAuthorizationRequest.class);
        Instant now = Instant.now();
        NetworkAuthorizationResponse declinedNetworkResponse = new NetworkAuthorizationResponse(
                "req-002",
                "T124",
                "corr-002",
                "123456789013",
                AuthStatus.DECLINED,
                "51",
                "Insufficient funds",
                null,
                BigDecimal.ZERO,
                Currency.USD.toString(),
                now
        );
        AuthorizationResponse declinedTerminalResponse = new AuthorizationResponse(
                "T124",
                AuthStatus.DECLINED.toString(),
                "51",
                null,
                "Insufficient funds",
                BigDecimal.ZERO,
                Currency.USD.toString(),
                "411111******0051",
                now
        );

        when(authPayloadParser.decryptAndParse(anyString(), eq(encryptedString)))
                .thenReturn(request);
        when(idempotencyService.generateKey(anyString(), eq(request)))
                .thenReturn(expectedKey);
        when(idempotencyService.checkAndLock(anyString(), eq(expectedKey)))
                .thenReturn(Optional.empty());
        when(merchantValidationService.validate(anyString(), eq(request), any(Runnable.class)))
                .thenReturn(mockMerchant);
        when(cardValidationService.validate(anyString(), eq(request), any(Runnable.class)))
                .thenReturn(validatedCardInfo);
        when(networkAuthorizationMapper.toNetworkRequest(anyString(), anyString(), any(), eq(request)))
                .thenReturn(networkRequest);
        when(cardNetworkClient.authorize(networkRequest))
                .thenReturn(declinedNetworkResponse);
        when(authorizationResponseMapper.toTerminalResponse(declinedNetworkResponse, validatedCardInfo))
                .thenReturn(declinedTerminalResponse);

        // Act
        ResponseEntity<ApiResponse> response = paymentService.authorize(encryptedString);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        AuthorizationResponse body = (AuthorizationResponse) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(AuthStatus.DECLINED.toString());
        assertThat(body.responseCode()).isEqualTo("51");
        assertThat(body.authCode()).isNull();

        verify(idempotencyService).releaseLock(expectedKey);
        verify(idempotencyService, never()).saveResult(anyString(), any());
    }
}