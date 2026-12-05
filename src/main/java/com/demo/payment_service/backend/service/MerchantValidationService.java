package com.demo.payment_service.backend.service;

import com.demo.payment_service.backend.exception.AuthorizationException;
import com.demo.payment_service.backend.model.MerchantEntity;
import com.demo.payment_service.backend.repository.MerchantRepository;
import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.dto.AuthorizationRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Service responsible for validating merchant information within an authorization request.
 */
@Service
public class MerchantValidationService {
    private final MerchantRepository merchantRepo;

    public MerchantValidationService(MerchantRepository merchantRepo) {
        this.merchantRepo = merchantRepo;
    }

    /**
     * Validates that the authorization request merchant ID against the corresponding
     * MerchantEntity from the repository.
     *
     * @param requestId the unique identifier for tracking the current request
     * @param request   the incoming authorization request containing the merchant ID
     * @param idempotencyCallback   the callback to be invoked when an exception occurs to release the idempotency lock
     * @return the persisted MerchantEntity matching the request's merchant ID
     * @throws AuthorizationException if no matching merchant exists HttpStatus#NOT_FOUND
     */
    public MerchantEntity validate(
            String requestId,
            AuthorizationRequest request,
            Runnable idempotencyCallback
    ) {
        return merchantRepo
                .findById(request.merchantId())
                .orElseGet(() -> {
                    idempotencyCallback.run();
                    throw new AuthorizationException(
                            HttpStatus.NOT_FOUND,
                            AuthResponseCode.INVALID_MERCHANT,
                            requestId,
                            "Merchant not found"
                    );
                });
    }
}

