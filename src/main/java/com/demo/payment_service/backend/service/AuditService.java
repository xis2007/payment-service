package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.model.AuthorizationRequestEntity;
import com.demo.payment_service.backend.model.AuthorizationTransactionEntity;
import com.demo.payment_service.backend.repository.AuthorizationRequestRepository;
import com.demo.payment_service.backend.repository.AuthorizationTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service responsible for persisting audit records.
 * Operations in this service execute in isolated transactions so that audit entries
 * remain persisted even if the calling business flow rolls back.
 */
@Service
public class AuditService {
    private final AuthorizationRequestRepository authRequestRepository;
    private final AuthorizationTransactionRepository authTransactionRepository;

    /**
     * Constructs a new AuditService with the required repository dependency. Add new repositories when
     * the business flow needs to record more audit records.
     */
    public AuditService(
            AuthorizationRequestRepository authRepository,
            AuthorizationTransactionRepository authTransactionRepository
    ) {
        this.authRequestRepository = authRepository;
        this.authTransactionRepository = authTransactionRepository;
    }

    /**
     * Records a new incoming authorization request in the audit repository.
     * Runs inside a Propagation#REQUIRES_NEW transaction to ensure the raw
     * encrypted payload is committed independently of any outer transaction state.
     *
     * @param requestId        the unique identifier for this specific request
     * @param correlationId    the identifier used to trace the request across services
     * @param encryptedPayload the raw JWE-encrypted request payload
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordNewAuthRequest(String requestId, String correlationId, String encryptedPayload) {
        authRequestRepository.save(AuthorizationRequestEntity.builder()
                .requestId(requestId)
                .correlationId(correlationId)
                .encryptedPayload(encryptedPayload)
                .build());
    }

    /**
     * Records a new authorization transaction record in the audit repository.
     * Runs inside a Propagation#REQUIRES_NEW to suspend any existing transaction and execute
     * within a new transactional boundary, ensuring the transaction record is committed
     * regardless of the outcome of any enclosing transaction.
     *
     * @param transactionEntity the AuthorizationTransactionEntity to persist; must not be null
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordNewAuthTransaction(AuthorizationTransactionEntity transactionEntity) {
        authTransactionRepository.save(transactionEntity);
    }
}

