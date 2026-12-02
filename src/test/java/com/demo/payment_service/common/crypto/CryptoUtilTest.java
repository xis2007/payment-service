package com.demo.payment_service.common.crypto;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.nimbusds.jose.JOSEException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class CryptoUtilTest {
    private static RSAPublicKey publicKey;
    private static RSAPrivateKey privateKey;
    private final String requestId = "REQ123456789";

    @BeforeAll
    static void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keyPair = generator.generateKeyPair();
        publicKey = (RSAPublicKey) keyPair.getPublic();
        privateKey = (RSAPrivateKey) keyPair.getPrivate();
    }

    @Test
    void shouldEncryptAndDecryptPayloadSuccessfully() throws Exception {
        // Arrange
        String originalJson = "{\"pan\":\"4111111111111111\",\"expiry\":\"12/28\",\"cvv\":\"123\"}";

        // Act
        String encryptedJwe = CryptoUtil.encryptPayload(requestId, originalJson, publicKey);
        String decryptedJson = CryptoUtil.decryptPayload(requestId, encryptedJwe, privateKey);

        // Assert
        assertNotNull(encryptedJwe);
        assertFalse(encryptedJwe.contains("4111111111111111"), "Ciphertext must not leak plaintext PAN");
        assertEquals(
                5,
                encryptedJwe.split("\\.").length,
                "Compact JWE must have 5 dot-separated parts")
        ;
        assertEquals(originalJson, decryptedJson);
    }

    @Test
    void shouldFailWhenDecryptingWithWrongPrivateKey() throws Exception {
        // Arrange
        String originalJson = "{\"pan\":\"4111111111111111\",\"expiry\":\"12/28\",\"cvv\":\"123\"}";
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        RSAPrivateKey wrongPrivateKey = (RSAPrivateKey) keyGen.generateKeyPair().getPrivate();

        // Act
        String encryptedJwe = CryptoUtil.encryptPayload(requestId, originalJson, publicKey);

        // Assert
        // Generate an unrelated RSA key pair
        assertThrows(AuthorizationException.class, () -> CryptoUtil.decryptPayload(requestId, encryptedJwe, wrongPrivateKey));
    }

    @Test
    void shouldFailWhenJweFormatIsMalformed() {
        assertThrows(AuthorizationException.class, () -> CryptoUtil.decryptPayload(
                requestId,
                "not.a.valid.jwe",
                privateKey)
        );
    }
}