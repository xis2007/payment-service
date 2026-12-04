package com.demo.payment_service.common.mapper;

import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.constants.TransactionStatus;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Converts authorization request data and validated card details into a database entity.
 * Ensures sensitive card details are excluded and initializes default transaction statuses.
 */
@Component
public class AuthorizationTransactionMapper {

    /**
     * Builds a new AuthorizationTransactionEntity in an initial CREATED state.
     *
     * @param requestId         unique identifier for the incoming API request
     * @param correlationId     distributed tracing identifier
     * @param request           the decrypted authorization request payload
     * @param cardInfo validated card metadata containing the masked PAN
     * @return a populated AuthorizationTransactionEntity ready for persistence
     */
    public AuthorizationTransactionEntity toEntity(
            String requestId,
            String correlationId,
            AuthorizationRequest request,
            ValidatedCardInfo cardInfo
    ) {
        Instant now = Instant.now();

        return AuthorizationTransactionEntity.builder()
                .requestId(requestId)
                .correlationId(correlationId)
                .merchantId(request.merchantId())
                .terminalId(request.terminalId())
                .amount(request.amount())
                .currency(request.currency())
                .maskedPan(cardInfo.maskedPan())
                .transactionStatus(TransactionStatus.CREATED)
                .authStatus(AuthStatus.INITIATED)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}