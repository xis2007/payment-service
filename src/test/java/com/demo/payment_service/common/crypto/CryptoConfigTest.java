package com.demo.payment_service.common.crypto;

import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CryptoConfigTest {
    private final CryptoConfig cryptoConfig = new CryptoConfig();

    @Test
    void rsaKeyPair_shouldGenerateMatching2048BitKeys() throws Exception {
        // Arrange
        String originalPayload = "{\"amount\": 1000, \"currency\": \"USD\"}";

        // Act
        KeyPair keyPair = cryptoConfig.rsaKeyPair();
        RSAPrivateKey privateKey = cryptoConfig.backendPrivateKey(keyPair);
        RSAPublicKey publicKey = cryptoConfig.backendPublicKey(keyPair);

        // Assert
        assertNotNull(privateKey);
        assertNotNull(publicKey);
        assertEquals("RSA", privateKey.getAlgorithm());
        assertEquals(2048, publicKey.getModulus().bitLength());

        Cipher encryptCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        encryptCipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] encryptedBytes = encryptCipher.doFinal(originalPayload.getBytes(StandardCharsets.UTF_8));

        Cipher decryptCipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        decryptCipher.init(Cipher.DECRYPT_MODE, privateKey);
        String decryptedPayload = new String(decryptCipher.doFinal(encryptedBytes), StandardCharsets.UTF_8);

        assertEquals(originalPayload, decryptedPayload);
    }
}
