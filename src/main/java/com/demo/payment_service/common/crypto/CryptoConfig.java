package com.demo.payment_service.common.crypto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * Cryptographic configuration for the payment service.
 * Loads asymmetric private key required for decrypting incoming
 * payment authorization payloads (e.g., JWE requests from POS terminals).
 */
@Configuration
public class CryptoConfig {

    /**
     * Loads the backend's PKCS#8 PEM-encoded RSA private key from the file system
     * and exposes it as a Spring bean.
     *
     * @param privateKeyPath file system path to the PEM-encoded private key file,
     *                       configured via {@code payment.crypto.private-key-path}
     * @return the parsed {@link RSAPrivateKey} instance used for payload decryption
     * @throws Exception if the key file cannot be read, contains invalid Base64 content,
     *                   or does not conform to a valid PKCS#8 RSA key specification
     */
    @Bean
    public RSAPrivateKey backendPrivateKey(
            @Value("${payment.crypto.private-key-path}") String privateKeyPath
    ) throws Exception {
        String pem = Files.readString(Path.of(privateKeyPath));

        String privateKeyContent = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");

        byte[] keyBytes = Base64.getDecoder()
                .decode(privateKeyContent);

        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);

        KeyFactory keyFactory = KeyFactory.getInstance("RSA");

        return (RSAPrivateKey) keyFactory.generatePrivate(keySpec);
    }
}