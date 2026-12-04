package com.demo.payment_service.common.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AuthorizationRequest(

        @NotBlank(message = "Card number is required")
        @Pattern(regexp = "\\d{13,19}", message = "Card number must be 13 to 19 digits")
        String cardNumber,

        @NotBlank(message = "Expiry date is required")
        @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "Expiry date must be in MM/YY format")
        String expiryDate,

        @NotBlank(message = "CVV is required")
        @Pattern(regexp = "\\d{3,4}", message = "CVV must be 3 or 4 digits")
        String cvv,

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

        @NotBlank(message = "Idempotency key is required")
        @Size(max = 64, message = "Idempotency key must not exceed 64 characters")
        String idempotencyKey
) {}