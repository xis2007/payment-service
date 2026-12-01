package com.demo.payment_service.backend.service;

import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.*;
import com.nimbusds.jose.JOSEException;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.interfaces.RSAPrivateKey;
import java.text.ParseException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {
    private final RSAPrivateKey backendPrivateKey;
    private final ObjectMapper objectMapper;
    private final IdempotencyService idempotencyService;
    private final CardValidationService cardValidationService;

    public PaymentService(
            RSAPrivateKey backendPrivateKey,
            ObjectMapper objectMapper,
            IdempotencyService idempotencyService,
            CardValidationService cardValidationService
    ) {
        this.backendPrivateKey = backendPrivateKey;
        this.objectMapper = objectMapper;
        this.idempotencyService = idempotencyService;
        this.cardValidationService = cardValidationService;
    }

    /**
     * TODO: Finish the documentation when the method is completed
     * The orchestrator that runs through the business flows for authorization of a card
     * @param encryptedPayload
     * @return
     */
    public ResponseEntity<ApiResponse> authorize(String encryptedPayload) {
        // 1. Generate and record request ID with encrypted payload
        String requestId = UUID.randomUUID().toString();
        // TODO record request ID

        // TODO: Sleep for simulation of server delay. To be Deleted.
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 2. Decrypt incoming payment request using private key and get the PaymentRequest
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
                    Instant.now()
                )
            );
        }

        // 3. Idempotency Check
        if(request == null ||
                request.merchantId() == null || request.merchantId().isBlank() ||
                request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            return ResponseEntity.ok().body(
                new ErrorResponse(
                    requestId,
                    AuthResponseCode.FORMAT_ERROR.getCode(),
                    AuthResponseCode.FORMAT_ERROR.getDefaultMessage(),
                    Instant.now()
                )
            );
        }

        String idemKey = idempotencyService.generateKey(request.merchantId(), request.idempotencyKey());
        Optional<ApiResponse> cachedResponse = idempotencyService.checkAndLock(idemKey);

        // If an idempotency check verified there is an existing success authorization, then return a success
        // response immediately without proceeding further authorization
        if (cachedResponse.isPresent()) {
            return ResponseEntity.ok().body(cachedResponse.get());
        }

        // TODO call idempotencyService.releaseLock() whenever exception occurs or process stops before external API calls for auth

        // 4. Validate request
        ValidatedCardInfo validatedCardInfo = cardValidationService.validate(request);


        // TODO migrate to using @GlobalExceptionHandler

        // Validate card

        // TODO: implement the remaining authorization logic
        // Validating the request and card.
        // Confirm routing
        // Creating the transaction.
        // Processing authorization.
        // Persisting the result.
        // Returning either PaymentResponse or ErrorResponse.




        // Finally, save response in Redis for future retries & return
        ApiResponse response = new PaymentResponse(
                "T123",
                AuthStatus.AUTHORIZED.toString(),
                AuthResponseCode.APPROVED.getCode(),
                "A48291",
                AuthResponseCode.APPROVED.getDefaultMessage(),
                new BigDecimal(29),
                Currency.USD.toString(),
                "****-****-****-1234",
                Instant.now()
        );
        idempotencyService.saveResult(idemKey, response);
        return ResponseEntity.ok().body(response);
    }
}
