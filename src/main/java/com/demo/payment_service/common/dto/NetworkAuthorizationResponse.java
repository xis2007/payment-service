package com.demo.payment_service.common.dto;

import com.demo.payment_service.common.constants.AuthStatus;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record NetworkAuthorizationResponse(
        @NotNull String requestId,
        @NotNull String transactionId,
        @NotNull String correlationId,
        @NotNull String networkReferenceId,
        @NotNull AuthStatus status,
        @NotNull String responseCode,
        String responseMessage,
        String authorizationCode,
        @NotNull BigDecimal authorizedAmount,
        @NotNull String currency,
        @NotNull Instant processedAt
) { }
