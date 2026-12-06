package com.demo.payment_service.common.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AuthorizationRequest(
        String cardNumber,
        String expiryDate,
        String cvv,
        String cardholderName,
        BigDecimal amount,
        String currency,
        String terminalId,
        String merchantId,
        String idempotencyKey
) {}