package com.demo.payment_service.backend.helper;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthPayloadParserTest {

    private static RSAPublicKey publicKey;
    private static RSAPrivateKey privateKey;
    private static Validator validator;

    private ObjectMapper objectMapper;
    private AuthPayloadParser parser;

    @BeforeAll
    static void initKeysAndValidator() throws Exception {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        KeyPair keyPair = keyGen.generateKeyPair();
        publicKey = (RSAPublicKey) keyPair.getPublic();
        privateKey = (RSAPrivateKey) keyPair.getPrivate();

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        parser = new AuthPayloadParser(objectMapper, privateKey, validator);
    }

    @Test
    void decryptAndParse_validEncryptedPayload_returnsAuthorizationRequest() throws Exception {
        String requestId = "req-12345";
        AuthorizationRequest expectedRequest = new AuthorizationRequest(
                "4111111111111111",
                "12/29",
                "123",
                "JANE DOE",
                new BigDecimal("150.00"),
                "TWD",
                "TERM-001",
                "MERCH000001",
                "idem-key-999"
        );

        String plainJson = objectMapper.writeValueAsString(expectedRequest);
        String encryptedJwe = CryptoUtil.encryptPayload(requestId, plainJson, publicKey);

        AuthorizationRequest actualRequest = parser.decryptAndParse(requestId, encryptedJwe);

        assertNotNull(actualRequest);
        assertEquals(expectedRequest, actualRequest);
    }

    @Test
    void decryptAndParse_malformedJweString_throwsFormatError() {
        String requestId = "req-malformed";
        String invalidJwe = "not.a.valid.jwe.string";

        AuthorizationException ex = assertThrows(
                AuthorizationException.class,
                () -> parser.decryptAndParse(requestId, invalidJwe)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        assertEquals(AuthResponseCode.FORMAT_ERROR, ex.getResponseCode());
        assertEquals(requestId, ex.getRequestId());
    }

    @Test
    void decryptAndParse_wrongKeyOrTamperedCiphertext_throwsSecurityViolation() throws Exception {
        String requestId = "req-tampered";
        // Encrypt with a different RSA public key than the parser's private key
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        RSAPublicKey wrongPublicKey = (RSAPublicKey) keyGen.generateKeyPair().getPublic();

        String encryptedWithWrongKey = CryptoUtil.encryptPayload(requestId, "{\"amount\":100}", wrongPublicKey);

        AuthorizationException ex = assertThrows(
                AuthorizationException.class,
                () -> parser.decryptAndParse(requestId, encryptedWithWrongKey)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        assertEquals(AuthResponseCode.SECURITY_VIOLATION, ex.getResponseCode());
        assertEquals(requestId, ex.getRequestId());
    }

    @Test
    void decryptAndParse_invalidJsonSyntax_throwsFormatError() {
        String requestId = "req-bad-json";
        String brokenJson = "{ \"cardNumber\": \"4111111111111111\", broken_json ";
        String encryptedJwe = CryptoUtil.encryptPayload(requestId, brokenJson, publicKey);

        AuthorizationException ex = assertThrows(
                AuthorizationException.class,
                () -> parser.decryptAndParse(requestId, encryptedJwe)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        assertEquals(AuthResponseCode.FORMAT_ERROR, ex.getResponseCode());
        assertEquals("Invalid or incomplete request format", ex.getMessage());
    }

    @Test
    void decryptAndParse_failsBeanValidation_throwsFormatError() throws Exception {
        String requestId = "req-validation-fail";
        // Invalid CVV ("12") and negative amount (-5.00)
        AuthorizationRequest invalidDto = new AuthorizationRequest(
                "4111111111111111",
                "12/29",
                "12",
                "JANE DOE",
                new BigDecimal("-5.00"),
                "TWD",
                "TERM-001",
                "MERCH-001",
                "idem-key-999"
        );

        String plainJson = objectMapper.writeValueAsString(invalidDto);
        String encryptedJwe = CryptoUtil.encryptPayload(requestId, plainJson, publicKey);

        AuthorizationException ex = assertThrows(
                AuthorizationException.class,
                () -> parser.decryptAndParse(requestId, encryptedJwe)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getHttpStatus());
        assertEquals(AuthResponseCode.FORMAT_ERROR, ex.getResponseCode());
        assertTrue(ex.getMessage().startsWith("Validation failed: "));
    }
}