package com.demo.payment_service.common.crypto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.util.Base64;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

class CryptoConfigTest {

    private final CryptoConfig cryptoConfig = new CryptoConfig();

    @Test
    void backendPrivateKey_shouldLoadValidPkcs8PemFile(@TempDir Path tempDir) throws Exception {
        // Arrange
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance("RSA");
        keyGen.initialize(2048);
        RSAPrivateKey originalKey = (RSAPrivateKey) keyGen.generateKeyPair().getPrivate();

        String base64Key = Base64.getMimeEncoder(64, "\n".getBytes())
                .encodeToString(originalKey.getEncoded());
        String pem = "-----BEGIN PRIVATE KEY-----\n" + base64Key + "\n-----END PRIVATE KEY-----";

        Path pemFile = tempDir.resolve("test_private.pem");
        Files.writeString(pemFile, pem);

        // Act
        RSAPrivateKey loadedKey = cryptoConfig.backendPrivateKey(pemFile.toString());

        // Assert
        assertThat(loadedKey).isNotNull();
        assertThat(loadedKey.getModulus()).isEqualTo(originalKey.getModulus());
        assertThat(loadedKey.getPrivateExponent()).isEqualTo(originalKey.getPrivateExponent());
    }

    @Test
    void backendPrivateKey_shouldThrowException_whenFileDoesNotExist() {
        assertThatThrownBy(() -> cryptoConfig.backendPrivateKey("/non/existent/path.pem"))
                .isInstanceOf(IOException.class);
    }

    @Test
    void backendPrivateKey_shouldThrowException_whenPemContentIsInvalid(@TempDir Path tempDir) throws Exception {
        Path badFile = tempDir.resolve("bad_key.pem");
        Files.writeString(badFile, "-----BEGIN PRIVATE KEY-----\nnot-valid-base64!!!\n-----END PRIVATE KEY-----");

        assertThatThrownBy(() -> cryptoConfig.backendPrivateKey(badFile.toString()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
