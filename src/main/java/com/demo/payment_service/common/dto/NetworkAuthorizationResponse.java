package com.demo.payment_service.common.dto;

import com.demo.payment_service.common.constants.AuthStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record NetworkAuthorizationResponse(
        String requestId,
        String transactionId,
        String correlationId,
        String networkReferenceId,
        AuthStatus status,
        String responseCode,
        String responseMessage,
        String authorizationCode,
        BigDecimal authorizedAmount,
        String currency,
        Instant processedAt
) { }
