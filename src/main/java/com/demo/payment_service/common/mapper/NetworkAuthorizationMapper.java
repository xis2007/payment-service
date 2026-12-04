package com.demo.payment_service.common.mapper;

import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.common.constants.TransactionType;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.NetworkAuthorizationRequest;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.springframework.stereotype.Component;

/**
 * Maps internal transaction records and incoming authorization payloads into outbound
 * NetworkAuthorizationRequest messages for downstream payment network processing.
 */
@Component
public class NetworkAuthorizationMapper {
    /**
     * Constructs a NetworkAuthorizationRequest for a purchase authorization.
     * Combines tracking identifiers and the persisted transaction UUID with raw cardholder
     * and merchant details from the original request, defaulting the transaction type to
     * TransactionType#PURCHASE.
     *
     * @param requestId     unique identifier for the incoming authorization request
     * @param correlationId distributed tracing identifier propagated across services
     * @param transaction   persisted AuthorizationTransactionEntity providing the generated transaction ID
     * @param request       decrypted AuthorizationRequest containing card, amount, and merchant details
     * @return a populated NetworkAuthorizationRequest ready for network transmission
     * @throws NullPointerException if transaction, transaction.getTransactionId(), or request is null
     */
    public NetworkAuthorizationRequest toNetworkRequest(
            String requestId,
            String correlationId,
            AuthorizationTransactionEntity transaction,
            AuthorizationRequest request
    ) {
        return new NetworkAuthorizationRequest(
                requestId,
                transaction.getTransactionId().toString(),
                request.cardNumber(),
                request.expiryDate(),
                request.cardholderName(),
                request.amount(),
                request.currency(),
                request.terminalId(),
                request.merchantId(),
                correlationId,
                TransactionType.PURCHASE.toString()
        );
    }
}