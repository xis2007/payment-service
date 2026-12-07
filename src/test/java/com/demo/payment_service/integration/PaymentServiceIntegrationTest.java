package com.demo.payment_service.integration;

import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.backend.repository.MerchantRepository;
import com.demo.payment_service.backend.service.PaymentService;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.constants.MerchantCategoryCode;
import com.demo.payment_service.common.constants.MerchantStatus;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

import java.security.interfaces.RSAPublicKey;
import java.util.Map;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Import(IntegrationTestConfiguration.class)
public class PaymentServiceIntegrationTest {
    private static final String SKIP_REASON =
            "Omitted for the scope of this simulation project";
    static WireMockServer wireMockServer =
            new WireMockServer(wireMockConfig().dynamicPort().globalTemplating(true));
    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private RSAPublicKey backendPublicKey;

    @Container
    @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @BeforeAll
    static void startWireMock() {
        wireMockServer.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "card-network.base-url",
                wireMockServer::baseUrl
        );
    }

    @BeforeEach
    void setUpDatabase() {
        merchantRepository.deleteAll();

        MerchantEntity merchant = MerchantEntity.builder()
                .merchantId("MER000001")
                .merchantName("Ace Coffee Shop")
                .status(MerchantStatus.ACTIVE)
                .mcc(MerchantCategoryCode.RESTAURANTS)
                .currency(Currency.USD)
                .build();
        merchantRepository.save(merchant);
    }

    @AfterEach
    void resetWireMock() {
        wireMockServer.resetAll();
    }

    @Test
    void authorize_shouldApprovePayment_whenIssuerApproves() {
        // Arrange
        // Configure WireMock to return an approval response.
        wireMockServer.stubFor(
                post(urlEqualTo("/api/v1/network/authorize"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader("Content-Type", "application/json")
                                        .withBody("""
                                                {
                                                    "requestId": "{{jsonPath request.body '$.requestId'}}",
                                                    "transactionId": "{{jsonPath request.body '$.transactionId'}}",
                                                    "correlationId": "{{jsonPath request.body '$.correlationId'}}",
                                                    "networkReferenceId": "{{randomValue length=12 type='NUMERIC'}}",
                                                    "status": "AUTHORIZED",
                                                    "responseCode": "00",
                                                    "responseMessage": "Approved or completed successfully",
                                                    "authorizationCode": "{{randomValue length=6 type='ALPHANUMERIC' uppercase=true}}",
                                                    "authorizedAmount": "{{jsonPath request.body '$.amount'}}",
                                                    "currency": "{{jsonPath request.body '$.currency'}}",
                                                    "processedAt": "{{now}}"
                                                }
                                                """)
                        )
        );

        // Prepare a valid encrypted payment payload.
        String encryptedPayload = createValidEncryptedPayload();

        // Act
        AuthorizationResponse authResponse =
                paymentService.authorize(encryptedPayload);

        // Assert
        assertEquals("AUTHORIZED", authResponse.status());

        wireMockServer.verify(
                1,
                postRequestedFor(urlEqualTo("/api/v1/network/authorize"))
        );
    }

    private String createValidEncryptedPayload() {
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> map = Map.of(
                "cardNumber", "4111111111111111",
                "expiryDate", "12/29",
                "cvv", "123",
                "cardholderName", "CARDHOLDER VICKY",

                "amount", "50",
                "currency", "USD",
                "terminalId", "TERM000001",
                "merchantId", "MER000001",
                "idempotencyKey", UUID.randomUUID().toString()
        );

        try {
            String plainJson = mapper.writeValueAsString(map);

            return CryptoUtil.encryptPayload(
                    UUID.randomUUID().toString(),
                    plainJson,
                    backendPublicKey
            );
        } catch (Exception _) {
            throw new UnsupportedOperationException(
                    "Error occurred during encryption"
            );
        }
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldDeclinePayment_whenIssuerDeclines() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldReturnOriginalApproval_whenDuplicateIdempotencyKeySubmitted() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldRejectOrWait_whenConcurrentDuplicateRequestInProgress() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldThrowAuthorizationException_whenMerchantIsInvalid() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldThrowAuthorizationException_whenCardDetailsAreInvalid() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldFailDecryption_whenEncryptedPayloadIsInvalid() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldHandleGatewayError_whenCardNetworkIsUnavailable() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldThrowGatewayTimeout_whenCardNetworkTimesOut() {
    }

    @Test
    @Disabled(SKIP_REASON)
    void authorize_shouldHandleRollbackOrReconciliation_whenDatabasePersistenceFails() {
    }
}
