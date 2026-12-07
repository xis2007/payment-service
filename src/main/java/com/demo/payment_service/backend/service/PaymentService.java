package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.client.network.CardNetworkGateway;
import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.backend.exception.GlobalExceptionHandler;
import com.demo.payment_service.backend.helper.AuthPayloadParser;
import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.dto.*;
import com.demo.payment_service.common.mapper.AuthorizationResponseMapper;
import com.demo.payment_service.common.mapper.AuthorizationTransactionMapper;
import com.demo.payment_service.common.mapper.NetworkAuthorizationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Service
public class PaymentService {
    private final IdempotencyService idempotencyService;
    private final MerchantValidationService merchantValidationService;
    private final CardValidationService cardValidationService;
    private final AuditService auditService;
    private final AuthorizationFinalizationService authFinalizationService;

    private final CardNetworkGateway cardNetworkGateway;

    private final AuthPayloadParser authPayloadParser;
    private final AuthorizationTransactionMapper authTransactionMapper;
    private final NetworkAuthorizationMapper networkAuthorizationMapper;
    private final AuthorizationResponseMapper authorizationResponseMapper;

    public PaymentService(
            IdempotencyService idempotencyService,
            MerchantValidationService merchantValidationService,
            CardValidationService cardValidationService,
            AuditService auditService,
            AuthorizationFinalizationService authFinalizationService,
            CardNetworkGateway cardNetworkGateway,
            AuthPayloadParser authPayloadParser,
            AuthorizationTransactionMapper authTransactionMapper,
            NetworkAuthorizationMapper networkAuthorizationMapper,
            AuthorizationResponseMapper authorizationResponseMapper
    ) {
        this.idempotencyService = idempotencyService;
        this.merchantValidationService = merchantValidationService;
        this.cardValidationService = cardValidationService;
        this.auditService = auditService;
        this.authFinalizationService = authFinalizationService;
        this.cardNetworkGateway = cardNetworkGateway;
        this.authPayloadParser = authPayloadParser;
        this.authTransactionMapper = authTransactionMapper;
        this.networkAuthorizationMapper = networkAuthorizationMapper;
        this.authorizationResponseMapper = authorizationResponseMapper;
    }

