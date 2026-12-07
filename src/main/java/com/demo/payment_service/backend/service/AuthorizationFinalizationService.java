package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.backend.repository.AuthorizationTransactionRepository;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.TransactionStatus;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.demo.payment_service.common.dto.NetworkAuthorizationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Handles atomic database updates when finalizing a card authorization response from the issuer.
 * All database operations within each finalization method execute within a single transaction
 * to guarantee consistency across the transaction and idempotency records. If any step fails,
 * the entire transaction rolls back to prevent partial state updates.
 */
@Service
public class AuthorizationFinalizationService {
    private final AuthorizationTransactionRepository transactionRepository;
    private final IdempotencyService idempotencyService;

    public AuthorizationFinalizationService(
            AuthorizationTransactionRepository transactionRepository,
            IdempotencyService idempotencyService
    ) {
        this.transactionRepository = transactionRepository;
        this.idempotencyService = idempotencyService;
    }

    /**
     * Atomically marks an authorization transaction as approved and caches the terminal response
     * for idempotency.
     * If either updating the transaction entity or saving the idempotency record fails,
     * all changes are rolled back.
     *
     * @param transaction      the persisted authorization transaction entity to update
     * @param networkResponse  the approved authorization response from the card network
     * @param idemKey          the idempotency key associated with the payment request
     * @param terminalResponse the final response payload to store and return for duplicate requests
     */
    @Transactional
    public void finalizeApprovedAuth(
            AuthorizationTransactionEntity transaction,
            NetworkAuthorizationResponse networkResponse,
            String idemKey,
            AuthorizationResponse terminalResponse
    ) {
        // 1. Update the transaction and save to DB
        transaction.setTransactionStatus(TransactionStatus.COMPLETED);
        transaction.setAuthStatus(AuthStatus.AUTHORIZED);
        transaction.setAuthorizationCode(networkResponse.authorizationCode());
        transaction.setResponseCode(networkResponse.responseCode());
        transaction.setResponseMessage(networkResponse.responseMessage());
        transaction.setUpdatedAt(Instant.now());
        transactionRepository.save(transaction);

        // 2. Save idempotency
        idempotencyService.saveResult(idemKey, terminalResponse);
    }

    /**
     * Atomically marks an authorization transaction as declined and releases the idempotency lock.
     * Releasing the lock allows the customer or terminal to retry the payment attempt.
     * If updating the transaction or releasing the lock fails, all changes are rolled back.
     *
     * @param transaction     the persisted authorization transaction entity to update
     * @param networkResponse the declined authorization response from the card network
     * @param idemKey         the idempotency key whose lock should be released
     */
    @Transactional
    public void finalizeDeclinedAuth(
            AuthorizationTransactionEntity transaction,
            NetworkAuthorizationResponse networkResponse,
            String idemKey
    ) {
        // 1. Update the transaction and save to DB
        transaction.setTransactionStatus(TransactionStatus.COMPLETED);
        transaction.setAuthStatus(AuthStatus.DECLINED);
        transaction.setResponseCode(networkResponse.responseCode());
        transaction.setResponseMessage(networkResponse.responseMessage());
        transaction.setUpdatedAt(Instant.now());
        transactionRepository.save(transaction);

        // 2. Release the idempotency lock so the customer can retry with another card/attempt
        idempotencyService.releaseLock(idemKey);
    }
}
