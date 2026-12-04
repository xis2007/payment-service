package com.demo.payment_service.common.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record NetworkAuthorizationRequest(
        @NotBlank(message = "Request ID is required")
        String requestId,

        @NotBlank(message = "Transaction ID is required")
        String transactionId,

        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "\\d{13,19}", message = "Card number must be 13 to 19 digits")
        String cardNumber,

        @NotBlank(message = "Expiry date is required")
        @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "Expiry date must be in MM/YY format")
        String expiryDate,

        @NotBlank(message = "Cardholder name is required")
        @Size(max = 100, message = "Cardholder name must not exceed 100 characters")
        String cardholderName,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "Amount format is invalid")
        BigDecimal amount,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code")
        String currency,

        @NotBlank(message = "Terminal ID is required")
        @Size(max = 32, message = "Terminal ID must not exceed 32 characters")
        String terminalId,

        @NotBlank(message = "Merchant ID is required")
        @Size(max = 32, message = "Merchant ID must not exceed 32 characters")
        String merchantId,

        @NotBlank(message = "Correlation ID is required")
        String correlationId,

        @NotBlank(message = "Transaction type is required")
        String transactionType
) {
}