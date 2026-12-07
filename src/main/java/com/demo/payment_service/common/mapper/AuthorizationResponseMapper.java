package com.demo.payment_service.common.mapper;

import com.demo.payment_service.common.constants.AuthStatus;
import com.demo.payment_service.common.dto.AuthorizationResponse;
import com.demo.payment_service.common.dto.NetworkAuthorizationResponse;
import com.demo.payment_service.common.dto.ValidatedCardInfo;
import org.springframework.stereotype.Component;

/**
 * Converts the card network authorization responses into terminal-facing authorization responses.
 * Ensures sensitive network metadata (such as internal correlation IDs and raw PANs) is stripped
 * or masked before returning the payload to the POS terminal.
 */
@Component
public class AuthorizationResponseMapper {

    /**
     * Converts a NetworkAuthorizationResponse and validated card context into an
     * AuthorizationResponse suitable for the POS terminal.
     *
     * @param networkResponse  the response received from the upstream card network
     * @param verifiedCardInfo the pre-validated card details containing the PCI-masked PAN
     * @return a terminal-ready AuthorizationResponse
     */
    public AuthorizationResponse toTerminalResponse(
            NetworkAuthorizationResponse networkResponse,
            ValidatedCardInfo verifiedCardInfo) {

        return new AuthorizationResponse(
                networkResponse.transactionId(),
                networkResponse.status().toString(),
                networkResponse.responseCode(),
                networkResponse.authorizationCode(),
                resolveTerminalMessage(networkResponse),
                networkResponse.authorizedAmount(),
                networkResponse.currency(),
                verifiedCardInfo.maskedPan(),
                networkResponse.processedAt()
        );
    }

    /**
     * Resolves a human-readable message for the terminal screen.
     * Uses the explicit network message when provided; otherwise falls back to a default
     * message based on the authorization status.
     *
     * @param response the upstream network response
     * @return a non-blank display message for the terminal
     */
    private String resolveTerminalMessage(NetworkAuthorizationResponse response) {
        if (response.responseMessage() != null && !response.responseMessage().isBlank()) {
            return response.responseMessage();
        }
        return response.status() == AuthStatus.AUTHORIZED ? "Authorized" : "Declined";
    }
}

