package com.demo.payment_service.common.crypto;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSADecrypter;
import com.nimbusds.jose.crypto.RSAEncrypter;
import org.springframework.http.MediaType;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.text.ParseException;

public class CryptoUtil {
    /**
     * Used by Terminal. Encrypts JSON payload into a JWE string to be decrypted by the backend PaymentService.
     * The encryption uses the backend's public key with a one-time AES-256-GCM key.
     * @param plainJson the JSON string to be encrypted, which must not be null or empty.
     * @param backendPublicKey the backend's public key used for encryption
     * @return the encrypted JSON payload
     * @throws JOSEException if encryption fails due to an invalid key or unsupported algorithm
     */
    public static String encryptPayload(String plainJson, RSAPublicKey backendPublicKey) throws com.nimbusds.jose.JOSEException {
        // 1. Define header using RSA_OAEP_256 for key wrapping and AES_256 for payload encryption
        JWEHeader header = new JWEHeader
                .Builder(JWEAlgorithm.RSA_OAEP_256, EncryptionMethod.A256GCM)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .build();

        // 2. Wrap the JSON payload
        JWEObject jweObject = new JWEObject(header, new Payload(plainJson));

        // 3. Encrypt (a random one-time AES_256 key is generated to encrypt the entire JSON)
        jweObject.encrypt(new RSAEncrypter(backendPublicKey));

        // 4. Serialize to a URL-safe string
        return jweObject.serialize();
    }

    /**
     * Used by the backend. Decrypts the encrypted JWE string received from a terminal for further processing.
     * @param jweString the encrypted JWE string received from a terminal.
     * @param backendPrivateKey the private key paired with the public key at the terminals held by the server side
     * @return the decrypted JSON payload
     * @throws ParseException if the {@code jweString} is malformed or does not follow the JWE structure
     * @throws JOSEException if decryption fails due to an invalid key, unsupported algorithm, or tampered payload
     */
    public static String decryptPayload(String jweString, RSAPrivateKey backendPrivateKey)
            throws ParseException, com.nimbusds.jose.JOSEException {
        // 1. Deserialize the info in JWE string
        JWEObject jweObject = JWEObject.parse(jweString);

        // 2. Decrypt using private key
        jweObject.decrypt(new RSADecrypter(backendPrivateKey));

        // 3. Get the payload and return
        return jweObject.getPayload().toString();
    }
}
