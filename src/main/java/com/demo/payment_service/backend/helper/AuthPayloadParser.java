package com.demo.payment_service.backend.helper;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.security.interfaces.RSAPrivateKey;
import java.util.Set;

/**
 * Helper component responsible for decrypting incoming JWE payment authorization payloads,
 * deserializing them into AuthorizationRequest DTOs, and enforcing structural field
 * validation rules prior to downstream business processing.
 */
@Component
public class AuthPayloadParser {

    private final ObjectMapper objectMapper;
    private final RSAPrivateKey backendPrivateKey;
    private final Validator validator;

    public AuthPayloadParser(ObjectMapper objectMapper,
                             RSAPrivateKey backendPrivateKey,
                             Validator validator) {
        this.objectMapper = objectMapper;
        this.backendPrivateKey = backendPrivateKey;
        this.validator = validator;
    }

    /**
     * Decrypts an encrypted JWE string, parses the resulting JSON into an AuthorizationRequest,
     * and validates all structural Jakarta Bean Validation constraints on the DTO.
     *
     * @param requestId        the unique server-generated identifier for tracking and auditing the request
     * @param encryptedPayload the compact serialized JWE string received from the payment terminal
     * @return a structurally valid AuthorizationRequest ready for business validation
     * @throws AuthorizationException with AuthResponseCode#FORMAT_ERROR if the JWE structure is malformed,
     *                                the JSON cannot be parsed, or any DTO field fails validation
     * @throws AuthorizationException with AuthResponseCode#SECURITY_VIOLATION if JWE decryption fails
     *                                due to key mismatch or payload tampering
     */
    public AuthorizationRequest decryptAndParse(String requestId, String encryptedPayload) {
        // 1. Decrypt incoming JWE string (throws AuthorizationException on failure)
        String jsonRequest = CryptoUtil.decryptPayload(requestId, encryptedPayload, backendPrivateKey);

        // 2. Parse JSON into DTO
        AuthorizationRequest request;
        try {
            request = objectMapper.readValue(jsonRequest, AuthorizationRequest.class);
        } catch (JacksonException e) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.FORMAT_ERROR,
                    requestId,
                    "Invalid or incomplete request format"
            );
        }

        // 3. Programmatically run @Valid annotations on the DTO
        Set<ConstraintViolation<AuthorizationRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.FORMAT_ERROR,
                    requestId,
                    "Validation failed: " + violations.iterator().next().getMessage()
            );
        }

        return request;
    }
}
