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
     * Validates that the authorization request contains a non-blank merchant ID
     * and retrieves the corresponding MerchantEntity from the repository.
     *
     * @param requestId    the unique identifier for tracking the current request
     * @param request      the incoming authorization request containing the merchant ID
     * @return the persisted MerchantEntity matching the request's merchant ID
     * @throws AuthorizationException if the merchant ID is null/blank HttpStatus#BAD_REQUEST)
     *                                or if no matching merchant exists HttpStatus#NOT_FOUND)
     */
    public MerchantEntity validate(
            String requestId,
            AuthorizationRequest request
    ) {
        // 1. Required merchant ID from the request
        String merchantId = request.merchantId();
        if (isBlank(merchantId)) {
            throw new AuthorizationException(
                    HttpStatus.BAD_REQUEST,
                    AuthResponseCode.FORMAT_ERROR,
                    requestId,
                    "Missing terminal ID or cardholder name"
            );
        }

        // 2. Find and return the merchant from repository
        return merchantRepo
                .findById(merchantId)
                .orElseThrow(() -> new AuthorizationException(
                        HttpStatus.NOT_FOUND,
                        AuthResponseCode.INVALID_MERCHANT,
                        requestId,
                        "Merchant not found"
                ));
    }

    /**
     * Checks whether a string is null, empty, or contains only whitespace characters.
     *
     * @param value the string to inspect
     * @return true if the string is null or blank; false otherwise
     */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

