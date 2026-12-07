package com.demo.payment_service.common.crypto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * Cryptographic configuration for payload encryption and decryption.
 * Generates an ephemeral 2048-bit RSA key pair in memory on application startup
 * to eliminate external key management setup during local simulation.
 */
@Configuration
public class CryptoConfig {
    /**
     * Generates an ephemeral 2048-bit RSA key pair on startup.
     *
     * @return the generated {@link KeyPair}
     * @throws NoSuchAlgorithmException if the RSA algorithm is unavailable in the environment
     */
    @Bean
    public KeyPair rsaKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    /**
     * Exposes the RSA private key used by the backend to decrypt incoming terminal payloads.
     *
     * @param rsaKeyPair the application's generated RSA key pair
     * @return the RSAPrivateKey instance
     */
    @Bean
    public RSAPrivateKey backendPrivateKey(KeyPair rsaKeyPair) {
        return (RSAPrivateKey) rsaKeyPair.getPrivate();
    }

    /**
     * Exposes the RSA public key served to the terminal simulator for payload encryption.
     *
     * @param rsaKeyPair the application's generated RSA key pair
     * @return the RSAPublicKey instance
     */
    @Bean
    public RSAPublicKey backendPublicKey(KeyPair rsaKeyPair) {
        return (RSAPublicKey) rsaKeyPair.getPublic();
    }
}