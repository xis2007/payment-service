package com.demo.payment_service.common.dto;

import com.demo.payment_service.common.constants.AuthResponseCode;
import com.demo.payment_service.common.constants.AuthStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record NetworkAuthorizationResponse(
        @NotBlank(message = "Request ID is required")
        String requestId,

        @NotBlank(message = "Transaction ID is required")
        String transactionId,

        @NotBlank(message = "Correlation ID is required")
        String correlationId,

        @NotBlank(message = "Network reference ID is required")
        @Size(max = 36, message = "Network reference ID must not exceed 36 characters")
        String networkReferenceId,

        @NotNull(message = "Status is required")
        AuthStatus status,

        @NotBlank(message = "Response code is required")
        @Pattern(regexp = "^[0-9A-Z]{2,4}$", message = "Invalid response code format")
        AuthResponseCode responseCode,

        @Size(max = 255, message = "Response message must not exceed 255 characters")
        String responseMessage,

        @Pattern(regexp = "^[0-9A-Z]{6}$", message = "Authorization code must be 6 alphanumeric characters")
        String authorizationCode,

        @NotNull(message = "Authorized amount is required")
        @DecimalMin(value = "0.00", message = "Authorized amount cannot be negative")
        @Digits(integer = 12, fraction = 2, message = "Amount format is invalid")
        BigDecimal authorizedAmount,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code")
        String currency,

        @NotNull(message = "Processed timestamp is required")
        Instant processedAt
) { }
