package com.demo.payment_service.backend.service;

import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.ApiResponse;
import com.demo.payment_service.common.dto.ErrorResponse;
import com.demo.payment_service.common.dto.PaymentRequest;
import com.demo.payment_service.common.dto.PaymentResponse;
import com.nimbusds.jose.JOSEException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.interfaces.RSAPrivateKey;
import java.text.ParseException;
import java.util.Date;
import java.util.UUID;

@Service
public class PaymentService {
    private final RSAPrivateKey backendPrivateKey;
    private final ObjectMapper objectMapper;

    public PaymentService(RSAPrivateKey backendPrivateKey, ObjectMapper objectMapper) {
        this.backendPrivateKey = backendPrivateKey;
        this.objectMapper = objectMapper;
    }

    /**
     * TODO: Finish the documentation when the method is completed
     * The orchestrator that runs through the business flows for authorization of a card
     * @param encryptedPayload
     * @return
     */
    public ResponseEntity<ApiResponse> authorize(String encryptedPayload) {
        String requestId = UUID.randomUUID().toString();

        // TODO: Sleep for simulation of server delay. To be Deleted.
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 1. Decrypt incoming payment request using private key and get the PaymentRequest
        PaymentRequest request;
        try {
            String jsonRequest = CryptoUtil.decryptPayload(encryptedPayload, backendPrivateKey);
            request = objectMapper.readValue(
                    jsonRequest,
                    PaymentRequest.class
            );
        } catch (ParseException | JOSEException e) {
            return ResponseEntity.badRequest().body(
                new ErrorResponse(
                    requestId,
                    AuthResponseCode.FORMAT_ERROR.getCode(),
                    AuthResponseCode.FORMAT_ERROR.getDefaultMessage(),
                    new Date().toInstant()
                )
            );
        }

        // TODO: implement the remaining authorization logic
        // Validating the request and card.
        // Confirm routing
        // Creating the transaction.
        // Processing authorization.
        // Persisting the result.
        // Returning either PaymentResponse or ErrorResponse.

        return ResponseEntity.ok().body(
            new PaymentResponse(
                    "T123",
                    AuthStatus.AUTHORIZED.toString(),
                    AuthResponseCode.APPROVED.getCode(),
                    "A48291",
                    AuthResponseCode.APPROVED.getDefaultMessage(),
                    new BigDecimal(29),
                    Currency.USD.toString(),
                    "****-****-****-1234",
                    new Date().toInstant()
            )
        );
    }
}
