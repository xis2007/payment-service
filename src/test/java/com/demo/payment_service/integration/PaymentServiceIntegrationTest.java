package com.demo.payment_service.integration;

import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.backend.repository.MerchantRepository;
import com.demo.payment_service.backend.service.PaymentService;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.constants.MerchantCategoryCode;
import com.demo.payment_service.common.constants.MerchantStatus;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.ApiResponse;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Import(IntegrationTestConfiguration.class)
public class PaymentServiceIntegrationTest {


    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private PaymentService paymentService;


    static WireMockServer wireMockServer =
            new WireMockServer(wireMockConfig().dynamicPort().globalTemplating(true));

    @BeforeAll
    static void startWireMock() {
        wireMockServer.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMockServer.stop();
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

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "card-network.base-url",
                wireMockServer::baseUrl
        );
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
        ResponseEntity<ApiResponse> response =
                paymentService.authorize(encryptedPayload);

        // Assert
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());

        AuthorizationResponse authResponse = (AuthorizationResponse) response.getBody();
        assertEquals("AUTHORIZED", authResponse.status());

        wireMockServer.verify(
                1,
                postRequestedFor(urlEqualTo("/api/v1/network/authorize"))
        );
    }

    private String createValidEncryptedPayload() {
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> map = Map.of(
                "cardNumber" , "4111111111111111",
                "expiryDate", "12/29",
                "cvv", "123",
                "cardholderName", "CARDHOLDER VICKY",

                "amount", "50",
                "currency", "USD",
                "terminalId", "TERM000001",
                "merchantId", "MER000001",
                "idempotencyKey", UUID.randomUUID().toString()
        );


        String publicKeyString = "-----BEGIN PUBLIC KEY-----" +
        "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAwM/57PVz0MQ7TgHbXip6" +
        "Tji0+Xes3m7V7GfXVj2F8X581L5ykEbGFvfGAgwoFdTjBQiVZ8rbb5gtZOUEiza7" +
        "GeyYWj+NDXemihyOk1b4cSXbnq/0wq8XDq7WLBCDoYmq7cLuSgPZNyw8jY1lxxj2" +
        "ee0z/uurerB7Z6T8+bG/isV9QdqiAUeXFhEL7x6I1SBy/lQA2FW+higoDhFzm+Uw" +
        "W+nnDNd3rh0S5IICcOtsCKjHHByTCwTBzrEeKJrva7aTbcCInisk4bankkPQpdvc" +
        "gKw7N3dFAFAKhxWIUPCagb/Ez0iNNIc8nfRR81GDlpGO1fuSVQa6Nk6qsfSah49J" +
        "LQIDAQAB" +
        "-----END PUBLIC KEY-----";

        String cleanKey = publicKeyString
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s+", "");

        byte[] keyBytes = Base64.getDecoder().decode(cleanKey);
        X509EncodedKeySpec keySpec = new X509EncodedKeySpec(keyBytes);

        try{
            String plainJson = mapper.writeValueAsString(map);
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(keySpec);

            return CryptoUtil.encryptPayload(
                    UUID.randomUUID().toString(),
                    plainJson,
                    publicKey
            );
        } catch (Exception _) {
            throw new UnsupportedOperationException(
                    "Error occurred during encryption"
            );
        }
    }

    private static final String SKIP_REASON =
            "Omitted for the scope of this simulation project";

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
