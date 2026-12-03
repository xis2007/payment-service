package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.backend.model.AuthorizationRequestEntity;
import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.backend.repository.AuthorizationRequestRepository;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.Currency;
import com.demo.payment_service.common.crypto.CryptoUtil;
import com.demo.payment_service.common.dto.ApiResponse;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {
    private final AuthorizationRequestRepository authRepository;
    private final RSAPrivateKey backendPrivateKey;
    private final ObjectMapper objectMapper;
    private final IdempotencyService idempotencyService;
    private final MerchantValidationService merchantValidationService;
    private final CardValidationService cardValidationService;


    public PaymentService(
            AuthorizationRequestRepository authRepository,
            RSAPrivateKey backendPrivateKey,
            ObjectMapper objectMapper,
            IdempotencyService idempotencyService,
            MerchantValidationService merchantValidationService,
            CardValidationService cardValidationService
    ) {
        this.authRepository = authRepository;
        this.backendPrivateKey = backendPrivateKey;
        this.objectMapper = objectMapper;
        this.idempotencyService = idempotencyService;
        this.merchantValidationService = merchantValidationService;
        this.cardValidationService = cardValidationService;
    }

    /**
     * TODO: Finish the documentation when the method is completed
     * The orchestrator that runs through the business flows for authorization of a card
     *
     * @param encryptedPayload
     * @return
     */
    public ResponseEntity<ApiResponse> authorize(String encryptedPayload) {
        // TODO: Sleep for simulation of server delay. To be Deleted.
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 1. Generate and record request ID with encrypted payload
        String requestId = UUID.randomUUID().toString();
        String correlationId = UUID.randomUUID().toString();

        // Record incoming request
        authRepository.save(AuthorizationRequestEntity.builder()
                .requestId(requestId)
                .correlationId(correlationId)
                .encryptedPayload(encryptedPayload)
                .build());

        // 2. Decrypt incoming payment request using private key and get the PaymentRequest
        String jsonRequest = CryptoUtil.decryptPayload(requestId, encryptedPayload, backendPrivateKey);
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

        // 3. Idempotency Check
        String idemKey = idempotencyService.generateKey(requestId, request);
        Optional<ApiResponse> cachedResponse = idempotencyService.checkAndLock(requestId, idemKey);

        // If an idempotency check verified there is an existing success authorization, then return a success
        // response immediately without proceeding further authorization
        if (cachedResponse.isPresent()) {
            return ResponseEntity.ok().body(cachedResponse.get());
        }

        // TODO call idempotencyService.releaseLock() whenever exception occurs or process stops before external API calls for auth

        // 4. Validate merchant
        System.out.println("merchant *********** ");
        MerchantEntity merchant = merchantValidationService.validate(requestId, request);
        System.out.println("merchant = " + merchant.getMerchantId());
        // 5. Validate request & card
        ValidatedCardInfo validatedCardInfo = cardValidationService.validate(requestId, request);


        // TODO: implement the remaining authorization logic
        // Confirm routing
        // Creating the transaction.
        // Processing authorization.
        // Persisting the result.
        // Returning either PaymentResponse or ErrorResponse.


        // Finally, save response in Redis for future retries & return
        ApiResponse response = new AuthorizationResponse(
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