    /**
     * Processes an encrypted payment authorization request from a terminal.
     *
     * <p>This method orchestrates the end-to-end payment authorization workflow:
     *
     * <p><b>Scope Note:</b> BIN/scheme identification, tokenization, fraud/risk scoring, 3DS
     * verification, and audit logging are intentionally omitted or simplified in this implementation.
     *
     * @param encryptedPayload the encrypted payment request payload received from the terminal
     * @return either an {@link AuthorizationResponse} containing either the approved/declined authorization outcome
     * or a previously cached idempotent result, or an {@link ErrorResponse} when an exception occurs
     * @throws AuthorizationException if payload decryption fails, an idempotency lock conflict
     *                                occurs, or merchant/card validation fails, which is handled by the
     *                                {@link GlobalExceptionHandler}
     */
    public ResponseEntity<ApiResponse> authorize(String encryptedPayload) {
        // 1. Generate and record request ID with encrypted payload
        String requestId = UUID.randomUUID().toString();
        String correlationId = UUID.randomUUID().toString();
        log.info("[{}] Incoming auth request | correlationId={}", requestId, correlationId);

        // Record incoming request
        auditService.recordNewAuthRequest(requestId, correlationId, encryptedPayload);

        // 2. Decrypt incoming payment request using private key and get the PaymentRequest
        AuthorizationRequest request = authPayloadParser.decryptAndParse(requestId, encryptedPayload);
        log.debug("[{}] Payload decrypted successfully", requestId);

        // 3. Idempotency Check
        String idemKey = idempotencyService.generateKey(requestId, request);
        Optional<ApiResponse> cachedResponse = idempotencyService.checkAndLock(requestId, idemKey);

        // If an idempotency check verified there is an existing success authorization, then return a success
        // response immediately without proceeding further authorization
        if (cachedResponse.isPresent()) {
            log.info("[{}] Duplicate request detected; returning cached response | idemKey={}", requestId, idemKey);
            return ResponseEntity.ok().body(cachedResponse.get());
        }
        Runnable releaseLockCallback = () -> idempotencyService.releaseLock(idemKey);

        // 4. & 5. Validate merchant and card
        ValidationResult validationResult = validateConcurrently(requestId, request, releaseLockCallback);
        MerchantEntity merchant = validationResult.merchantEntity;
        ValidatedCardInfo validatedCardInfo = validationResult.validatedCardInfo;
        log.debug("[{}] Merchant validated | merchantId={} | status={}", requestId, merchant.getMerchantId(), merchant.getMerchantStatus());
        log.debug("[{}] Card validated | maskedPan={}", requestId, validatedCardInfo.maskedPan());

        // The following assumptions are made to scope this project:
        // BIN and Scheme Identification is excluded. Assume all cards are issued from the same bank.
        // Tokenization / Card Reference is excluded. Assume masked PAN is secure enough.
        // Fraud and Risk Assessment is excluded. Assume the transaction is secure.
        // 3DS verification is excluded. Assume the transaction is safe.
        // Any other subsystems meant to make the transaction security are all excluded. The next step will go straight
        // to create an authorization transaction and send it to the card network / issuer for authorization.

        // 6. Creating the transaction
        AuthorizationTransactionEntity transaction =
                authTransactionMapper.toEntity(requestId, correlationId, request, validatedCardInfo);
        auditService.recordNewAuthTransaction(transaction);
        log.debug("[{}] Transaction entity persisted | transactionId={}", requestId, transaction.getTransactionId());

        // 7. Create and send authorization request to the card network for issuer authorization.
        //    WireMock is used to simulate the card network servers.
        //    For simplicity purposes, the outbound requests are not encrypted.
        NetworkAuthorizationRequest networkRequest =
                networkAuthorizationMapper.toNetworkRequest(requestId, correlationId, transaction, request);
        log.info("[{}] Sending authorization request to card network | transactionId={}", requestId, transaction.getTransactionId());

        NetworkAuthorizationResponse networkAuthResponse =
                cardNetworkGateway.authorize(networkRequest);
        log.info("[{}] Received card network response | status={} | responseCode={} | networkRefId={}",
                requestId,
                networkAuthResponse.status(),
                networkAuthResponse.responseCode(),
                networkAuthResponse.networkReferenceId());

        // Audit logging has been demonstrated before. For simplicity purposes, audit logging will be ignored hereafter.

        // 8. Convert the card network response to terminal response
        AuthorizationResponse terminalResponse =
                authorizationResponseMapper.toTerminalResponse(networkAuthResponse, validatedCardInfo);

        // 9. If the authorization was declined by the issuer, release the lock for idempotency
        //    and send a success request with the decline body
        if (AuthStatus.DECLINED.toString().equals(terminalResponse.status())) {
            log.info("[{}] Authorization declined by issuer; releasing lock | responseCode={}", requestId, networkAuthResponse.responseCode());
            authFinalizationService.finalizeDeclinedAuth(transaction, networkAuthResponse, idemKey);
            return ResponseEntity.ok().body(terminalResponse);
        }

        // 10. If the authorization was approved by the issuer, save the terminal response to the idempotency record
        //     so if there are duplicate requests from the terminal, the successful request will be used.
        log.info("[{}] Authorization approved | authCode={}", requestId, networkAuthResponse.authorizationCode());
        authFinalizationService.finalizeApprovedAuth(transaction, networkAuthResponse, idemKey, terminalResponse);
        return ResponseEntity.ok().body(terminalResponse);
    }

    private ValidationResult validateConcurrently(
            String requestId,
            AuthorizationRequest request,
            Runnable releaseLockCallback
    ) {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CompletableFuture<MerchantEntity> merchantFuture = CompletableFuture.supplyAsync(
                    () -> merchantValidationService.validate(requestId, request, releaseLockCallback),
                    executor
            );

            CompletableFuture<ValidatedCardInfo> validatedCardInfo = CompletableFuture.supplyAsync(
                    () -> cardValidationService.validate(requestId, request, releaseLockCallback),
                    executor
            );

            CompletableFuture.allOf(merchantFuture, validatedCardInfo).join();
            return new ValidationResult(merchantFuture.join(), validatedCardInfo.join());
        } catch (CompletionException e) {
            if (e.getCause() instanceof AuthorizationException authException) {
                throw authException;
            }
            throw e;
        }
    }

    private record ValidationResult(MerchantEntity merchantEntity, ValidatedCardInfo validatedCardInfo) {
    }
}
